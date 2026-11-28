package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class RemainingPromotionStudyTest {
    private fun card(h:HeroId,id:String,a:CardAbilityId,rank:CardRank=CardRank.BRONZE):HandStack {
        val t=RulesetCatalogue.cardDefinition(a, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(a,t,rank,(1..rank.stars).map {PhysicalCard("${id}_$it",h,a,t)})
    }
    private fun fixture():CombatState {
        val s=GameEngine.setupCombat("remaining","a1",42L,listOf(EnemyKind.KAEL))
        return s.copy(initiative=HeroId.ILSA,
            rhen=s.rhen.copy(hand=listOf(card(HeroId.RHEN,"a",CardAbilityId.IMPACTO_ALVORECER)),drawPile=emptyList(),discardPile=emptyList()),
            ilsa=s.ilsa.copy(hand=listOf(card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER)),
                drawPile=emptyList(),discardPile=emptyList(),ultimateState=UltimateState.READY,ultimateTurnsRemaining=1,sparks=6),
            enemies=s.enemies.map {it.copy(currentIntention=EnemyIntention("wait","Espera"))})
    }
    @Test fun promotingBeforeAnUncoordinatedUltimateUsesTheTargetAndKeepsTheUltimate() {
        val s=fixture()
        val baseline=RemainingPromotionPlanner(RemainingPromotionVariant.BASELINE,false).plan(s,HeroId.ILSA)
        val candidate=RemainingPromotionPlanner(RemainingPromotionVariant.ELO_BEFORE_LONE_U,false).plan(s,HeroId.ILSA)
        assertEquals(ActionVerb.ULTIMATE,baseline.paidActions.first().verb)
        assertTrue(candidate.paidActions.first().target is ActionTarget.PromotionTargets)
        assertEquals(ActionVerb.ULTIMATE,candidate.paidActions[1].verb)
        val r=HeroTurnPlan(HeroId.RHEN,paidActions=listOf(PlannedAction(ActionVerb.PLAY,"a_1",ActionTarget.EnemyTarget(s.enemies.single().instanceId))))
        val old=GameEngine.resolveTurn(s,r,baseline)
        val new=GameEngine.resolveTurn(s,r,candidate)
        assertEquals(1,old.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)
        assertTrue(new.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertEquals(1,new.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(new.nextState.ilsa.firstUltimateUsedTurn!=null)
    }
    @Test fun aCoordinatedUltimateRetainsItsExistingPriority() {
        val base=fixture()
        val s=base.copy(rhen=base.rhen.copy(ultimateState=UltimateState.READY,ultimateTurnsRemaining=2,sparks=6))
        assertEquals(ActionVerb.ULTIMATE,RemainingPromotionPlanner(RemainingPromotionVariant.ELO_BEFORE_LONE_U,false)
            .plan(s,HeroId.ILSA).paidActions.first().verb)
    }
    @Test fun isolatedBronzeBoundHoldsForEveryFreeMoveAndHiddenAttackAssignment() {
        for(mask in 0..7) {
            val base=fixture()
            val attacks=(0..2).map {n -> card(HeroId.RHEN,"a$n",if(mask and (1 shl n)==0) CardAbilityId.IMPACTO_ALVORECER else CardAbilityId.INVESTIDA_RUBRA)}
            val hand=listOf(attacks[0],card(HeroId.RHEN,"b",CardAbilityId.PONTE_FLAMEJANTE),attacks[1],
                card(HeroId.RHEN,"p",CardAbilityId.POSTURA_LEAO),attacks[2],card(HeroId.RHEN,"c",CardAbilityId.PONTE_FLAMEJANTE))
            val s=base.copy(rhen=base.rhen.copy(hand=hand))
            val public=s.publicPartnerStateFor(HeroId.ILSA)
            val target=public.handView.first()
            assertTrue(RemainingPromotionPolicy.rankCompatible(RemainingPromotionVariant.EARLY_GOLD_BOUND,target,public.handView,
                CardRank.SILVER,HeroId.ILSA,0,false))
            assertFalse(RemainingPromotionPolicy.rankCompatible(RemainingPromotionVariant.EARLY_GOLD_BOUND,target,public.handView,
                CardRank.SILVER,HeroId.RHEN,0,false))
            for(origin in hand) for(dest in listOf(MoveTarget.ToStart)+hand.filter {it!=origin}.map {MoveTarget.AfterAnchor(it.primaryPhysicalId)}) {
                val next=GameEngine.simulateOwnActionForBot(s,HeroId.RHEN,"M",PlannedAction(ActionVerb.FREE_MOVE,origin.primaryPhysicalId,
                    ActionTarget.MoveDestination(dest)),RulesetCatalogue.defaultRuleset)
                for(attack in attacks) assertTrue(next.rhen.findStackByPhysicalId(attack.primaryPhysicalId)!!.rank!=CardRank.GOLD)
            }
        }
    }
    @Test fun allExperimentalPlansAreIndependentOfSecretCommandsNamesDeckAndRng() {
        val s=fixture();val public=s.publicPartnerStateFor(HeroId.ILSA);val before=Json.encodeToString(s)
        val hidden=s.copy(planRhen=HeroTurnPlan(HeroId.RHEN,freeMove=PlannedAction(ActionVerb.FREE_MOVE,"secret"),
            paidActions=listOf(PlannedAction(ActionVerb.PLAY,"secret"))),rhen=s.rhen.copy(hand=s.rhen.hand.map {it.copy(
                abilityId=CardAbilityId.INVESTIDA_RUBRA,members=it.members.map {c -> c.copy(abilityId=CardAbilityId.INVESTIDA_RUBRA)})},
                drawPile=RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetCatalogue.defaultRuleset).reversed()),rng=s.rng.copy(currentState=123L,stepCount=999L))
        for(v in RemainingPromotionVariant.entries) {
            val planner=RemainingPromotionPlanner(v,false)
            assertEquals(planner.plan(s,HeroId.ILSA,public),planner.plan(hidden,HeroId.ILSA,public))
        }
        assertEquals(before,Json.encodeToString(s))
    }
}
