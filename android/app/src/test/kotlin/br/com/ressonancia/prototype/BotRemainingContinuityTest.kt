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

class BotRemainingContinuityTest {
    @get:Rule val temp=TemporaryFolder()
    private fun card(h:HeroId,id:String,a:CardAbilityId,rank:CardRank=CardRank.BRONZE):HandStack {
        val type=RulesetCatalogue.cardDefinition(a, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(a,type,rank,(1..rank.stars).map {PhysicalCard("${id}_$it",h,a,type)})
    }
    private fun prepare(repo:SaveRepository,bridge:Boolean,confirmedPolicy:String?=null):SaveSnapshot {
        val vm=RessonanciaViewModel(repo)
        vm.startNewAdventure(GameMode.SOLO_BOT,HeroId.RHEN,20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        val saved=(repo.load() as SaveLoadOutcome.Loaded).snapshot
        val base=saved.adventure.activeCombat!!
        val enemies=GameEngine.setupCombat("remaining","a1",42L,listOf(EnemyKind.KAEL)).enemies.map {
            it.copy(currentIntention=EnemyIntention("wait","Espera"))}
        val r=HeroTurnPlan(HeroId.RHEN,isConfirmed=confirmedPolicy!=null,paidActions=listOf(
            if(bridge)PlannedAction(ActionVerb.BRIDGE,"r_1",ActionTarget.HeroTarget(HeroId.ILSA))
            else PlannedAction(ActionVerb.PLAY,"r_1",ActionTarget.EnemyTarget(enemies.single().instanceId))))
        val old=HeroTurnPlan(HeroId.ILSA,isConfirmed=confirmedPolicy!=null,botPolicyVersion=confirmedPolicy,
            paidActions=listOf(PlannedAction(ActionVerb.ULTIMATE,target=ActionTarget.EnemyTarget(enemies.single().instanceId)),
                PlannedAction(ActionVerb.PLAY,"e_1",ActionTarget.PromotionTargets(listOf("r_1")))))
        val s=base.copy(initiative=if(bridge)HeroId.RHEN else HeroId.ILSA,
            rhen=base.rhen.copy(hand=listOf(card(HeroId.RHEN,"r",if(bridge)CardAbilityId.PONTE_FLAMEJANTE else CardAbilityId.IMPACTO_ALVORECER)),
                drawPile=emptyList(),discardPile=emptyList()),
            ilsa=base.ilsa.copy(hand=if(bridge)listOf(card(HeroId.ILSA,"b",CardAbilityId.PONTE_FLAMEJANTE),
                card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER))else
                listOf(card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER)),
                drawPile=emptyList(),discardPile=emptyList(),sparks=if(bridge)0 else 6,
                ultimateState=if(bridge)UltimateState.INACTIVE else UltimateState.READY,ultimateTurnsRemaining=if(bridge)0 else 1),
            enemies=enemies,planRhen=r,planIlsa=if(confirmedPolicy!=null)old else HeroTurnPlan(HeroId.ILSA))
        return saved.copy(adventure=saved.adventure.copy(activeCombat=s),pendingAnimationResult=null).also {
            assertTrue(repo.saveAtomic(it).isSuccess)}
    }
    @Test fun unsignalledReceiveSurvivesDraftReloadWriteFailureRetryAndPlaybackReload() {
        val dir=temp.newFolder();val repo=SaveRepository(dir);val draft=prepare(repo,true)
        val vm=RessonanciaViewModel(repo);vm.continueSavedAdventure()
        val file=File(dir,"ressonancia_save_v1.json");val before=file.readBytes()
        repo.simulateWriteFailure=true;vm.confirmActiveHeroPlan()
        assertArrayEquals(before,file.readBytes())
        assertEquals(draft.adventure.activeCombat,vm.uiState.value.activeCombat)
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        repo.simulateWriteFailure=false;vm.confirmActiveHeroPlan()
        val result=vm.uiState.value.activeTurnResolutionModal!!
        assertTrue(result.presentationStartState!!.planIlsa.paidActions.none {it.target is ActionTarget.PromotionTargets})
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
        val merged=vm.uiState.value.activeCombat!!.ilsa.hand.single {it.containsPhysicalId("r_1")}
        assertEquals(mapOf("r_1" to HeroId.RHEN,"b_1" to HeroId.ILSA),merged.members.associate {it.id to it.owner})
        val report=vm.uiState.value.playtestReport
        assertTrue(report!!.naturalAttempts.flatMap {it.heroTurnLogs}.filter {it.heroId==HeroId.ILSA}
            .all {it.botPolicyVersion==BotPolicies.SOLO_DEFAULT.version})
        vm.updateTurnPlaybackStepIndex(1)
        val restored=RessonanciaViewModel(SaveRepository(dir));restored.confirmActiveHeroPlan()
        assertEquals(result,restored.uiState.value.activeTurnResolutionModal)
        assertEquals(report,restored.uiState.value.playtestReport)
        assertEquals(vm.uiState.value.activeCombat,restored.uiState.value.activeCombat)
    }
    @Test fun earlyPromotionAndLoneUltimateAreCommittedAndRecoveredExactlyOnce() {
        val dir=temp.newFolder();val repo=SaveRepository(dir);val initial=prepare(repo,false)
        val vm=RessonanciaViewModel(repo);vm.continueSavedAdventure();vm.confirmActiveHeroPlan()
        val result=vm.uiState.value.activeTurnResolutionModal!!
        val plan=result.presentationStartState!!.planIlsa
        assertTrue(plan.paidActions[0].target is ActionTarget.PromotionTargets)
        assertEquals(ActionVerb.ULTIMATE,plan.paidActions[1].verb)
        assertEquals(1,result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertNotNull(vm.uiState.value.activeCombat!!.ilsa.firstUltimateUsedTurn)
        val report=vm.uiState.value.playtestReport
        val restored=RessonanciaViewModel(SaveRepository(dir));restored.confirmActiveHeroPlan()
        assertEquals(result,restored.uiState.value.activeTurnResolutionModal)
        assertEquals(report,restored.uiState.value.playtestReport)
        assertEquals(vm.uiState.value.activeCombat,restored.uiState.value.activeCombat)
        // Also cover a saved pair of NEW confirmed plans before a result exists.
        val pending=initial.copy(adventure=initial.adventure.copy(activeCombat=result.presentationStartState),pendingAnimationResult=null)
        assertTrue(repo.saveAtomic(pending).isSuccess)
        val recovered=RessonanciaViewModel(repo)
        assertEquals(result.events,recovered.uiState.value.activeTurnResolutionModal!!.events)
        val recoveredReport=recovered.uiState.value.playtestReport
        assertEquals(report!!.naturalAttempts.sumOf {it.heroTurnLogs.size},
            recoveredReport!!.naturalAttempts.sumOf {it.heroTurnLogs.size})
        assertEquals(recoveredReport,RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
    }
    @Test fun confirmedBridge5PlanKeepsOldUltimateOrderDuringFailedAndRetriedRecovery() {
        val dir=temp.newFolder();val repo=SaveRepository(dir);val saved=prepare(repo,false,"bridge-5-elo-publico")
        val s=saved.adventure.activeCombat!!
        val expected=GameEngine.resolveTurn(s,s.planRhen,s.planIlsa,autoDiscardExcessForHeroes=setOf(HeroId.ILSA))
        val file=File(dir,"ressonancia_save_v1.json");val before=file.readBytes()
        repo.simulateWriteFailure=true;RessonanciaViewModel(repo)
        assertArrayEquals(before,file.readBytes())
        repo.simulateWriteFailure=false
        val restored=RessonanciaViewModel(repo);val result=restored.uiState.value.activeTurnResolutionModal!!
        assertEquals(s.planIlsa,result.presentationStartState!!.planIlsa)
        assertEquals(ActionVerb.ULTIMATE,result.presentationStartState!!.planIlsa.paidActions[0].verb)
        assertEquals(expected.events,result.events)
        assertEquals(1,result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)
        val report=restored.uiState.value.playtestReport!!
        assertEquals("bridge-5-elo-publico",report.naturalAttempts.flatMap {it.heroTurnLogs}.single {it.heroId==HeroId.ILSA}.botPolicyVersion)
        restored.confirmActiveHeroPlan()
        assertEquals(report,RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
    }

    /** Etapa 8 (regra de ouro 7): o save da dev.7 com o plano `bridge-7-elo-janela` do bot já confirmado no meio do turno resolve igual. */
    @Test fun dev7SaveWithConfirmedBridge7BotPlanMidTurnResolvesUnchangedWithoutReplanning() {
        for (bridge in listOf(true, false)) {
            val dir=temp.newFolder();val repo=SaveRepository(dir)
            val saved=Dev7ConfirmedBotPlanFixture.saveConfirmedMidTurn(repo,prepare(repo,bridge),HeroId.ILSA)
            Dev7ConfirmedBotPlanFixture.assertResolvesAsSavedThenPlansWithTheSoloPolicy(dir,saved,HeroId.ILSA)
        }
    }
}
