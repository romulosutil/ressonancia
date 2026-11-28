package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.PublicPromotionAssessment
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HandAndMergeRules
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class BotWindowPromotionTest {
    private fun stack(h:HeroId,id:String,a:CardAbilityId,rank:CardRank=CardRank.BRONZE,inspired:Boolean=false):HandStack {
        val type=RulesetCatalogue.cardDefinition(a, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(a,type,rank,(1..rank.stars).map {PhysicalCard("${id}_$it",h,a,type)},inspired=inspired)
    }
    private fun fixture():CombatState {
        val s=GameEngine.setupCombat("eight","a1",42L,listOf(EnemyKind.KAEL))
        return s.copy(initiative=HeroId.ILSA,rhen=s.rhen.copy(hand=listOf(
            stack(HeroId.RHEN,"a",CardAbilityId.IMPACTO_ALVORECER),stack(HeroId.RHEN,"b",CardAbilityId.INVESTIDA_RUBRA)),
            drawPile=emptyList(),discardPile=emptyList()),
            ilsa=s.ilsa.copy(hand=listOf(stack(HeroId.ILSA,"e",CardAbilityId.ELO_INSPIRACAO,CardRank.SILVER)),
                drawPile=emptyList(),discardPile=emptyList()),
            enemies=s.enemies.map {it.copy(currentIntention=EnemyIntention("wait","Espera"))})
    }
    @Test fun extraPromotionIsAllowedOnlyBeforeAnyPartnerPaidWindow() {
        val s=fixture()
        val planner=BotPlanner
        assertTrue(planner.plan(s,HeroId.ILSA).paidActions[0].target is ActionTarget.PromotionTargets)
        assertTrue(planner.plan(s.copy(initiative=HeroId.RHEN),HeroId.ILSA).paidActions.none {it.target is ActionTarget.PromotionTargets})
    }
    @Test fun previouslyEligibleTargetKeepsPriorityOverAnExtraAttack() {
        val s=fixture().let {it.copy(rhen=it.rhen.copy(hand=it.rhen.hand+stack(HeroId.RHEN,"c",CardAbilityId.PONTE_FLAMEJANTE)))}
        val plan=BotPlanner.plan(s,HeroId.ILSA)
        assertEquals(ActionTarget.PromotionTargets(listOf("c_1")),plan.paidActions[0].target)
    }
    @Test fun ultimateRiskRestrictionRespectsSparkCapacityExpiryCoordinationAndHealth() {
        val s=fixture();val max=RulesetCatalogue.defaultRuleset.sparkMeterMax
        val partner=s.publicPartnerStateFor(HeroId.ILSA).copy(ultimateState=UltimateState.READY,ultimateTurnsRemaining=2)
        val own=s.ilsa.copy(ultimateState=UltimateState.INACTIVE,sparks=max-1)
        val enemy=s.enemies.single()
        fun allow(p:PartnerPublicState=partner,o:HeroCombatState=own,e:EnemyCombatState=enemy)=
            PublicPromotionAssessment.allowsFirstUltimateWindow(p,o,e,max)
        assertFalse(allow())
        assertTrue(allow(o=own.copy(sparks=max)))
        assertTrue(allow(p=partner.copy(ultimateTurnsRemaining=1)))
        assertTrue(allow(o=own.copy(ultimateState=UltimateState.READY)))
        assertTrue(allow(o=own.copy(usedUltimateThisTurn=true)))
        assertTrue(allow(e=enemy.copy(hp=enemy.maxHp/5)))
    }
    @Test fun publicFusionBoundCoversEveryFreeMoveForStableHiddenAttackAssignments() {
        var cases=0
        for(positions in 0..63) {
            if(Integer.bitCount(positions)!=3)continue
            for(ranks in 0..7)for(names in 0..7) {
                var n=0
                val hand=(0..5).map {pos -> if(positions and (1 shl pos)!=0) {
                    val idx=n++
                    stack(HeroId.RHEN,"a$idx",if(names and (1 shl idx)==0)CardAbilityId.IMPACTO_ALVORECER else CardAbilityId.INVESTIDA_RUBRA,
                        if(ranks and (1 shl idx)==0)CardRank.BRONZE else CardRank.SILVER)
                }else stack(HeroId.RHEN,"p$pos",CardAbilityId.POSTURA_LEAO,inspired=true)}
                if(HandAndMergeRules.stabilizeMerges(HeroId.RHEN,hand,false,mutableListOf()).first!=hand)continue
                val base=fixture();val s=base.copy(rhen=base.rhen.copy(hand=hand))
                val public=s.publicPartnerStateFor(HeroId.ILSA).handView
                val bounds=public.filter {it.cardType==CardType.ATTACK}.associate {
                    it.primaryPhysicalId to PublicPromotionAssessment.maximumFusionStars(it,public)}
                for(origin in hand)for(dest in listOf(MoveTarget.ToStart)+hand.filter {it!=origin}.map {MoveTarget.AfterAnchor(it.primaryPhysicalId)}) {
                    val next=GameEngine.simulateOwnActionForBot(s,HeroId.RHEN,"M",PlannedAction(ActionVerb.FREE_MOVE,
                        origin.primaryPhysicalId,ActionTarget.MoveDestination(dest)),RulesetCatalogue.defaultRuleset)
                    for((id,bound)in bounds)assertTrue("Public bound violated",next.rhen.findStackByPhysicalId(id)!!.rank.stars<=bound)
                }
                cases++
            }
        }
        assertTrue(cases>100)
    }
    @Test fun sparkCapacityChangesTheReadyUltimateRiskWithoutReadingItsChosenAction() {
        val base=fixture();val max=RulesetCatalogue.defaultRuleset.sparkMeterMax
        val s=base.copy(initiative=HeroId.RHEN,rhen=base.rhen.copy(
            hand=listOf(stack(HeroId.RHEN,"bridge",CardAbilityId.PONTE_FLAMEJANTE)),
            ultimateState=UltimateState.READY,ultimateTurnsRemaining=2,sparks=max),
            ilsa=base.ilsa.copy(sparks=max-1),planRhen=HeroTurnPlan(HeroId.RHEN,pings=listOf(PingType.BRIDGE)))
        val guarded=BotPlanner.plan(s,HeroId.ILSA)
        assertTrue(guarded.paidActions.none {it.target is ActionTarget.PromotionTargets})
        val surprise=s.copy(planRhen=s.planRhen.copy(paidActions=listOf(PlannedAction(ActionVerb.ULTIMATE))))
        assertEquals(guarded,BotPlanner.plan(surprise,HeroId.ILSA))
        assertTrue(BotPlanner.plan(s.copy(ilsa=s.ilsa.copy(sparks=max)),HeroId.ILSA).paidActions[0].target is ActionTarget.PromotionTargets)
    }

    @Test fun integratedPlansIgnoreSecretCommandsNamesDeckAndFutureRng() {
        val base=fixture()
        for(ownSparks in listOf(0,RulesetCatalogue.defaultRuleset.sparkMeterMax)) {
            val s=base.copy(rhen=base.rhen.copy(ultimateState=UltimateState.READY,ultimateTurnsRemaining=2),
                ilsa=base.ilsa.copy(sparks=ownSparks))
            val public=s.publicPartnerStateFor(HeroId.ILSA);val before=Json.encodeToString(s)
            val hidden=s.copy(planRhen=HeroTurnPlan(HeroId.RHEN,paidActions=listOf(PlannedAction(ActionVerb.PLAY,"secret"))),
                rhen=s.rhen.copy(hand=s.rhen.hand.map {it.copy(abilityId=CardAbilityId.INVESTIDA_RUBRA,
                    members=it.members.map {c->c.copy(abilityId=CardAbilityId.INVESTIDA_RUBRA)})},
                    drawPile=RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetCatalogue.defaultRuleset).reversed()),
                rng=s.rng.copy(currentState=718L,stepCount=999L))
            run {
                val planner=BotPlanner
                assertEquals(planner.plan(s,HeroId.ILSA,public),planner.plan(hidden,HeroId.ILSA,public))
            }
            assertEquals(before,Json.encodeToString(s))
        }
    }
}

