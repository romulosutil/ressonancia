package br.com.ressonancia.prototype

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.*
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BotPromotionContinuityTest {
    @get:Rule val temp = TemporaryFolder()
    private fun stack(hero: HeroId, id: String, ability: CardAbilityId, rank: CardRank = CardRank.BRONZE): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(ability, type, rank, (1..rank.stars).map { PhysicalCard("${id}_$it", hero, ability, type) })
    }
    private fun prepare(repo: SaveRepository, ready: Boolean = false, oldConfirmed: Boolean = false,
                        oldPolicy: String? = null): SaveSnapshot {
        val vm = RessonanciaViewModel(repo)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        val loaded = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        val base = loaded.adventure.activeCombat!!
        val kael = GameEngine.setupCombat("fixture", "a1", 42L, listOf(EnemyKind.KAEL)).enemies
        val state = base.copy(initiative = HeroId.RHEN,
            rhen = base.rhen.copy(hand = listOf(stack(HeroId.RHEN, "r", CardAbilityId.PONTE_FLAMEJANTE)),
                drawPile = emptyList(), discardPile = emptyList(), sparks = if (ready) 6 else 0,
                ultimateState = if (ready) UltimateState.READY else UltimateState.INACTIVE, ultimateTurnsRemaining = if (ready) 1 else 0),
            ilsa = base.ilsa.copy(hand = listOf(stack(HeroId.ILSA, "e", CardAbilityId.ELO_INSPIRACAO, CardRank.SILVER),
                stack(HeroId.ILSA, "p", CardAbilityId.PRISAO_CRISTAL)), drawPile = emptyList(), discardPile = emptyList()),
            enemies = kael.map { it.copy(currentIntention = EnemyIntention("wait", "Espera")) },
            planRhen = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.BRIDGE), isConfirmed = oldConfirmed,
                paidActions = listOf(if (ready) PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(kael.single().instanceId))
                    else PlannedAction(ActionVerb.BRIDGE, "r_1", ActionTarget.HeroTarget(HeroId.ILSA)))),
            planIlsa = if (oldConfirmed) HeroTurnPlan(HeroId.ILSA, isConfirmed = true, botPolicyVersion = oldPolicy,
                paidActions = listOf(PlannedAction(ActionVerb.PLAY, "e_1", ActionTarget.PromotionTargets(listOf("r_1"))))) else HeroTurnPlan(HeroId.ILSA))
        val fixture = loaded.copy(adventure = loaded.adventure.copy(activeCombat = state), pendingAnimationResult = null)
        assertTrue(repo.saveAtomic(fixture).isSuccess)
        return fixture
    }

    @Test fun draftReloadCommitFailureRetryAndPlaybackReloadPreserveTheFallbackAndPolicy() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        val draft = prepare(repo)
        val vm = RessonanciaViewModel(repo)
        vm.continueSavedAdventure()
        assertEquals(draft.adventure.activeCombat, vm.uiState.value.activeCombat)
        val reportBefore = vm.uiState.value.playtestReport
        repo.simulateWriteFailure = true
        vm.confirmActiveHeroPlan()
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        assertEquals(draft.adventure.activeCombat, vm.uiState.value.activeCombat)
        assertEquals(reportBefore, vm.uiState.value.playtestReport)
        repo.simulateWriteFailure = false
        vm.confirmActiveHeroPlan()
        val result = vm.uiState.value.activeTurnResolutionModal!!
        assertEquals("p_1", result.presentationStartState!!.planIlsa.paidActions.first().originPhysicalCardId)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
        assertTrue(vm.uiState.value.activeCombat!!.ilsa.hand.any { it.containsPhysicalId("e_1") })
        assertEquals(HeroId.RHEN, vm.uiState.value.activeCombat!!.ilsa.hand.single { it.containsPhysicalId("r_1") }.members.single().owner)
        val report = vm.uiState.value.playtestReport!!
        assertTrue(report.naturalAttempts.flatMap { it.heroTurnLogs }.filter { it.heroId == HeroId.ILSA }
            .all { it.botPolicyVersion == BotPolicies.SOLO_DEFAULT.version })
        vm.updateTurnPlaybackStepIndex(1)
        val reopened = RessonanciaViewModel(SaveRepository(dir))
        assertEquals(result, reopened.uiState.value.activeTurnResolutionModal)
        assertEquals(report, reopened.uiState.value.playtestReport)
        assertEquals(vm.uiState.value.activeCombat, reopened.uiState.value.activeCombat)
        reopened.confirmActiveHeroPlan()
        assertEquals(report, reopened.uiState.value.playtestReport)
    }

    @Test fun publicExpiringUltimateExceptionPromotesOnceAcrossPlaybackReload() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        prepare(repo, ready = true)
        val vm = RessonanciaViewModel(repo)
        vm.continueSavedAdventure()
        vm.confirmActiveHeroPlan()
        val result = vm.uiState.value.activeTurnResolutionModal!!
        assertEquals(1, result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        val report = vm.uiState.value.playtestReport
        val restored = RessonanciaViewModel(SaveRepository(dir))
        restored.confirmActiveHeroPlan()
        assertEquals(result, restored.uiState.value.activeTurnResolutionModal)
        assertEquals(report, restored.uiState.value.playtestReport)
    }

    @Test fun alreadyConfirmedOldPolicyAndUnversionedLegacyPlansResolveUnchangedExactlyOnce() {
        for (oldPolicy in listOf("bridge-4-coordenacao", null)) {
            val dir = temp.newFolder()
            val repo = SaveRepository(dir)
            val draft = prepare(repo, oldConfirmed = true, oldPolicy = oldPolicy)
            val state = draft.adventure.activeCombat!!
            val expected = GameEngine.resolveTurn(state, state.planRhen, state.planIlsa, autoDiscardExcessForHeroes = setOf(HeroId.ILSA))
            val restored = RessonanciaViewModel(repo)
            val result = restored.uiState.value.activeTurnResolutionModal!!
            assertEquals(expected.events, result.events)
            assertEquals(state.planIlsa, result.presentationStartState!!.planIlsa)
            assertEquals(1, result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)
            val report = restored.uiState.value.playtestReport!!
            val log = report.naturalAttempts.flatMap { it.heroTurnLogs }.single { it.heroId == HeroId.ILSA }
            assertEquals(oldPolicy ?: "legacy-unknown", log.botPolicyVersion)
            assertEquals(report, RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
            restored.confirmActiveHeroPlan()
            assertEquals(report, restored.uiState.value.playtestReport)
        }
    }

    @Test fun failedRecoveryCommitLeavesConfirmedCommandsOnDiskForASecondRecovery() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        prepare(repo, oldConfirmed = true, oldPolicy = "bridge-4-coordenacao")
        val file = File(dir, "ressonancia_save_v1.json")
        val bytes = file.readBytes()
        repo.simulateWriteFailure = true
        RessonanciaViewModel(repo)
        assertArrayEquals(bytes, file.readBytes())
        repo.simulateWriteFailure = false
        val restored = RessonanciaViewModel(repo)
        assertNotNull(restored.uiState.value.activeTurnResolutionModal)
        val report = restored.uiState.value.playtestReport
        assertEquals(report, RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
    }

    /** Etapa 8 (regra de ouro 7): o save da dev.7 com o plano `bridge-7-elo-janela` do bot já confirmado no meio do turno resolve igual. */
    @Test fun dev7SaveWithConfirmedBridge7BotPlanMidTurnResolvesUnchangedWithoutReplanning() {
        for (ready in listOf(false, true)) {
            val dir = temp.newFolder()
            val repo = SaveRepository(dir)
            val saved = Dev7ConfirmedBotPlanFixture.saveConfirmedMidTurn(repo, prepare(repo, ready = ready), HeroId.ILSA)
            Dev7ConfirmedBotPlanFixture.assertResolvesAsSavedThenPlansWithTheSoloPolicy(dir, saved, HeroId.ILSA)
        }
    }
}
