package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.1, B8.10, B8.12): o seletor puro das políticas, as versões gravadas, o bridge-7 intacto atrás do seletor e o rastro
 * da decisão no relatório (campo ausente quando vazio; uma ida e volta sem o campo continua igual).
 */
class BotPoliciesTest {
    private val s = UtilityScene()

    private fun sample(): CombatState = s.state(
        rhenHand = listOf(s.stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE), s.stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardRank.BRONZE)),
        ilsaHand = listOf(s.stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.SILVER), s.stack(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardRank.BRONZE)),
        foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 40, intention = s.hit(HeroId.ILSA, 8)))
    )

    @Test
    fun versionsAndSelector() {
        assertEquals("bridge-7-elo-janela", BotPolicyId.BRIDGE_7.version)
        assertEquals(BotPlanner.POLICY_VERSION, BotPolicyId.BRIDGE_7.version)
        assertEquals("bridge-8-utilidade", BotPolicyId.UTILITY_8.version)
        assertEquals(UtilityBotPlanner.POLICY_VERSION, BotPolicyId.UTILITY_8.version)
        assertEquals(BotPolicyId.UTILITY_8, BotPolicies.SOLO_DEFAULT)
        assertEquals(BotPolicyId.UTILITY_8, BotPolicyId.fromVersion("bridge-8-utilidade"))
        assertNull(BotPolicyId.fromVersion("legacy-unknown"))
        assertNull(BotPolicyId.fromVersion(null))
        val state = sample()
        for (bot in HeroId.entries) {
            assertEquals("bridge-7 pelo seletor = BotPlanner", BotPlanner.plan(state, bot), BotPolicies.plan(BotPolicyId.BRIDGE_7, state, bot))
            assertEquals(UtilityBotPlanner.plan(state, bot), BotPolicies.plan(BotPolicyId.UTILITY_8, state, bot))
            assertEquals("bridge-8-utilidade", BotPolicies.plan(BotPolicyId.UTILITY_8, state, bot).botPolicyVersion)
            assertTrue(BotPolicies.planWithTrace(BotPolicyId.BRIDGE_7, state, bot).traces.isEmpty())
            // One trace per action made; a PASS has none (B8.12, Implementação 04/11).
            val withTrace = BotPolicies.planWithTrace(BotPolicyId.UTILITY_8, state, bot)
            assertEquals(withTrace.plan.paidActions.count { it.verb != ActionVerb.PASS }, withTrace.traces.size)
            assertTrue(withTrace.traces.none { it.verb == ActionVerb.PASS })
        }
        val fallen = state.updateHero(HeroId.RHEN) { it.copy(hp = 0) }
        val p = BotPolicies.plan(BotPolicyId.UTILITY_8, fallen, HeroId.RHEN)
        assertTrue(p.isConfirmed && p.paidActions.all { it.verb == ActionVerb.PASS } && p.botPolicyVersion == "bridge-8-utilidade")
    }

    @Test
    fun traceGoesToTheReportOnlyWhenPresent() {
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val traces = BotPolicies.planWithTrace(BotPolicyId.UTILITY_8, sample(), HeroId.ILSA).traces
        println("TRACE exemplo: " + traces.joinToString(" / ") { it.linePt() })
        val empty = PlaytestReport(sessionId = "s", adventureId = "a", adventureSeed = 1L, mode = GameMode.SOLO_BOT, humanHero = HeroId.RHEN)
        val emptyJson = TelemetryRecorder.exportReportAsJson(empty)
        assertFalse("campo ausente quando vazio", "botDecisions" in emptyJson)
        assertEquals("ida e volta sem o campo", empty, json.decodeFromString(PlaytestReport.serializer(), emptyJson))
        assertFalse(TelemetryRecorder.BOT_DECISIONS_SECTION_TITLE_PT in TelemetryRecorder.exportReportAsMarkdownSummary(empty))
        val withTrace = empty.copy(botDecisions = traces)
        val text = TelemetryRecorder.exportReportAsJson(withTrace)
        assertTrue("botDecisions" in text)
        assertEquals(withTrace, json.decodeFromString(PlaytestReport.serializer(), text))
        val md = TelemetryRecorder.exportReportAsMarkdownSummary(withTrace)
        assertTrue("## ${TelemetryRecorder.BOT_DECISIONS_SECTION_TITLE_PT}" in md)
        assertEquals(traces.size, md.lines().count { it.startsWith("- T") && "ação" in it })
    }
}
