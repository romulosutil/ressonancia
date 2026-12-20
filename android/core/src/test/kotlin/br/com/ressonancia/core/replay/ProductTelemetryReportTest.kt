package br.com.ressonancia.core.replay

import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** L1-4 (MOB-1 ≡ PR-1): o resumo de ritmo e retenção no relatório exportado, sem mudar os bytes de quem não o usa. */
class ProductTelemetryReportTest {
    private val day0 = 20_000L // 2024-10-05: qualquer epoch day serve; o relógio é falso
    private val dayMs = 86_400_000L
    private val t0 = day0 * dayMs + 10 * 3_600_000L

    private fun report(product: ProductTelemetrySummary? = null) = PlaytestReport(
        sessionId = "sess_x", adventureId = "adv_x", adventureSeed = 7L, mode = GameMode.LOCAL_DUO, humanHero = HeroId.RHEN,
        productTelemetry = product
    )

    private fun sampleLog() = ProductTelemetryLog(
        firstOpenEpochMs = t0,
        firstOpenDay = day0,
        activeDays = listOf(day0, day0 + 1, day0 + 7),
        sessionCount = 3,
        lastSeenEpochMs = t0 + 7 * dayMs,
        sessions = listOf(
            AppSessionRecord(t0, day0, t0 + 600_000L, 600_000L),
            AppSessionRecord(t0 + dayMs, day0 + 1, t0 + dayMs + 300_000L, 300_000L),
            AppSessionRecord(t0 + 7 * dayMs, day0 + 7, null, 900_000L)
        ),
        journeys = listOf(
            ProductJourneyRecord("adv_a", "world1", "5.0-J.4", GameMode.SOLO_BOT, HeroId.RHEN, t0, day0, ProductJourneyStatus.COMPLETED,
                4, 5, "ato 5", "ADVENTURE_SCENE/FINISHED", t0 + 500_000L, t0 + 500_000L, 5, 5, 0),
            ProductJourneyRecord("adv_b", "world1", "5.0-J.4", GameMode.LOCAL_DUO, HeroId.RHEN, t0 + dayMs, day0 + 1,
                ProductJourneyStatus.ABANDONED, 1, 5, "ato 2", "COMBAT", t0 + dayMs + 100_000L, t0 + dayMs + 200_000L, 2, 1, 0,
                devicePassWaitsMs = listOf(4_000L, 6_000L, 2_000L)),
            // Parada há mais de 24 h no relógio de day0 + 7: abandono por inatividade, só no resumo.
            ProductJourneyRecord("adv_c", "world1", "5.0-J.4", GameMode.SOLO_BOT, HeroId.ILSA, t0 + dayMs, day0 + 1,
                ProductJourneyStatus.STARTED, 2, 5, "ato 3", "ADVENTURE_SCENE/PUZZLE", t0 + dayMs + 250_000L),
            ProductJourneyRecord("adv_d", null, "5.0-T.2", GameMode.SOLO_BOT, HeroId.RHEN, t0 + 7 * dayMs, day0 + 7,
                ProductJourneyStatus.STARTED, null, null, "encontro_rota", "COMBAT", t0 + 7 * dayMs + 60_000L)
        ),
        fights = listOf(
            FightPaceRecord("adv_b", "c1", "a1", GameMode.LOCAL_DUO, 1, t0 + dayMs, ProductFightOutcome.ABANDONED, t0 + dayMs + 200_000L,
                turns = listOf(
                    TurnPaceRecord(1, rhenPlanningMs = 20_000L, ilsaPlanningMs = 10_000L, replayWallMs = 9_000L, replaySpeed = 1, replayStepsSeen = 12, replayStepsTotal = 12),
                    TurnPaceRecord(2, rhenPlanningMs = 5_000L, ilsaPlanningMs = 5_000L, replayWallMs = 1_000L, replaySkipped = true, replaySpeed = 2, replayStepsSeen = 2, replayStepsTotal = 10),
                    TurnPaceRecord(3, rhenPlanningMs = 8_000L, ilsaPlanningMs = null, replayWallMs = null)
                ), devicePasses = 3, devicePassWaitMs = 12_000L)
        )
    )

    @Test fun `retention marks are classic day-N returns with a pending window`() {
        val active = setOf(day0, day0 + 1, day0 + 7)
        assertEquals(RetentionMark.RETURNED, TelemetryRecorder.retentionMark(day0, active, day0 + 1, 1))
        assertEquals(RetentionMark.PENDING, TelemetryRecorder.retentionMark(day0, active, day0 + 2, 3))
        assertEquals(RetentionMark.PENDING, TelemetryRecorder.retentionMark(day0, active, day0 + 3, 3)) // o dia 3 ainda não terminou
        assertEquals(RetentionMark.NOT_RETURNED, TelemetryRecorder.retentionMark(day0, active, day0 + 4, 3))
        assertEquals(RetentionMark.RETURNED, TelemetryRecorder.retentionMark(day0, active, day0 + 30, 7))
        assertEquals(RetentionMark.NOT_RETURNED, TelemetryRecorder.retentionMark(day0, setOf(day0, day0 + 6, day0 + 8), day0 + 9, 7))
        assertEquals(RetentionMark.PENDING, TelemetryRecorder.retentionMark(null, emptySet(), day0, 1))
    }

    @Test fun `summary computes D1 D3 D7, the funnel by act, replay skip rate and duo passes with a fake clock`() {
        val now = t0 + 7 * dayMs + 120_000L
        val s = TelemetryRecorder.summarizeProduct(sampleLog(), now, day0 + 7)
        assertEquals(RetentionMark.RETURNED, s.d1)
        assertEquals(RetentionMark.NOT_RETURNED, s.d3)
        assertEquals(RetentionMark.RETURNED, s.d7)
        assertEquals(TelemetryRecorder.isoDateOf(day0), s.firstOpenDate)
        assertEquals(3, s.activeDates.size)
        assertEquals(3, s.sessionCount)
        assertEquals(600_000L, s.medianSessionMs)
        assertEquals(1_800_000L, s.totalForegroundMs)
        assertEquals(4, s.journeysStarted)
        assertEquals(1, s.journeysCompleted)
        assertEquals(1, s.journeysAbandoned)
        assertEquals(1, s.journeysInactive24h)
        assertEquals(1, s.journeysInProgress)
        assertEquals(mapOf("ato 2 · COMBAT" to 1, "ato 3 · ADVENTURE_SCENE/PUZZLE" to 1), s.abandonedAt)
        assertEquals(mapOf("LOCAL_DUO" to 1, "SOLO_BOT" to 3), s.journeysByMode)
        assertEquals(1, s.fightsAbandoned)
        assertEquals(3, s.turnsMeasured)
        assertEquals(10_000L, s.medianPlanningMs) // 30 000, 10 000, 8 000
        assertEquals(2, s.replaysMeasured)
        assertEquals(1, s.replaysSkipped)
        assertEquals(50, s.replaySkipRatePct)
        assertEquals(5_000L, s.medianReplayWallMs)
        assertEquals(3, s.devicePasses)
        assertEquals(4_000L, s.medianDevicePassWaitMs)

        // Um dia antes, a jornada adv_c ainda não passou das 24 h e o D7 está pendente.
        val earlier = TelemetryRecorder.summarizeProduct(sampleLog().copy(activeDays = listOf(day0, day0 + 1)), t0 + dayMs + 300_000L, day0 + 1)
        assertEquals(RetentionMark.PENDING, earlier.d3)
        assertEquals(RetentionMark.PENDING, earlier.d7)
        assertEquals(0, earlier.journeysInactive24h)
    }

    @Test fun `report with product telemetry round-trips through the export JSON`() {
        val summary = TelemetryRecorder.summarizeProduct(sampleLog(), t0 + 7 * dayMs, day0 + 7)
        val original = report(summary)
        val json = TelemetryRecorder.exportReportAsJson(original)
        assertTrue(json.contains("\"productTelemetry\""))
        assertEquals(original, Json.decodeFromString(PlaytestReport.serializer(), json))
        // O registro bruto também volta igual (é o arquivo do aparelho).
        val logJson = Json.encodeToString(ProductTelemetryLog.serializer(), sampleLog())
        assertEquals(sampleLog(), Json.decodeFromString(ProductTelemetryLog.serializer(), logJson))
    }

    @Test fun `report without product telemetry keeps its bytes and an old report is read`() {
        val plain = report()
        val json = TelemetryRecorder.exportReportAsJson(plain)
        assertFalse("o campo novo nunca aparece em quem não o usa", json.contains("productTelemetry"))
        assertEquals(Json.encodeToString(PlaytestReport.serializer(), plain), Json.encodeToString(PlaytestReport.serializer(), plain.copy(productTelemetry = null)))
        val old = """{"appVersion":"0.1.0","rulesetVersion":"5.0-T.2","contentVersion":"5.0-T.2/arc1","sessionId":"s","adventureId":"a",""" +
            """"adventureSeed":1,"mode":"SOLO_BOT","humanHero":"ILSA","naturalAttempts":[],"referenceScenarioAttempts":[]}"""
        val decoded = Json.decodeFromString(PlaytestReport.serializer(), old)
        assertNull(decoded.productTelemetry)
        assertEquals("a", decoded.adventureId)
        assertFalse(TelemetryRecorder.exportReportAsMarkdownSummary(decoded).contains(TelemetryRecorder.PRODUCT_SECTION_TITLE_PT))
    }

    @Test fun `markdown shows the product section only when the export attached it`() {
        val summary = TelemetryRecorder.summarizeProduct(sampleLog(), t0 + 7 * dayMs + 1, day0 + 7)
        val md = TelemetryRecorder.exportReportAsMarkdownSummary(report(summary))
        assertTrue(md.contains("## ${TelemetryRecorder.PRODUCT_SECTION_TITLE_PT}"))
        assertTrue(md.contains("D1 voltou · D3 não voltou · D7 voltou"))
        assertTrue(md.contains("puladas 1 (50%)"))
        assertTrue(md.contains("ato 2 · COMBAT: 1"))
        assertFalse(TelemetryRecorder.exportReportAsMarkdownSummary(report()).contains(TelemetryRecorder.PRODUCT_SECTION_TITLE_PT))
    }

    /** C-1: o registro no teto de todas as listas (e com lutas longas além do teto de turnos exportados). */
    private fun fullLog(): ProductTelemetryLog {
        val c = ProductTelemetryCatalogue
        return ProductTelemetryLog(
            firstOpenEpochMs = t0, firstOpenDay = day0, activeDays = (0L until 365L).map { day0 + it }, sessionCount = 5_000,
            lastSeenEpochMs = t0 + 365 * dayMs,
            sessions = List(c.MAX_SESSIONS) { AppSessionRecord(t0 + it * dayMs, day0 + it, t0 + it * dayMs + 3_600_000L, 3_599_999L, it % 7 == 0) },
            journeys = List(c.MAX_JOURNEYS) { i ->
                ProductJourneyRecord("adv_${"%08d".format(i)}", "world1_volteria_piloto", "5.0-J.4-candidato", GameMode.LOCAL_DUO, HeroId.ILSA,
                    t0 + i * dayMs, day0 + i, ProductJourneyStatus.ABANDONED, 4, 5, "ato 5", "ADVENTURE_SCENE/POST_FIGHT_LOAN_PICK",
                    t0 + i * dayMs + 999_999L, t0 + i * dayMs + 999_999L, 99, 50, 49, List(c.MAX_PASS_WAITS_PER_JOURNEY) { 123_456_789L })
            },
            fights = List(c.MAX_FIGHTS) { i ->
                FightPaceRecord("adv_${"%08d".format(i % c.MAX_JOURNEYS)}", "combat_adv_${"%08d".format(i)}_rota_rastros_kael", "attempt_${i % 9 + 1}",
                    GameMode.LOCAL_DUO, 4, t0 + i * 600_000L, ProductFightOutcome.DEFEAT, t0 + i * 600_000L + 599_999L,
                    turns = List(60) { t ->
                        TurnPaceRecord(t + 1, 123_456_789L, 123_456_789L, 123_456_789L, 123_456_789L, true, 4, 99, 99)
                    }, devicePasses = 120, devicePassWaitMs = 123_456_789_012L)
            }
        )
    }

    @Test fun `exported text stays bounded with the log at its caps while the summary covers the whole file`() {
        val c = ProductTelemetryCatalogue
        val summary = TelemetryRecorder.summarizeProduct(fullLog(), t0 + 365 * dayMs, day0 + 365)
        assertEquals(c.MAX_FIGHTS, summary.fightsStarted)
        assertEquals(c.MAX_FIGHTS * 60, summary.turnsMeasured)
        assertEquals(c.MAX_JOURNEYS * c.MAX_PASS_WAITS_PER_JOURNEY, summary.devicePasses)
        assertEquals(c.EXPORT_MAX_FIGHTS, summary.log.fights.size)
        assertTrue(summary.log.fights.all { it.turns.size == c.EXPORT_MAX_TURNS_PER_FIGHT && it.turns.last().turnNumber == 60 })
        assertEquals("as lutas mais recentes ficam", fullLog().fights.last(), summary.log.fights.last().copy(turns = fullLog().fights.last().turns))
        assertEquals(c.EXPORT_MAX_JOURNEYS, summary.log.journeys.size)
        assertEquals(c.EXPORT_MAX_SESSIONS, summary.log.sessions.size)
        assertEquals(c.MAX_FIGHTS - c.EXPORT_MAX_FIGHTS, summary.rawFightsOmitted)

        val r = report(summary)
        val json = TelemetryRecorder.exportReportAsJson(r)
        val md = TelemetryRecorder.exportReportAsMarkdownSummary(r)
        val bytes = (md + json).toByteArray(Charsets.UTF_8).size
        println("C-1: texto exportado no teto = $bytes bytes (JSON ${json.toByteArray(Charsets.UTF_8).size}, Markdown ${md.length} caracteres)")
        assertTrue("texto exportado no teto: $bytes bytes", bytes < 250_000)
        assertTrue(md.contains("Registro bruto no JSON"))
        // O JSON ainda volta inteiro.
        assertEquals(r, Json.decodeFromString(PlaytestReport.serializer(), json))
    }
}
