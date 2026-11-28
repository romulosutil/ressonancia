package br.com.ressonancia.core

import br.com.ressonancia.core.bot.FrozenBotPlannerV7
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FourPromotionStudyTest {
    private fun card(h:HeroId,id:String,a:CardAbilityId,rank:CardRank=CardRank.BRONZE):HandStack {
        val type=RulesetCatalogue.cardDefinition(a, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(a,type,rank,(1..rank.stars).map {PhysicalCard("${id}_$it",h,a,type)})
    }
    private fun fixture():CombatState {
        val s=GameEngine.setupCombat("four","a1",42L,listOf(EnemyKind.KAEL))
        return s.copy(initiative=HeroId.RHEN,rhen=s.rhen.copy(hand=listOf(
            card(HeroId.RHEN,"p",CardAbilityId.POSTURA_LEAO,CardRank.GOLD),
            card(HeroId.RHEN,"a",CardAbilityId.INVESTIDA_RUBRA),card(HeroId.RHEN,"b",CardAbilityId.IMPACTO_ALVORECER),
            card(HeroId.RHEN,"d",CardAbilityId.PONTE_FLAMEJANTE),card(HeroId.RHEN,"c",CardAbilityId.INVESTIDA_RUBRA),
            card(HeroId.RHEN,"e",CardAbilityId.PONTE_FLAMEJANTE)),drawPile=emptyList(),discardPile=emptyList()),
            ilsa=s.ilsa.copy(hand=listOf(card(HeroId.ILSA,"elo",CardAbilityId.ELO_INSPIRACAO,CardRank.GOLD)),
                drawPile=emptyList(),discardPile=emptyList()),
            enemies=s.enemies.map {it.copy(currentIntention=EnemyIntention("wait","Espera"))})
    }
    private fun consuming(s:CombatState)=HeroTurnPlan(HeroId.RHEN,isConfirmed=true,
        freeMove=PlannedAction(ActionVerb.FREE_MOVE,"c_1",ActionTarget.MoveDestination(MoveTarget.AfterAnchor("a_1"))),
        paidActions=listOf(PlannedAction(ActionVerb.PLAY,"d_1",ActionTarget.EnemyTarget(s.enemies.single().instanceId))))
    private fun preserving()=HeroTurnPlan(HeroId.RHEN,isConfirmed=true,
        paidActions=listOf(PlannedAction(ActionVerb.PLAY,"p_1",ActionTarget.HeroTarget(HeroId.RHEN))))
    private fun resolve(s:CombatState,r:HeroTurnPlan,i:HeroTurnPlan)=GameEngine.resolveTurn(s,r,i,
        autoDiscardExcessForHeroes=HeroId.entries.toSet())

    @Test fun identicalPublicStateAllowsBothMissingBridgesAndTwoValidBridgePromotions() {
        val s=fixture();val a=s.copy(planRhen=consuming(s));val b=s.copy(planRhen=preserving())
        assertEquals(a.publicPartnerStateFor(HeroId.ILSA),b.publicPartnerStateFor(HeroId.ILSA))
        val plan=FrozenBotPlannerV7.plan(a,HeroId.ILSA)
        assertEquals(plan,FrozenBotPlannerV7.plan(b,HeroId.ILSA))
        val lost=resolve(a,a.planRhen,plan);val kept=resolve(b,b.planRhen,plan)
        assertEquals(2,lost.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)
        assertEquals(0,lost.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertEquals(2,kept.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(kept.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue((lost.events+kept.events).filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
    }
    @Test fun boundedGuardCannotPromiseToKeepEveryHumanPromotionOpportunity() {
        val s=fixture().copy(planRhen=preserving())
        val baseline=resolve(s,s.planRhen,FrozenBotPlannerV7.plan(s,HeroId.ILSA))
        val selected=resolve(s,s.planRhen,FourPromotionEvaluation.planner(s,FourVariant.BOUNDED_PAIR_GUARD))
        assertEquals(2,baseline.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(selected.events.filterIsInstance<CombatDomainEvent.CardPromoted>().isEmpty())
        assertTrue(selected.nextState.ilsa.hand.any {it.containsPhysicalId("elo_1")} ||
            selected.nextState.ilsa.drawPile.any {it.id=="elo_1"} || selected.nextState.ilsa.discardPile.any {it.id=="elo_1"})
    }
    @Test fun everyExperimentalSelectorIsInvariantToSecretCommandsAndDoesNotMutateState() {
        val s=fixture();val a=s.copy(planRhen=consuming(s));val b=s.copy(planRhen=preserving())
        val before=Json.encodeToString(a)
        for(v in FourVariant.entries)assertEquals(FourPromotionEvaluation.planner(a,v),FourPromotionEvaluation.planner(b,v))
        assertEquals(before,Json.encodeToString(a))
    }

    private fun isolated():CombatState {
        val base=fixture()
        return base.copy(initiative=HeroId.ILSA,rhen=base.rhen.copy(hand=listOf(
            card(HeroId.RHEN,"a",CardAbilityId.INVESTIDA_RUBRA),card(HeroId.RHEN,"p",CardAbilityId.POSTURA_LEAO,CardRank.GOLD),
            card(HeroId.RHEN,"b",CardAbilityId.INVESTIDA_RUBRA),card(HeroId.RHEN,"bridge",CardAbilityId.PONTE_FLAMEJANTE),
            card(HeroId.RHEN,"c",CardAbilityId.INVESTIDA_RUBRA))))
    }
    @Test fun oneMoveBoundCoversAllFreeMovesAndAddsOnlyAfterExistingTargets() {
        val s=isolated();val public=s.publicPartnerStateFor(HeroId.ILSA).handView
        val target=public.first();assertEquals(2,FourPromotionPolicy.maximumStarsAfterOneMove(target,public))
        for(origin in s.rhen.hand)for(dest in listOf(MoveTarget.ToStart)+s.rhen.hand.filter {it!=origin}.map {MoveTarget.AfterAnchor(it.primaryPhysicalId)}) {
            val moved=GameEngine.simulateOwnActionForBot(s,HeroId.RHEN,"M",PlannedAction(ActionVerb.FREE_MOVE,
                origin.primaryPhysicalId,ActionTarget.MoveDestination(dest)),RulesetCatalogue.defaultRuleset)
            for(c in public.filter {it.cardType==CardType.ATTACK})assertTrue(moved.rhen.findStackByPhysicalId(c.primaryPhysicalId)!!.rank.stars<=
                FourPromotionPolicy.maximumStarsAfterOneMove(c,public))
        }
        val old=FrozenBotPlannerV7.plan(s,HeroId.ILSA)
        val extra=FourPromotionEvaluation.planner(s,FourVariant.ONE_MOVE_APPEND)
        val oldIds=(old.paidActions[0].target as ActionTarget.PromotionTargets).targetPhysicalCardIds
        val extraIds=(extra.paidActions[0].target as ActionTarget.PromotionTargets).targetPhysicalCardIds
        assertEquals(listOf("bridge_1"),oldIds)
        assertEquals(oldIds,extraIds.take(oldIds.size));assertEquals(2,extraIds.size)
    }
    @Test fun oneMoveExtrasAreNotAllowedAfterThePartnersPaidWindow() {
        val s=isolated().copy(initiative=HeroId.RHEN)
        assertEquals(FrozenBotPlannerV7.plan(s,HeroId.ILSA),FourPromotionEvaluation.planner(s,FourVariant.ONE_MOVE_APPEND))
    }
}
