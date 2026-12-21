package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.prototype.ui.vfx.VfxEngine
import org.junit.Assert.*
import org.junit.Test

/** MOB-5 ≡ DS-2 parcial: ritmo do replay, vibração e mote da Centelha. Só leitura de quadros confirmados. */
class ReplayRhythmTest {
    private val j4: RulesetConfig = RulesetCatalogue.closedTestJourneyRuleset

    private fun stack(id: String, hero: HeroId, ability: CardAbilityId, type: CardType, rank: CardRank = CardRank.BRONZE) =
        HandStack(ability, type, rank, listOf(PhysicalCard(id, hero, ability, type)))

    private fun bare(enemies: List<EnemyKind>): CombatState =
        GameEngine.setupCombat("rhythm", "attempt", 20261021L, enemies, config = RulesetCatalogue.rulesetT1)
            .updateHero(HeroId.RHEN) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList(), guard = 0) }
            .updateHero(HeroId.ILSA) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList(), guard = 0) }

    private fun synthetic(start: CombatState, events: List<CombatDomainEvent>): List<BattleFrame> {
        val result = TurnResolutionResult("synthetic", 1, start, events, emptyList(),
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, RulesetCatalogue.defaultRuleset), presentationStartState = start)
        return CombatPresentation.frames(result)
    }

    /** Every turn of bot-vs-bot fights in the live journey ruleset (J.4): the "typical turn" sample. */
    private fun botTurns(groups: List<List<EnemyKind>>, seeds: LongRange): List<TurnResolutionResult> = buildList {
        for (enemies in groups) for (seed in seeds) {
            var state = GameEngine.setupCombat("ref_$seed", "a", seed, enemies, config = j4)
            var turn = 0
            while (state.phase == CombatPhase.PLANNING && turn < 30) {
                val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                val result = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = j4),
                    BotPlanner.plan(public, HeroId.ILSA, config = j4), "ref_${seed}_${turn++}",
                    autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = j4)
                add(result)
                state = result.nextState
            }
        }
    }

    private val groups = listOf(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO))

    @Test fun minorBeatsPlayAtHalfTimeAndEverythingElseKeepsItsTime() {
        val frames = botTurns(groups, 1L..6L).flatMap { CombatPresentation.frames(it) }
        var minor = 0
        for (frame in frames) {
            if (frame.isMinorBeat) {
                minor++
                assertEquals("${frame.event} (miúdo) toca a metade", (frame.baseDurationMs * MINOR_BEAT_SCALE).toInt(), frame.durationMs)
            } else {
                assertEquals("${frame.event} fica com o tempo de antes", frame.baseDurationMs, frame.durationMs)
            }
        }
        assertTrue("A amostra precisa ter quadros miúdos", minor > 0)
        assertTrue("Fusão na amostra", frames.any { it.event is CombatDomainEvent.HandMerged && it.isFeatured })
        assertTrue("Acerto na amostra", frames.any { it.isHit && !it.isMinorBeat })
    }

    @Test fun minorAndClimaxFramesHaveTheExpectedTimes() {
        val start = bare(listOf(EnemyKind.KAEL))
        val enemy = start.enemies.single()
        val merge = synthetic(start, listOf(CombatDomainEvent.HandMerged(HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardRank.SILVER,
            listOf("a", "b"), fromDrawOrUninspire = false))).single()
        assertTrue(merge.isMinorBeat)
        assertEquals(700, merge.baseDurationMs)
        assertEquals(350, merge.durationMs)
        val guard = synthetic(start, listOf(CombatDomainEvent.GuardGainedByHero(HeroId.RHEN, 4, 4, "Postura"))).single()
        assertNull(guard.card)
        assertEquals(140, guard.durationMs)
        val spark = synthetic(start, listOf(CombatDomainEvent.SparkGained(HeroId.RHEN, "Fusão", 1, 1))).single()
        assertEquals(140, spark.durationMs)
        // Climax and blows keep their time: Ressonância 1050, enemy blow 760/900, Quebra 850.
        val resonance = synthetic(start.copy(enemies = listOf(enemy.copy(hp = 320))), listOf(
            CombatDomainEvent.DamageDealtToEnemy(null, "Ressonância", enemy.instanceId, "Kael", 30, 30, 10, 20, 300, 0, isResonance = true)
        )).first()
        assertFalse(resonance.isMinorBeat)
        assertEquals(1050, resonance.durationMs)
        val blow = synthetic(start, listOf(CombatDomainEvent.DamageDealtToHero(enemy.instanceId, "Kael", HeroId.RHEN, 12, 12, 0, 12, 68, 0))).single()
        assertEquals(blow.baseDurationMs, blow.durationMs)
        val broken = synthetic(start, listOf(CombatDomainEvent.EnemyBlowBroken(enemy.instanceId, "Kael", "Golpe", HeroId.ILSA,
            isSpecial = false, dispersedEnemyIds = emptyList()))).single()
        assertEquals(850, broken.durationMs)
    }

    /**
     * Reference turn: wall time of the replay at 1x (sum of the featured frames, hitstop and cut-in floor included, the same formula as
     * the screen) before MOB-5 (base table) and after. Printed for the report; the after time can only go down.
     */
    @Test fun referenceTurnReplayTimeBeforeAndAfter() {
        val turns = botTurns(groups, 1L..10L)
        val before = turns.map { r -> playbackTurnWallMs(CombatPresentation.frames(r)) { it.baseDurationMs } }
        val after = turns.map { r -> playbackTurnWallMs(CombatPresentation.frames(r)) }
        turns.indices.forEach { assertTrue(after[it] <= before[it]) }
        assertTrue(after.sum() < before.sum())
        fun median(xs: List<Int>) = xs.sorted().let { (it[(it.size - 1) / 2] + it[it.size / 2]) / 2 }
        val reference = turns.first()
        val refBefore = before.first()
        val refAfter = after.first()
        println("MOB-5 turno de referência (J.4, 2 Eco-Lobos, semente 1, turno 1, bot nos dois lados): antes=${refBefore} ms, depois=${refAfter} ms, " +
            "quadros em destaque=${CombatPresentation.frames(reference).count { it.isFeatured }}")
        println("MOB-5 amostra: ${turns.size} turnos; mediana antes=${median(before)} ms, depois=${median(after)} ms; " +
            "média antes=${before.average().toInt()} ms, depois=${after.average().toInt()} ms; " +
            "p90 antes=${before.sorted()[before.size * 9 / 10]} ms, depois=${after.sorted()[after.size * 9 / 10]} ms")
    }

    @Test fun holdingTheStagePlaysAtTwiceTheSpeedOnTopOfTheButton() {
        assertEquals(1, playbackSpeed(1, holding = false))
        assertEquals(2, playbackSpeed(2, holding = false))
        assertEquals(2, playbackSpeed(1, holding = true))
        assertEquals(2, playbackSpeed(2, holding = true))
        assertEquals(1, playbackSpeed(0, holding = false))
    }

    @Test fun hapticsFollowTheSwitchAndReducedMotion() {
        assertTrue(battleHapticsAllowed(enabled = true, reducedMotion = false))
        assertFalse(battleHapticsAllowed(enabled = false, reducedMotion = false))
        assertFalse(battleHapticsAllowed(enabled = true, reducedMotion = true))
        assertFalse(battleHapticsAllowed(enabled = false, reducedMotion = true))
    }

    @Test fun hapticsMarkTheBigMomentsOnceAndNeverRepeatTheSameEvent() {
        val start = bare(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val (a, b) = start.enemies
        val frames = synthetic(start, listOf(
            CombatDomainEvent.DamageDealtToHero(a.instanceId, "Eco-Lobo", HeroId.RHEN, 5, 5, 0, 5, start.rhen.hp - 5, 0),
            // Same wolf, same hero again: a repeated event, no second pulse.
            CombatDomainEvent.DamageDealtToHero(a.instanceId, "Eco-Lobo", HeroId.RHEN, 5, 5, 0, 5, start.rhen.hp - 10, 0),
            // Blocked by Guarda: no Vida lost, no pulse.
            CombatDomainEvent.DamageDealtToHero(b.instanceId, "Eco-Lobo", HeroId.ILSA, 4, 4, 4, 0, start.ilsa.hp, 0),
            // The other wolf on Rhen: a new event.
            CombatDomainEvent.DamageDealtToHero(b.instanceId, "Eco-Lobo", HeroId.RHEN, 5, 5, 0, 5, start.rhen.hp - 15, 0),
            CombatDomainEvent.DamageDealtToEnemy(null, "Ressonância", a.instanceId, "Eco-Lobo", 30, 30, 0, a.hp, 0, 0, isResonance = true),
            CombatDomainEvent.EnemyBlowBroken(b.instanceId, "Eco-Lobo", "Mordida", HeroId.ILSA, isSpecial = false, dispersedEnemyIds = emptyList())
        ))
        val haptics = battleHapticsByFrame(frames)
        val hits = frames.filter { it.isFeatured }
        assertEquals(BattleHapticMoment.HURT, haptics[hits[0].index])
        assertNull("Mesmo lobo, mesmo herói: não repete", haptics[hits[1].index])
        assertNull("Só Guarda: não vibra", haptics[hits[2].index])
        assertEquals(BattleHapticMoment.HURT, haptics[hits[3].index])
        // The resonance kills the first wolf: one pulse for the frame (Ressonância has priority), never two.
        assertEquals(BattleHapticMoment.RESONANCE, haptics[hits[4].index])
        assertEquals(BattleHapticMoment.BREAK, haptics[hits[5].index])
        assertTrue("Só quadros em destaque vibram", haptics.keys.all { idx -> frames.first { it.index == idx }.isFeatured })
        assertEquals(4, haptics.size)
    }

    @Test fun aGoldAreaAttackVibratesOnceNotOncePerTarget() {
        val card = stack("area", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK, CardRank.GOLD)
        val start = bare(listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)).updateHero(HeroId.RHEN) { it.copy(hand = listOf(card)) }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, "area", ActionTarget.EnemyTarget(start.enemies.first().instanceId))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA)))
        val hits = frames.filter { it.event is CombatDomainEvent.DamageDealtToEnemy && it.isFeatured }
        assertEquals(2, hits.size)
        val haptics = battleHapticsByFrame(frames)
        assertEquals(BattleHapticMoment.GOLD_HIT, haptics[hits[0].index])
        assertNull(haptics[hits[1].index])
        assertEquals(1, haptics.size)
    }

    @Test fun aKillingBlowOnAnEnemyIsADeathPulse() {
        val start = bare(listOf(EnemyKind.ECO_LOBO))
        val wolf = start.enemies.single()
        val frames = synthetic(start, listOf(
            CombatDomainEvent.DamageDealtToEnemy(HeroId.RHEN, "Corte", wolf.instanceId, "Eco-Lobo", wolf.hp, wolf.hp, 0, wolf.hp, 0, 0)
        ))
        assertEquals(BattleHapticMoment.DEATH, battleHapticsByFrame(frames)[frames.single().index])
        assertTrue(BattleHapticMoment.DEATH.strong)
        assertFalse(BattleHapticMoment.HURT.strong)
    }

    @Test fun theCentelhaMoteRidesOnTheFusionThatEarnedIt() {
        val start = bare(listOf(EnemyKind.KAEL))
        val frames = synthetic(start, listOf(
            CombatDomainEvent.HandMerged(HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardRank.SILVER, listOf("a", "b"), fromDrawOrUninspire = false),
            CombatDomainEvent.SparkGained(HeroId.RHEN, "Fusão", 1, 1),
            // A draw merge has no featured frame and gives no Centelha to show.
            CombatDomainEvent.HandMerged(HeroId.ILSA, CardAbilityId.CORTE_SOLAR, CardRank.SILVER, listOf("c", "d"), fromDrawOrUninspire = true),
            CombatDomainEvent.SparkGained(HeroId.ILSA, "Outra fonte", 1, 1)
        ))
        val merge = frames.first { it.event is CombatDomainEvent.HandMerged }
        assertTrue(merge.isFeatured)
        assertEquals(mapOf(merge.index to HeroId.RHEN), VfxEngine.sparkMoteCarriers(frames))
        // R-5: the mote lands on the meter's anchor, recorded by the hero card under this key.
        assertEquals("ultimate:RHEN", sparkMeterAnchorKey(HeroId.RHEN))
        assertEquals("ultimate:ILSA", sparkMeterAnchorKey(HeroId.ILSA))
    }
}
