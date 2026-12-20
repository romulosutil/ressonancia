package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * L1-2 (rodada 2), criterion of the reviewer: the enemy state that [GameEngine.planOutcome] predicts is the one of the real resolution
 * with the partner passing, in 1,000 seeds of 5.0-J.4, with 0 divergences. "Real resolution" is [GameEngine.resolveHeroActions], the
 * hero phase that [GameEngine.resolveTurn] itself runs, read before the enemies act; the full [GameEngine.resolveTurn] is checked too
 * (whoever falls in the forecast is dead at the end of the turn, a full sweep ends the fight, nobody ends with more Vida than forecast).
 */
class PlanOutcomeParityTest {

    private data class Tally(var cases: Int = 0, var enemies: Int = 0, var damaged: Int = 0, var falls: Int = 0, var cancelled: Int = 0, var sweeps: Int = 0)

    private fun check(config: RulesetConfig, seeds: LongRange): Pair<Tally, List<String>> {
        val tally = Tally()
        val divergences = mutableListOf<String>()
        for (seed in seeds) {
            val c = PlanOutcomeFixtures.case(seed, config)
            val hero = c.plan.heroId
            val partnerPass = HeroTurnPlan(hero.partner())
            val planRhen = if (hero == HeroId.RHEN) c.plan else partnerPass
            val planIlsa = if (hero == HeroId.ILSA) c.plan else partnerPass
            val stateBefore = c.state

            val outcome = GameEngine.planOutcome(c.state, c.plan, c.config)
            assertEquals("planOutcome não altera o estado (${c.label})", stateBefore, c.state)
            val heroPhase = GameEngine.resolveHeroActions(c.state, planRhen, planIlsa, mutableListOf(), c.config)
            val turn = GameEngine.resolveTurn(c.state, planRhen, planIlsa, "parity_$seed", setOf(HeroId.RHEN, HeroId.ILSA), c.config)

            tally.cases++
            val livingAtStart = c.state.enemies.filter { it.isAlive }
            if (outcome.enemies.map { it.enemyInstanceId } != livingAtStart.map { it.instanceId }) {
                divergences += "${c.label}: inimigos ${outcome.enemies.map { it.enemyInstanceId }} × ${livingAtStart.map { it.instanceId }}"
            }
            for (o in outcome.enemies) {
                tally.enemies++
                val real = heroPhase.enemies.first { it.instanceId == o.enemyInstanceId }
                val start = c.state.enemies.first { it.instanceId == o.enemyInstanceId }
                if (o.hpAfter != real.hp || o.guardAfter != real.guard || o.fallsBeforeActing != !real.isAlive) {
                    divergences += "${c.label} ${o.enemyInstanceId}: previsto Vida ${o.hpAfter} Guarda ${o.guardAfter} cai=${o.fallsBeforeActing}" +
                        " × real Vida ${real.hp} Guarda ${real.guard} vivo=${real.isAlive}"
                }
                val realCancelled = real.isAlive && (real.isControlledThisTurn || real.currentIntention.isCancelled) &&
                    !(start.isControlledThisTurn || start.currentIntention.isCancelled)
                if (o.intentionCancelledByPlan != realCancelled) {
                    divergences += "${c.label} ${o.enemyInstanceId}: cancelada prevista ${o.intentionCancelledByPlan} × real $realCancelled"
                }
                if (o.hpBefore != start.hp || o.guardBefore != start.guard) divergences += "${c.label} ${o.enemyInstanceId}: estado inicial"
                val end = turn.nextState.enemies.first { it.instanceId == o.enemyInstanceId }
                if (o.fallsBeforeActing && end.isAlive) divergences += "${c.label} ${o.enemyInstanceId}: cai na prévia e está vivo no fim do turno"
                if (end.hp > o.hpAfter) divergences += "${c.label} ${o.enemyInstanceId}: fim do turno com mais Vida (${end.hp}) que a prévia (${o.hpAfter})"
                if (o.hpLost > 0 || o.guardLost > 0) tally.damaged++
                if (o.fallsBeforeActing) tally.falls++
                if (o.intentionCancelledByPlan) tally.cancelled++
            }
            if (outcome.enemies.isNotEmpty() && outcome.enemies.all { it.fallsBeforeActing }) {
                tally.sweeps++
                if (turn.nextState.phase != CombatPhase.VICTORY) divergences += "${c.label}: varre a arena na prévia sem vitória na resolução"
            }
            // The threat left after the plan is the announced threat of the resolution's own hero phase.
            for (h in HeroId.entries) {
                if (outcome.threatAfterPlan.getValue(h) != PlanOutcomeRules.announcedThreatOn(heroPhase, h)) {
                    divergences += "${c.label}: ameaça restante em ${h.name} difere"
                }
            }
        }
        return tally to divergences
    }

    @Test
    fun planOutcomeEqualsResolutionWithPartnerPassingIn1000SeedsOfJ4() {
        val (tally, divergences) = check(RulesetCatalogue.rulesetJ4, 1L..1_000L)
        println("PlanOutcomeParityTest 5.0-J.4: $tally divergências=${divergences.size}")
        assertEquals(divergences.take(10).joinToString("\n"), 0, divergences.size)
        assertEquals(1_000, tally.cases)
        // The cases must exercise the reading, not only empty plans.
        assertTrue("casos com dano: $tally", tally.damaged >= 300)
        assertTrue("casos com queda: $tally", tally.falls >= 30)
    }

    @Test
    fun planOutcomeEqualsResolutionWithPartnerPassingInJ5() {
        val (tally, divergences) = check(RulesetCatalogue.rulesetJ5, 1L..300L)
        println("PlanOutcomeParityTest 5.0-J.5: $tally divergências=${divergences.size}")
        assertEquals(divergences.take(10).joinToString("\n"), 0, divergences.size)
    }
}
