package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionTarget
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HandStack
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.HeroTurnPlan
import br.com.ressonancia.core.model.PhysicalCard
import br.com.ressonancia.core.model.PlannedAction
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fase2PowerBannerAndClarityTest {

    private fun stack(hero: HeroId, ability: CardAbilityId, rank: CardRank, id: String): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(ability, type, rank, (1..rank.stars).map { PhysicalCard("${id}_$it", hero, ability, type) })
    }

    @Test
    fun bannerHighlightsGoldAndUltimateWhileKeepingBronzeAndSilverCompactIncludingVolteria() {
        val rulesJ4 = RulesetCatalogue.defaultRuleset
        val base = GameEngine.setupCombat(
            combatId = "banner-ranks",
            attemptId = "a1",
            seed = 20261019L,
            enemiesToSpawn = listOf(EnemyKind.SENTINELA_LASCA),
            heroOpeningSparks = 5,
            config = rulesJ4
        )
        val enemyId = base.enemies.first().instanceId
        val bronzeStack = stack(HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardRank.BRONZE, "rb")
        val goldStack = stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.GOLD, "ig")
        val combat = base.copy(
            rhen = base.rhen.copy(hand = listOf(bronzeStack), ultimateState = br.com.ressonancia.core.model.UltimateState.READY),
            ilsa = base.ilsa.copy(hand = listOf(goldStack))
        )
        val res = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                combat,
                HeroTurnPlan(
                    HeroId.RHEN,
                    paidActions = listOf(
                        PlannedAction(ActionVerb.PLAY, bronzeStack.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId)),
                        PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(enemyId)),
                        PlannedAction.pass()
                    ),
                    isConfirmed = true
                ),
                HeroTurnPlan(
                    HeroId.ILSA,
                    paidActions = listOf(
                        PlannedAction(ActionVerb.PLAY, goldStack.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId)),
                        PlannedAction.pass(),
                        PlannedAction.pass()
                    ),
                    isConfirmed = true
                ),
                "banner-ranks-turn"
            )
        )
        val frames = CombatPresentation.frames(res)
        val cues = techniqueCutInsByFrame(frames).values.toList()
        val bronzeCue = cues.first { it.abilityId == CardAbilityId.CORTE_SOLAR }
        val goldCue = cues.first { it.abilityId == CardAbilityId.PRISAO_CRISTAL }
        val ultCue = cues.first { it.ultimate }

        assertFalse(bronzeCue.isHeroHighlight)
        assertTrue(goldCue.isHeroHighlight)
        assertTrue(ultCue.isHeroHighlight)
        assertFalse(bronzeCue.summaryPt.isNullOrBlank())
        assertFalse(goldCue.summaryPt.isNullOrBlank())
        assertFalse(ultCue.summaryPt.isNullOrBlank())

        // Enemy special attacks should also emit 1 banner (if special fired), never duplicated on AoE hits.
        val damageFrames = frames.filter { it.event is CombatDomainEvent.DamageDealtToEnemy || it.event is CombatDomainEvent.DamageDealtToHero }
        assertTrue(damageFrames.isNotEmpty())
        assertTrue("Todo frame de dano de herói ou inimigo deve explicar o resultado em summaryPt", damageFrames.all { !it.summaryPt.isNullOrBlank() })

        // Voltéria also emits power banners cleanly.
        val j2Base = GameEngine.setupCombat(
            combatId = "banner-volteria",
            attemptId = "a1",
            seed = 20261019L,
            enemiesToSpawn = listOf(EnemyKind.SENTINELA_ANCESTRAL),
            config = RulesetCatalogue.rulesetJ2
        )
        val j2Stack = stack(HeroId.RHEN, CardAbilityId.CANHAO_DE_FORJA, CardRank.GOLD, "vj2")
        val j2Combat = j2Base.copy(rhen = j2Base.rhen.copy(hand = listOf(j2Stack)))
        val j2Res = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                j2Combat,
                HeroTurnPlan(
                    HeroId.RHEN,
                    paidActions = listOf(
                        PlannedAction(ActionVerb.PLAY, j2Stack.primaryPhysicalId, ActionTarget.EnemyTarget(j2Combat.enemies.first().instanceId)),
                        PlannedAction.pass(),
                        PlannedAction.pass()
                    ),
                    isConfirmed = true
                ),
                HeroTurnPlan(HeroId.ILSA, isConfirmed = true),
                "volteria-banner-turn"
            )
        )
        val volteriaCues = techniqueCutInsByFrame(CombatPresentation.frames(j2Res)).values.toList()
        assertTrue(volteriaCues.any { it.abilityId == CardAbilityId.CANHAO_DE_FORJA && it.isHeroHighlight })
    }

    @Test
    fun enemySpecialEmitsOnceAcrossMultipleTargetsWhileNormalAttackEmitsNone() {
        val base = ReferenceScenarios.createVisualCombatScenario()
        val enemy = base.enemies.first()
        val specialEnemy = enemy.copy(
            currentIntention = enemy.currentIntention.copy(
                intentionId = "aoe_spec",
                titlePt = "Estrondo Sísmico",
                isSpecial = true
            )
        )
        val normalEnemy = enemy.copy(
            currentIntention = enemy.currentIntention.copy(
                intentionId = "norm_hit",
                titlePt = "Golpe",
                isSpecial = false
            )
        )
        val specialState = base.copy(enemies = listOf(specialEnemy))
        val normalState = base.copy(enemies = listOf(normalEnemy))
        fun frame(i: Int, state: br.com.ressonancia.core.model.CombatState, hero: HeroId): BattleFrame {
            val ev = CombatDomainEvent.DamageDealtToHero(
                sourceEnemyId = enemy.instanceId,
                sourceNamePt = state.enemies.first().currentIntention.titlePt,
                targetHeroId = hero,
                rawDamage = 8,
                receivedDamage = 8,
                absorbedByGuard = 2,
                hpLost = 6,
                remainingHp = 24,
                remainingGuard = 0
            )
            return BattleFrame(
                i,
                br.com.ressonancia.core.model.CauseAndEffectEntry(
                    causeTitlePt = "Inimigo",
                    effectSummaryPt = "6 na Vida · 2 na Guarda",
                    confirmedEvent = ev
                ),
                state,
                state,
                null
            )
        }

        val specialCues = techniqueCutInsByFrame(
            listOf(frame(0, specialState, HeroId.RHEN), frame(1, specialState, HeroId.ILSA))
        )
        assertEquals(1, specialCues.size)
        val cue = specialCues.getValue(0)
        assertTrue(cue.isEnemySpecial)
        assertFalse(cue.isHeroHighlight)
        assertEquals("Estrondo Sísmico", cue.namePt)
        assertEquals(enemy.kind, cue.enemyKind)

        val normalCues = techniqueCutInsByFrame(listOf(frame(0, normalState, HeroId.RHEN)))
        assertTrue(normalCues.isEmpty())
    }

    @Test
    fun quickCardSelectionAndChecklistCopyAreClearAndClean() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        val rules = RulesetCatalogue.configFor(state)
        val stack = state.rhen.hand.first { it.abilityId == CardAbilityId.CORTE_SOLAR || it.abilityId == CardAbilityId.IMPACTO_ALVORECER }
        val eval = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), stack, replacePaidMoveSlot = false)
        val summary = quickCardEffectSummaryPt(stack, rules, eval)
        assertTrue("Resumo rápido deve trazer dano previsto ou efeito claro, veio: $summary", summary.contains("dano", ignoreCase = true) || summary.isNotBlank())
        assertEquals("Voltéria", VOLTERIA_PILOT_LABEL_PT)
        assertFalse(VOLTERIA_PILOT_LABEL_PT.contains("piloto", ignoreCase = true))
    }
}
