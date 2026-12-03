package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.content.ResponseCurve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (regra de ouro 5): manifesto do [BotUtilityCatalogue]. Cada número da política `bridge-8-utilidade` está aqui; mudar um
 * valor exige mudar este teste e registrar a rodada de ajuste no relatório da etapa.
 */
class BotUtilityCatalogueManifestTest {
    @Test
    fun searchAndCoordinationNumbers() {
        assertEquals("bridge-8-utilidade/catalogo-3", BotUtilityCatalogue.VERSION)
        assertEquals(1000L, BotUtilityCatalogue.SCALE)
        assertEquals(6, BotUtilityCatalogue.BEAM_WIDTH)
        assertEquals(400, BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN)
        assertEquals(3_000L, BotUtilityCatalogue.HYSTERESIS_MARGIN)
        assertEquals(20, BotUtilityCatalogue.ULTIMATE_LOW_HP_PCT)
        assertEquals(12, BotUtilityCatalogue.PUBLIC_FUSION_SUBSET_LIMIT)
        assertEquals(2, BotUtilityCatalogue.MAX_PINGS)
        assertEquals(3, BotUtilityCatalogue.TRACE_TOP_CONSIDERATIONS)
        assertEquals(300, BotUtilityCatalogue.TRACE_MAX_ENTRIES)
    }

    @Test
    fun considerationsWeightsAndParameters() {
        assertEquals(listOf("a", "b", "c", "d", "e", "e'", "f", "g", "h"), Consideration.entries.map { it.code })
        assertEquals(
            listOf(1_000L, 600L, -3_000L, -800L, 150L, 300L, -300L, 50L, 1_000L),
            Consideration.entries.map { BotUtilityCatalogue.weight(it) }
        )
        assertEquals(150L, BotUtilityCatalogue.KILL_BONUS_MILLI)
        assertEquals(4L, BotUtilityCatalogue.THREAT_FLOOR)
        assertEquals(10L, BotUtilityCatalogue.THREAT_BOSS_OR_ELITE_BONUS)
        assertEquals(3L, BotUtilityCatalogue.BOSS_CHARGE_MAX)
        assertEquals(250L, BotUtilityCatalogue.LEFTOVER_SHATTER_MILLI)
        assertEquals(100L, BotUtilityCatalogue.LEFTOVER_SCORCH_STACK_TURN_MILLI)
        assertEquals(30L, BotUtilityCatalogue.WASTE_FULL_DAMAGE)
        assertEquals(25, BotUtilityCatalogue.DELAYED_MARK_PARTNER_ATTACK_RISK_HP)
        assertEquals(45, BotUtilityCatalogue.DELAYED_MARK_PARTNER_ULT_RISK_HP)
    }

    @Test
    fun curvesArePinnedIntegerTables() {
        assertEquals(
            listOf(0 to 0, 25 to 150, 50 to 260, 100 to 420, 200 to 620, 400 to 850, 1_000 to 1_000),
            BotUtilityCatalogue.PROGRESS_CURVE.points
        )
        assertEquals(listOf(0 to 0, 1_000 to 1_000), BotUtilityCatalogue.TARGET_PROGRESS_CURVE.points)
        assertEquals(
            listOf(0 to 0, 100 to 350, 250 to 600, 500 to 820, 750 to 950, 1_000 to 1_000),
            BotUtilityCatalogue.SAFETY_CURVE.points
        )
        for (curve in listOf(BotUtilityCatalogue.PROGRESS_CURVE, BotUtilityCatalogue.TARGET_PROGRESS_CURVE, BotUtilityCatalogue.SAFETY_CURVE)) {
            var previous = Long.MIN_VALUE
            for (x in 0L..1_000L) {
                val y = curve.at(x)
                assertTrue("curva não decrescente e em [0, 1000]", y >= previous && y in 0L..1_000L)
                previous = y
            }
            assertEquals(0L, curve.at(0))
            assertEquals(1_000L, curve.at(1_000))
        }
        // Concave safety and progress: each slope is at most the one before (losing Vida with little Vida costs more).
        for (curve in listOf(BotUtilityCatalogue.PROGRESS_CURVE, BotUtilityCatalogue.SAFETY_CURVE)) {
            val slopes = curve.points.zipWithNext().map { (a, b) -> (b.second - a.second).toLong() * 1_000 / (b.first - a.first) }
            assertTrue("curva côncava: $slopes", slopes.zipWithNext().all { (a, b) -> b <= a })
        }
        // Integer interpolation, truncated toward zero, clamped outside the table.
        val c = ResponseCurve(listOf(0 to 0, 3 to 10))
        assertEquals(3L, c.at(1))
        assertEquals(6L, c.at(2))
        assertEquals(0L, c.at(-5))
        assertEquals(10L, c.at(99))
    }
}
