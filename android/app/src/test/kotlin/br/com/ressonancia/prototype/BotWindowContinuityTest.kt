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

class BotWindowContinuityTest {
    @get:Rule val temp=TemporaryFolder()
    private fun card(h:HeroId,id:String,a:CardAbilityId,rank:CardRank=CardRank.BRONZE):HandStack {
        val type=RulesetCatalogue.cardDefinition(a, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(a,type,rank,(1..rank.stars).map {PhysicalCard("${id}_$it",h,a,type)})
    }
    private fun prepare(repo:SaveRepository,receiving:Boolean,oldConfirmed:Boolean=false):SaveSnapshot {
        val vm=RessonanciaViewModel(repo)
        vm.startNewAdventure(GameMode.SOLO_BOT,HeroId.RHEN,20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        val saved=(repo.load() as SaveLoadOutcome.Loaded).snapshot
        val base=saved.adventure.activeCombat!!
        val enemies=GameEngine.setupCombat("window","a1",42L,listOf(EnemyKind.KAEL)).enemies.map {
            it.copy(currentIntention=EnemyIntention("wait","Espera"))}
        val max=RulesetCatalogue.defaultRuleset.sparkMeterMax
        val r=HeroTurnPlan(HeroId.RHEN,isConfirmed=oldConfirmed,pings=if(receiving)listOf(PingType.BRIDGE)else emptyList(),
            paidActions=listOf(if(receiving)PlannedAction(ActionVerb.BRIDGE,"r_1",ActionTarget.HeroTarget(HeroId.ILSA))
                else PlannedAction(ActionVerb.PLAY,"a_1",ActionTarget.EnemyTarget(enemies.single().instanceId))))
        val i=if(oldConfirmed)HeroTurnPlan(HeroId.ILSA,isConfirmed=true,botPolicyVersion="bridge-6-elo-antecipado",
            paidActions=listOf(PlannedAction(ActionVerb.PLAY,"e_1",ActionTarget.PromotionTargets(listOf("r_1")))))
            else HeroTurnPlan(HeroId.ILSA)
        val s=base.copy(initiative=if(receiving)HeroId.RHEN else HeroId.ILSA,
            rhen=base.rhen.copy(hand=if(receiving)listOf(card(HeroId.RHEN,"r",CardAbilityId.PONTE_FLAMEJANTE))else
                listOf(card(HeroId.RHEN,"a",CardAbilityId.IMPACTO_ALVORECER),card(HeroId.RHEN,"b",CardAbilityId.INVESTIDA_RUBRA)),
                drawPile=emptyList(),discardPile=emptyList(),ultimateState=if(receiving)UltimateState.READY else UltimateState.INACTIVE,
                ultimateTurnsRemaining=if(receiving)2 else 0,sparks=if(receiving)max else 0),
            ilsa=base.ilsa.copy(hand=if(receiving)listOf(card(HeroId.ILSA,"bridge",CardAbilityId.PONTE_FLAMEJANTE),
                card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER),card(HeroId.ILSA,"p",CardAbilityId.PRISAO_CRISTAL))else
                listOf(card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER)),
                drawPile=emptyList(),discardPile=emptyList(),ultimateState=UltimateState.INACTIVE,sparks=0),
            enemies=enemies,planRhen=r,planIlsa=i)
        return saved.copy(adventure=saved.adventure.copy(activeCombat=s),pendingAnimationResult=null).also {
            assertTrue(repo.saveAtomic(it).isSuccess)}
    }
    @Test fun extraEarlyPromotionSurvivesDraftFailureRetryPlaybackAndConfirmedPlanRecovery() {
        val dir=temp.newFolder();val repo=SaveRepository(dir);val initial=prepare(repo,false)
        val vm=RessonanciaViewModel(repo);vm.continueSavedAdventure()
        val file=File(dir,"ressonancia_save_v1.json");val bytes=file.readBytes()
        repo.simulateWriteFailure=true;vm.confirmActiveHeroPlan()
        assertArrayEquals(bytes,file.readBytes())
        assertEquals(initial.adventure.activeCombat,vm.uiState.value.activeCombat)
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        repo.simulateWriteFailure=false;vm.confirmActiveHeroPlan()
        val result=vm.uiState.value.activeTurnResolutionModal!!
        assertEquals(ActionTarget.PromotionTargets(listOf("a_1")),result.presentationStartState!!.planIlsa.paidActions[0].target)
        assertEquals(1,result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PlayedStackDiscarded>().any {"a_1" in it.memberIds})
        val hero=vm.uiState.value.activeCombat!!.rhen
        val cards=hero.hand.flatMap {it.members}+hero.drawPile+hero.discardPile+hero.exilePile.map {it.physicalCard}
        assertEquals(HeroId.RHEN,cards.single {it.id=="a_1"}.owner)
        val report=vm.uiState.value.playtestReport!!
        assertEquals(BotPolicies.SOLO_DEFAULT.version,report.naturalAttempts.flatMap {it.heroTurnLogs}.single {it.heroId==HeroId.ILSA}.botPolicyVersion)
        vm.updateTurnPlaybackStepIndex(1)
        val reopened=RessonanciaViewModel(SaveRepository(dir));reopened.confirmActiveHeroPlan()
        assertEquals(result,reopened.uiState.value.activeTurnResolutionModal)
        assertEquals(report,reopened.uiState.value.playtestReport)
        assertEquals(vm.uiState.value.activeCombat,reopened.uiState.value.activeCombat)
        val pending=initial.copy(adventure=initial.adventure.copy(activeCombat=result.presentationStartState))
        assertTrue(repo.saveAtomic(pending).isSuccess)
        val recovered=RessonanciaViewModel(repo)
        assertEquals(result.events,recovered.uiState.value.activeTurnResolutionModal!!.events)
        val restoredReport=recovered.uiState.value.playtestReport!!
        assertEquals(report.naturalAttempts.sumOf {it.heroTurnLogs.size},restoredReport.naturalAttempts.sumOf {it.heroTurnLogs.size})
        assertEquals(restoredReport,RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
    }
    @Test fun nonExpiringReadyPartnerWithSparkCapacityAvoidsBridgePromotionAcrossReload() {
        val dir=temp.newFolder();val repo=SaveRepository(dir);prepare(repo,true)
        val vm=RessonanciaViewModel(repo);vm.continueSavedAdventure();vm.confirmActiveHeroPlan()
        val result=vm.uiState.value.activeTurnResolutionModal!!
        assertTrue(result.presentationStartState!!.planIlsa.paidActions.none {it.target is ActionTarget.PromotionTargets})
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
        assertTrue(vm.uiState.value.activeCombat!!.ilsa.hand.any {it.containsPhysicalId("e_1")})
        val merged=vm.uiState.value.activeCombat!!.ilsa.hand.single {it.containsPhysicalId("r_1")}
        assertEquals(mapOf("r_1" to HeroId.RHEN,"bridge_1" to HeroId.ILSA),merged.members.associate {it.id to it.owner})
        val report=vm.uiState.value.playtestReport
        val restored=RessonanciaViewModel(SaveRepository(dir));restored.confirmActiveHeroPlan()
        assertEquals(result,restored.uiState.value.activeTurnResolutionModal)
        assertEquals(report,restored.uiState.value.playtestReport)
    }
    @Test fun confirmedBridge6PlanRetainsItsPromotionAndPolicyAcrossFailedRecovery() {
        val dir=temp.newFolder();val repo=SaveRepository(dir);val saved=prepare(repo,true,oldConfirmed=true)
        val s=saved.adventure.activeCombat!!
        val expected=GameEngine.resolveTurn(s,s.planRhen,s.planIlsa,autoDiscardExcessForHeroes=setOf(HeroId.ILSA))
        val file=File(dir,"ressonancia_save_v1.json");val before=file.readBytes()
        repo.simulateWriteFailure=true;RessonanciaViewModel(repo)
        assertArrayEquals(before,file.readBytes())
        repo.simulateWriteFailure=false
        val vm=RessonanciaViewModel(repo);val result=vm.uiState.value.activeTurnResolutionModal!!
        assertEquals(s.planIlsa,result.presentationStartState!!.planIlsa)
        assertEquals(expected.events,result.events)
        assertEquals(1,result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)
        val report=vm.uiState.value.playtestReport!!
        assertEquals("bridge-6-elo-antecipado",report.naturalAttempts.flatMap {it.heroTurnLogs}.single {it.heroId==HeroId.ILSA}.botPolicyVersion)
        vm.confirmActiveHeroPlan()
        assertEquals(report,RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
    }

    /** Etapa 8 (regra de ouro 7): o save da dev.7 com o plano `bridge-7-elo-janela` do bot já confirmado no meio do turno resolve igual. */
    @Test fun dev7SaveWithConfirmedBridge7BotPlanMidTurnResolvesUnchangedWithoutReplanning() {
        for (receiving in listOf(true, false)) {
            val dir=temp.newFolder();val repo=SaveRepository(dir)
            val saved=Dev7ConfirmedBotPlanFixture.saveConfirmedMidTurn(repo,prepare(repo,receiving),HeroId.ILSA)
            Dev7ConfirmedBotPlanFixture.assertResolvesAsSavedThenPlansWithTheSoloPolicy(dir,saved,HeroId.ILSA)
        }
    }
}
