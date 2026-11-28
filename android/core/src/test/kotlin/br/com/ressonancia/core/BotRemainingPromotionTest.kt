package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.FrozenBotPlannerV5
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class BotRemainingPromotionTest {
    private fun card(h:HeroId,id:String,a:CardAbilityId,rank:CardRank=CardRank.BRONZE):HandStack {
        val type=RulesetCatalogue.cardDefinition(a, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(a,type,rank,(1..rank.stars).map {PhysicalCard("${id}_$it",h,a,type)})
    }
    private fun fixture(bridge:Boolean):CombatState {
        val s=GameEngine.setupCombat("integrated","a1",42L,listOf(EnemyKind.KAEL))
        return s.copy(initiative=if(bridge)HeroId.RHEN else HeroId.ILSA,
            rhen=s.rhen.copy(hand=listOf(card(HeroId.RHEN,"r",if(bridge)CardAbilityId.PONTE_FLAMEJANTE else CardAbilityId.IMPACTO_ALVORECER)),
                drawPile=emptyList(),discardPile=emptyList()),
            ilsa=s.ilsa.copy(hand=if(bridge)listOf(card(HeroId.ILSA,"b",CardAbilityId.PONTE_FLAMEJANTE),
                card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER))
                else listOf(card(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER)),
                drawPile=emptyList(),discardPile=emptyList(),sparks=if(bridge)0 else 6,
                ultimateState=if(bridge)UltimateState.INACTIVE else UltimateState.READY,ultimateTurnsRemaining=if(bridge)0 else 1),
            enemies=s.enemies.map {it.copy(currentIntention=EnemyIntention("wait","Espera"))})
    }
    @Test fun unsignalledReceivingEdgeAvoidsMissingTargetAndPreservesPhysicalOwners() {
        val s=fixture(true)
        val r=HeroTurnPlan(HeroId.RHEN,paidActions=listOf(PlannedAction(ActionVerb.BRIDGE,"r_1",ActionTarget.HeroTarget(HeroId.ILSA))))
        val old=GameEngine.resolveTurn(s,r,FrozenBotPlannerV5.plan(s,HeroId.ILSA))
        assertEquals(1,old.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)
        val plan=BotPlanner.plan(s,HeroId.ILSA)
        val result=GameEngine.resolveTurn(s,r,plan)
        assertTrue(plan.paidActions.none {it.target is ActionTarget.PromotionTargets})
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
        val merged=result.nextState.ilsa.hand.single {it.containsPhysicalId("r_1")}
        assertEquals(mapOf("r_1" to HeroId.RHEN,"b_1" to HeroId.ILSA),merged.members.associate {it.id to it.owner})
        assertTrue(result.nextState.ilsa.hand.any {it.containsPhysicalId("e_1")})
    }
    @Test fun expiringOrLowHealthLoneUltimateFollowsEloAndBothResolve() {
        for(lowHp in listOf(false,true)) {
            val base=fixture(false)
            val s=if(lowHp)base.copy(ilsa=base.ilsa.copy(ultimateTurnsRemaining=2),
                enemies=base.enemies.map {it.copy(hp=it.maxHp/5)})else base
            val plan=BotPlanner.plan(s,HeroId.ILSA)
            assertTrue(plan.paidActions[0].target is ActionTarget.PromotionTargets)
            assertEquals(ActionVerb.ULTIMATE,plan.paidActions[1].verb)
            val r=HeroTurnPlan(HeroId.RHEN,paidActions=listOf(PlannedAction(ActionVerb.PLAY,"r_1",ActionTarget.EnemyTarget(s.enemies.single().instanceId))))
            val result=GameEngine.resolveTurn(s,r,plan)
            assertEquals(1,result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
            assertNotNull(result.nextState.ilsa.firstUltimateUsedTurn)
        }
    }
    @Test fun publicCoordinationKeepsUltimateFirstForReadyStateOrPing() {
        val base=fixture(false)
        for(s in listOf(base.copy(rhen=base.rhen.copy(ultimateState=UltimateState.READY,ultimateTurnsRemaining=2,sparks=6)),
            base.copy(planRhen=HeroTurnPlan(HeroId.RHEN,pings=listOf(PingType.ULTIMATE_READY))))) {
            assertEquals(ActionVerb.ULTIMATE,BotPlanner.plan(s,HeroId.ILSA).paidActions[0].verb)
        }
    }
    @Test fun bothNewBranchesIgnoreSecretsRemainDeterministicAndDoNotMutateInput() {
        for(s in listOf(fixture(true),fixture(false))) {
            val public=s.publicPartnerStateFor(HeroId.ILSA)
            val bytes=Json.encodeToString(s)
            val expected=BotPlanner.plan(s,HeroId.ILSA,public)
            val hidden=s.copy(planRhen=HeroTurnPlan(HeroId.RHEN,freeMove=PlannedAction(ActionVerb.FREE_MOVE,"secret"),
                paidActions=listOf(PlannedAction(ActionVerb.PLAY,"secret"))),
                rhen=s.rhen.copy(hand=s.rhen.hand.map {c -> if(c.cardType==CardType.ATTACK)c.copy(
                    abilityId=CardAbilityId.INVESTIDA_RUBRA,members=c.members.map {it.copy(abilityId=CardAbilityId.INVESTIDA_RUBRA)})else c},
                    drawPile=RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetCatalogue.defaultRuleset).reversed()),
                rng=s.rng.copy(currentState=913L,stepCount=444L))
            assertEquals(expected,BotPlanner.plan(hidden,HeroId.ILSA,public))
            assertEquals(expected,BotPlanner.plan(s,HeroId.ILSA,public))
            assertEquals(bytes,Json.encodeToString(s))
            assertEquals(BotPlanner.POLICY_VERSION,expected.botPolicyVersion)
        }
    }
}
