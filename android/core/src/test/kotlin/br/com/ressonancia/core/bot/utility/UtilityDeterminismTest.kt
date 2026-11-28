package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.6.0 Etapa 8 (regra de ouro 3): o mesmo estado, versão e intenções dão o mesmo plano, byte a byte, em duas execuções e depois de uma ida e
 * volta do estado em JSON (como o save do app). A chave de desempate ([UtilityBotPlanner.planOrder]) é total e antissimétrica. A pontuação
 * é feita em inteiros: uma varredura do código de `core/bot/utility/` e do catálogo falha se achar `Double`, `Float`, `kotlin.math` ou
 * `Math.`; e nenhum `Random`, relógio ou mapa de hash.
 */
class UtilityDeterminismTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val states: List<CombatState> by lazy { utilityAdventureStates(3) + volteriaUtilityStates(8) }

    @Test
    fun samePlanTwiceAndAfterJsonRoundTrip() {
        var n = 0
        for (state in states) for (bot in HeroId.entries) {
            if (state.hero(bot).isFallen) continue
            val config = RulesetCatalogue.configFor(state)
            val a = UtilityBotPlanner.planDetailed(state, bot, config = config)
            val b = UtilityBotPlanner.planDetailed(state, bot, config = config)
            val reloaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), state))
            val c = UtilityBotPlanner.planDetailed(reloaded, bot, config = RulesetCatalogue.configFor(reloaded))
            assertEquals(a.plan, b.plan)
            assertEquals(a.plan, c.plan)
            assertEquals(a.traces, b.traces)
            assertEquals(a.traces, c.traces)
            assertEquals(json.encodeToString(HeroTurnPlan.serializer(), a.plan), json.encodeToString(HeroTurnPlan.serializer(), c.plan))
            n++
        }
        assertTrue(n > 50)
    }

    @Test
    fun tieBreakOrderIsTotal() {
        var pairs = 0
        for (state in states.take(60)) for (bot in HeroId.entries) {
            if (state.hero(bot).isFallen) continue
            val config = RulesetCatalogue.configFor(state)
            val order = UtilityBotPlanner.planOrder(state, bot, config = config)
            val plans = UtilityBotPlanner.planDetailed(state, bot, config = config).evaluated.map { it.paidActions }.distinct()
            for (x in plans) for (y in plans) {
                val c = order.compare(x, y)
                if (x == y) assertEquals(0, c) else {
                    assertNotEquals("ordem não total: $x × $y", 0, c)
                    assertEquals("ordem não antissimétrica", -Integer.signum(c), Integer.signum(order.compare(y, x)))
                }
                pairs++
            }
        }
        assertTrue(pairs > 1000)
    }

    @Test
    fun scoringUsesIntegersOnlyAndNoHiddenSources() {
        val files = coreMainSources("bot/utility") + coreMainSources("content").filter { it.name == "BotUtilityCatalogue.kt" }
        assertTrue(files.size >= 5)
        val forbidden = listOf("Double", "Float", "kotlin.math", "Math.", "Random", "System.", "currentTimeMillis", "nanoTime", "HashMap", "hashMapOf", "HashSet")
        val hits = files.flatMap { f: File ->
            f.readLines().withIndex().filter { (_, line) -> forbidden.any { it in line } }.map { (i, line) -> "${f.name}:${i + 1}: ${line.trim()}" }
        }
        assertEquals("ponto flutuante, aleatoriedade, relógio ou hash no bot novo", emptyList<String>(), hits)
    }
}
