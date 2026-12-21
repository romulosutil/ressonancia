package br.com.ressonancia.prototype.telemetry

import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.ProductJourneyRecord
import br.com.ressonancia.core.replay.ProductJourneyStatus
import br.com.ressonancia.core.replay.ProductTelemetryLog
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaUiState
import br.com.ressonancia.prototype.ui.exportPromptAllowedOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** PR-2: o pedido de exportação (uma vez por gatilho) e as 3 respostas, num arquivo próprio fora do save, incluídas na exportação. */
class TesterFeedbackStoreTest {
    @get:Rule val folders = TemporaryFolder()

    private val firstDay = 20_000L

    private fun product(completed: Boolean = false) = ProductTelemetryLog(
        firstOpenEpochMs = firstDay * 86_400_000L,
        firstOpenDay = firstDay,
        activeDays = listOf(firstDay),
        journeys = listOf(ProductJourneyRecord(
            journeyKey = "j1", rulesetVersion = "5.0-J.4", mode = GameMode.SOLO_BOT, humanHero = HeroId.RHEN,
            startedAtEpochMs = firstDay * 86_400_000L, startedDay = firstDay,
            status = if (completed) ProductJourneyStatus.COMPLETED else ProductJourneyStatus.STARTED,
            stage = "ato 5", lastScreen = "ADVENTURE_SCENE/FINISHED", lastActivityEpochMs = firstDay * 86_400_000L
        ))
    )

    /** A store with a settable clock (wall ms) and a day function that reads it as UTC days. */
    private class Clock(var day: Long) { val ms: () -> Long = { day * 86_400_000L + 3_600_000L } }

    private fun store(dir: File, clock: Clock) = TesterFeedbackStore(dir, clock.ms) { Math.floorDiv(it, 86_400_000L) }

    private fun report() = PlaytestReport(sessionId = "s1", adventureId = "a1", adventureSeed = 1L, mode = GameMode.SOLO_BOT, humanHero = HeroId.RHEN)

    @Test fun `each trigger is due once, D7 from the seventh day and never on the day of another request`() {
        val none = TesterFeedbackLog()
        assertNull(TesterFeedbackStore.dueTrigger(ProductTelemetryLog(), none, firstDay))
        assertNull(TesterFeedbackStore.dueTrigger(product(), none, firstDay + 6))
        assertEquals(ExportPromptTrigger.FIRST_JOURNEY, TesterFeedbackStore.dueTrigger(product(completed = true), none, firstDay))
        assertEquals(ExportPromptTrigger.D7, TesterFeedbackStore.dueTrigger(product(), none, firstDay + TesterFeedbackCatalogue.D7_DAY))
        assertEquals(ExportPromptTrigger.D7, TesterFeedbackStore.dueTrigger(product(), none, firstDay + 12))

        val dir = folders.newFolder()
        val clock = Clock(firstDay + 7)
        val store = store(dir, clock)
        // The first journey ends on D7: its request comes first, and D7 waits for another day.
        assertEquals(ExportPromptTrigger.FIRST_JOURNEY, store.dueTrigger(product(completed = true)))
        assertTrue(store.dismiss(ExportPromptTrigger.FIRST_JOURNEY))
        assertNull(store.dueTrigger(product(completed = true)))
        clock.day += 1
        assertEquals(ExportPromptTrigger.D7, store.dueTrigger(product(completed = true)))
        assertTrue(store.answer(ExportPromptTrigger.D7, AnotherJourneyAnswer.SIM, "  Quem protegia quem  ", ""))
        assertNull(store.dueTrigger(product(completed = true)))
        // A new process reads the same file: nothing is asked again.
        val reopened = store(dir, clock)
        assertEquals(store.log(), reopened.log())
        assertNull(reopened.dueTrigger(product(completed = true)))
        assertEquals(listOf(ExportPromptOutcome.NOT_NOW, ExportPromptOutcome.ANSWERED), reopened.log().prompts.map { it.outcome })
        val answer = reopened.log().answers.single()
        assertEquals("Quem protegia quem", answer.decidedWithPartner)
        assertEquals(TelemetryRecorder.isoDateOf(firstDay + 8), answer.answeredDate)
    }

    @Test fun `answers are capped, blank fields stay out of the file and the file is outside the save`() {
        val dir = folders.newFolder()
        val store = store(dir, Clock(firstDay))
        store.answer(ExportPromptTrigger.FIRST_JOURNEY, null, "x".repeat(TesterFeedbackCatalogue.MAX_ANSWER_CHARS + 50), " ")
        assertEquals(TesterFeedbackCatalogue.MAX_ANSWER_CHARS, store.log().answers.single().decidedWithPartner.length)
        val file = File(dir, TesterFeedbackStore.FILE_NAME)
        assertTrue(file.isFile)
        val raw = Json.parseToJsonElement(file.readText()).jsonObject["answers"]!!.toString()
        assertFalse(raw, raw.contains("wantsAnotherJourney"))
        assertFalse(raw, raw.contains("\"missing\""))
        assertFalse(File(dir, "ressonancia_save_v1.json").exists())
        assertFalse(File(dir, "${TesterFeedbackStore.FILE_NAME}.tmp").exists())
    }

    @Test fun `an older or unknown file is read and a broken one starts empty`() {
        val dir = folders.newFolder()
        val file = File(dir, TesterFeedbackStore.FILE_NAME)
        // Older shape: no answers list; plus a key from a future version.
        file.writeText("""{"schemaVersion":1,"prompts":[{"trigger":"FIRST_JOURNEY","shownAtEpochMs":5,"shownDay":$firstDay,"outcome":"NOT_NOW"}],"futuro":true}""")
        val read = TesterFeedbackStore.load(dir)
        assertEquals(1, read.prompts.size)
        assertTrue(read.answers.isEmpty())
        assertNull(TesterFeedbackStore.dueTrigger(product(completed = true), read, firstDay))
        // An answer written without the optional fields (as a future version may) is read with defaults.
        file.writeText("""{"answers":[{"trigger":"D7","answeredAtEpochMs":9,"answeredDate":"2024-10-04"}]}""")
        val minimal = TesterFeedbackStore.load(dir).answers.single()
        assertNull(minimal.wantsAnotherJourney)
        assertEquals("", minimal.missing)
        file.writeText("{ quebrado")
        assertEquals(TesterFeedbackLog(), TesterFeedbackStore.load(dir))
        // A folder where the file should be: the write fails without an exception and the memory keeps the answer.
        val blocked = folders.newFolder()
        File(File(blocked, TesterFeedbackStore.FILE_NAME).apply { mkdirs() }, "ocupado.txt").writeText("x")
        val store = store(blocked, Clock(firstDay))
        assertFalse(store.answer(ExportPromptTrigger.FIRST_JOURNEY, AnotherJourneyAnswer.NAO, "a", "b"))
        assertEquals(1, store.log().answers.size)
    }

    @Test fun `the answers go into the exported JSON and Markdown and come back through the serialization`() {
        val report = report()
        val before = ReportExporter.reportJson(report, null, null, null)
        assertEquals(TelemetryRecorder.exportReportAsJson(report), before)
        assertEquals(before, ReportExporter.reportJson(report, null, null, TesterFeedbackLog()))
        assertFalse(ReportExporter.reportMarkdown(report, null, null, null).contains("Respostas do testador"))

        val dir = folders.newFolder()
        val store = store(dir, Clock(firstDay))
        store.answer(ExportPromptTrigger.FIRST_JOURNEY, AnotherJourneyAnswer.TALVEZ, "Guardar o Supremo para o Kael", "Mais motivo para combinar")
        val feedback = store.log()
        val json = ReportExporter.reportJson(report, null, null, feedback)
        val section = Json.parseToJsonElement(json).jsonObject[TesterFeedbackStore.JSON_KEY] as JsonObject
        val back = Json { ignoreUnknownKeys = true }.decodeFromJsonElement(TesterFeedbackLog.serializer(), section["registro"]!!)
        assertEquals(feedback, back)
        assertTrue(section["perguntas"].toString().contains(TesterFeedbackCatalogue.QUESTION_DECIDED_WITH_PARTNER_PT))
        // The rest of the report is untouched.
        val rest = JsonObject(Json.parseToJsonElement(json).jsonObject - TesterFeedbackStore.JSON_KEY)
        assertEquals(Json.parseToJsonElement(before), rest)

        val md = ReportExporter.reportMarkdown(report, null, null, feedback)
        assertTrue(md.contains("## Respostas do testador"))
        assertTrue(md.contains("**${TesterFeedbackCatalogue.QUESTION_ANOTHER_JOURNEY_PT}** Talvez"))
        assertTrue(md.contains("Guardar o Supremo para o Kael"))
        assertTrue(md.contains("**${TesterFeedbackCatalogue.QUESTION_MISSING_PT}** Mais motivo para combinar"))
        assertTrue(ReportExporter.shareText(report, null, null, feedback).contains("Mais motivo para combinar"))
    }

    /** R-6: the process store follows the folder it is given (a test folder never reads or answers for the device one). */
    @Test fun `obtain keeps one store per folder and switches when the folder changes`() {
        val a = folders.newFolder()
        val b = folders.newFolder()
        File(b, TesterFeedbackStore.FILE_NAME).writeText(
            """{"prompts":[{"trigger":"D7","shownAtEpochMs":5,"shownDay":$firstDay,"outcome":"NOT_NOW"}]}""")
        val first = TesterFeedbackStore.obtain(a)
        assertSame(first, TesterFeedbackStore.obtain(a))
        val other = TesterFeedbackStore.obtain(b)
        assertNotSame(first, other)
        assertEquals(listOf(ExportPromptTrigger.D7), other.log().prompts.map { it.trigger })
        // Back to the empty folder: its own (empty) log, so no other test sees answers in the exported report.
        assertTrue(TesterFeedbackStore.obtain(a).log().isEmpty)
        assertNull(TesterFeedbackStore.currentLog())
    }

    @Test fun `the request never opens in a fight and D7 only at home`() {
        val home = RessonanciaUiState(currentScreen = AppScreen.HOME)
        assertTrue(exportPromptAllowedOn(home, ExportPromptTrigger.FIRST_JOURNEY))
        assertTrue(exportPromptAllowedOn(home, ExportPromptTrigger.D7))
        for (screen in AppScreen.entries - AppScreen.HOME) {
            val state = RessonanciaUiState(currentScreen = screen)
            assertFalse(screen.name, exportPromptAllowedOn(state, ExportPromptTrigger.D7))
            assertFalse(screen.name, exportPromptAllowedOn(state, ExportPromptTrigger.FIRST_JOURNEY))
        }
    }
}
