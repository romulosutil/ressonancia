package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.ResponseCurve
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.HeroId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilityPlannerParityAndCurveTest {
    @Test
    fun planMatchesPlanDetailedAcrossCombatStates() {
        val states = utilityAdventureStates(3) + volteriaUtilityStates(6)
        var checked = 0
        for (state in states) {
            val config = RulesetCatalogue.configFor(state)
            for (bot in HeroId.entries) {
                val fastPlan = UtilityBotPlanner.plan(state, bot, config = config)
                val detailed = UtilityBotPlanner.planDetailed(state, bot, config = config)
                assertEquals(
                    "plan diverges from planDetailed (T${state.turnNumber} ${bot.name} ${state.combatId})",
                    detailed.plan,
                    fastPlan
                )
                checked++
            }
        }
        assertTrue("expected >50 states checked, got $checked", checked > 50)
    }

    @Test
    fun planMatchesPlanDetailedWhenBotIsFallen() {
        val state = utilityAdventureStates(1).first()
        val fallenState = state.updateHero(HeroId.ILSA) { it.copy(hp = 0) }
        val config = RulesetCatalogue.configFor(fallenState)
        assertEquals(
            UtilityBotPlanner.planDetailed(fallenState, HeroId.ILSA, config = config).plan,
            UtilityBotPlanner.plan(fallenState, HeroId.ILSA, config = config)
        )
    }

    @Test
    fun responseCurveMatchesReferenceInterpolationAndBoundaries() {
        fun referenceAt(points: List<Pair<Int, Int>>, x: Long): Long {
            val first = points.first()
            if (x <= first.first) return first.second.toLong()
            for ((a, b) in points.zipWithNext()) {
                if (x <= b.first) {
                    val dx = (b.first - a.first).toLong()
                    return a.second + (b.second - a.second).toLong() * (x - a.first) / dx
                }
            }
            return points.last().second.toLong()
        }

        val curves = listOf(
            BotUtilityCatalogue.PROGRESS_CURVE,
            BotUtilityCatalogue.TARGET_PROGRESS_CURVE,
            BotUtilityCatalogue.SAFETY_CURVE,
            ResponseCurve(listOf(-50 to -100, 0 to 0, 3 to 10, 10 to 7, 25 to 100))
        )

        for (curve in curves) {
            val minX = curve.points.first().first.toLong()
            val maxX = curve.points.last().first.toLong()
            val samples = buildSet {
                add(minX - 100)
                add(minX - 1)
                add(minX)
                add(maxX)
                add(maxX + 1)
                add(maxX + 100)
                for ((px, _) in curve.points) {
                    add(px.toLong() - 1)
                    add(px.toLong())
                    add(px.toLong() + 1)
                }
                for (x in (minX - 5)..(maxX + 5)) add(x)
            }
            for (x in samples) {
                assertEquals(
                    "mismatch at x=$x for points=${curve.points}",
                    referenceAt(curve.points, x),
                    curve.at(x)
                )
            }
        }
    }
}
