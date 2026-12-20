package br.com.ressonancia.prototype.telemetry

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.replay.AppSessionRecord
import br.com.ressonancia.core.replay.FightPaceRecord
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.ProductFightOutcome
import br.com.ressonancia.core.replay.ProductJourneyRecord
import br.com.ressonancia.core.replay.ProductJourneyStatus
import br.com.ressonancia.core.replay.ProductTelemetryCatalogue
import br.com.ressonancia.core.replay.ProductTelemetryLog
import br.com.ressonancia.core.replay.RetentionMark
import br.com.ressonancia.core.replay.TurnPaceRecord
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.Executor

/** L1-4 (MOB-1 ≡ PR-1): registro local de ritmo e retenção, com relógios falsos e gravação síncrona. */
class ProductTelemetryStoreTest {
    @get:Rule val folders = TemporaryFolder()

    private val dayMs = 86_400_000L
    private val day0 = 20_000L
    private val t0 = day0 * dayMs + 9 * 3_600_000L
    private var wall = t0
    private var mono = 1_000_000L
    private val direct = Executor { it.run() }

    private fun store(dir: File) = ProductTelemetryStore(SaveRepository(dir), { wall }, { mono }, { Math.floorDiv(it, dayMs) }, direct)

    /** C-1: um registro com todas as listas no teto e lutas longas (60 turnos), como o pior arquivo que o aparelho pode ter. */
    private fun fullLog(): ProductTelemetryLog {
        val c = ProductTelemetryCatalogue
        return ProductTelemetryLog(
            firstOpenEpochMs = t0, firstOpenDay = day0, activeDays = (0L until 365L).map { day0 + it }, sessionCount = 5_000,
            lastSeenEpochMs = t0 + 365 * dayMs,
            sessions = List(c.MAX_SESSIONS) { AppSessionRecord(t0 + it * dayMs, day0 + it, t0 + it * dayMs + 3_600_000L, 3_599_999L) },
            journeys = List(c.MAX_JOURNEYS) { i ->
                ProductJourneyRecord("adv_${"%08d".format(i)}", "world1_volteria_piloto", "5.0-J.4-candidato", GameMode.LOCAL_DUO, HeroId.ILSA,
                    t0 + i * dayMs, day0 + i, ProductJourneyStatus.ABANDONED, 4, 5, "ato 5", "ADVENTURE_SCENE/POST_FIGHT_LOAN_PICK",
                    t0 + i * dayMs + 999_999L, t0 + i * dayMs + 999_999L, 99, 50, 49, List(c.MAX_PASS_WAITS_PER_JOURNEY) { 123_456_789L })
            },
            fights = List(c.MAX_FIGHTS) { i ->
                FightPaceRecord("adv_${"%08d".format(i % c.MAX_JOURNEYS)}", "combat_adv_${"%08d".format(i)}_rota_rastros_kael", "attempt_${i % 9 + 1}",
                    GameMode.LOCAL_DUO, 4, t0 + i * 600_000L, ProductFightOutcome.DEFEAT, t0 + i * 600_000L + 599_999L,
                    turns = List(60) { t -> TurnPaceRecord(t + 1, 123_456_789L, 123_456_789L, 123_456_789L, 123_456_789L, true, 4, 99, 99) },
                    devicePasses = 120, devicePassWaitMs = 123_456_789_012L)
            }
        )
    }

    private fun plainReport() = PlaytestReport(sessionId = "sess_x", adventureId = "adv_x", adventureSeed = 7L, mode = GameMode.LOCAL_DUO, humanHero = HeroId.RHEN)

    @Test fun `C-1 shared text stays under the Intent budget with the log file at its caps`() {
        val dir = folders.newFolder("full")
        assertTrue(SaveRepository(dir).saveProductLogAtomic(fullLog()).isSuccess)
        wall = t0 + 365 * dayMs
        val summary = store(dir).summaryNow()
        assertEquals(ProductTelemetryCatalogue.MAX_FIGHTS, summary.fightsStarted)
        val text = ReportExporter.shareText(plainReport(), null, summary)
        val bytes = text.toByteArray(Charsets.UTF_8).size
        println("C-1: texto compartilhado com o registro no teto = $bytes bytes")
        assertTrue("o JSON vai junto quando cabe ($bytes bytes)", text.contains("```json") && text.contains("\"productTelemetry\""))
        assertTrue("texto compartilhado no teto: $bytes bytes", bytes < 250_000)
        assertTrue(bytes <= ReportExporter.SHARE_TEXT_MAX_BYTES)

        // Se algo (não a telemetria) fizer o texto passar do teto, vai só o Markdown, com o aviso, e nunca acima do teto.
        val oversized = summary.copy(log = fullLog())
        val fallback = ReportExporter.shareText(plainReport(), null, oversized)
        assertTrue(fallback.toByteArray(Charsets.UTF_8).size <= ReportExporter.SHARE_TEXT_MAX_BYTES)
        assertFalse(fallback.contains("```json"))
        assertTrue(fallback.contains("exports/relatorio_sess_x.json"))
        assertTrue(fallback.contains("Ritmo e retenção"))
    }

    @Test fun `C-3 unreadable log file and failed writes never throw and never touch the save`() {
        val dir = folders.newFolder("broken")
        val save = File(dir, "ressonancia_save_v1.json").apply { writeText("{\"marca\":\"save intacto\"}") }
        File(dir, SaveRepository.PRODUCT_LOG_FILE_NAME).writeText("{ isto não é json")
        val s = store(dir)
        assertEquals(0, s.snapshot().sessionCount)
        s.onAppForeground()
        assertEquals(1, s.snapshot().sessionCount)
        assertEquals("{\"marca\":\"save intacto\"}", save.readText())

        // Escrita impossível: o caminho do registro é uma pasta. Nada lança; a medição segue em memória; o save fica intacto.
        val blocked = folders.newFolder("blocked")
        val blockedSave = File(blocked, "ressonancia_save_v1.json").apply { writeText("SAVE") }
        // Uma pasta não vazia (uma vazia seria substituída pelo REPLACE_EXISTING).
        File(blocked, SaveRepository.PRODUCT_LOG_FILE_NAME).apply { mkdirs(); File(this, "ocupado").writeText("x") }
        assertTrue(SaveRepository(blocked).saveProductLogAtomic(ProductTelemetryLog()).isFailure)
        val b = store(blocked)
        b.onAppForeground(); mono += 1_000L; b.onAppBackground()
        assertEquals(1, b.snapshot().sessionCount)
        assertNotNull(b.summaryNow())
        assertEquals("SAVE", blockedSave.readText())
        assertFalse(File(blocked, "${SaveRepository.PRODUCT_LOG_FILE_NAME}.tmp").exists())
    }

    @Test fun `sessions resume within the gap, count active days and give D1 D3 D7 with a fake clock`() {
        val dir = folders.newFolder("sessions")
        val s1 = store(dir)
        s1.onAppForeground()
        mono += 60_000L; wall += 60_000L
        s1.onAppBackground()
        // Volta em 10 min: a mesma sessão continua.
        wall += 10 * 60_000L
        s1.onAppForeground()
        mono += 30_000L; wall += 30_000L
        s1.onAppBackground()
        assertEquals(1, s1.snapshot().sessionCount)
        assertEquals(90_000L, s1.snapshot().sessions.single().foregroundMs)

        wall = t0 + dayMs
        s1.onAppForeground(); mono += 5_000L; s1.onAppBackground()
        wall = t0 + 7 * dayMs
        s1.onAppForeground(); mono += 20_000L
        // O processo morre em primeiro plano; a próxima abertura fecha a sessão com o último instante gravado.
        val s2 = store(dir)
        val reloaded = s2.snapshot()
        assertEquals(3, reloaded.sessionCount)
        assertTrue(reloaded.sessions.last().recovered)
        assertEquals(t0 + 7 * dayMs, reloaded.sessions.last().endEpochMs)
        assertEquals(listOf(day0, day0 + 1, day0 + 7), reloaded.activeDays)
        assertEquals(day0, reloaded.firstOpenDay)

        wall = t0 + 8 * dayMs
        s2.onAppForeground()
        assertEquals(4, s2.snapshot().sessionCount) // uma sessão recuperada nunca é retomada
        val summary = s2.summaryNow()
        assertEquals(RetentionMark.RETURNED, summary.d1)
        assertEquals(RetentionMark.NOT_RETURNED, summary.d3)
        assertEquals(RetentionMark.RETURNED, summary.d7)
        assertTrue(File(dir, SaveRepository.PRODUCT_LOG_FILE_NAME).isFile)
        assertFalse("sem aventura, nenhum save é criado", File(dir, "ressonancia_save_v1.json").exists())
    }

    /** Joga a primeira luta da aventura clássica no solo: 15 s de plano por turno; pula a 1ª reprodução no quadro 1, assiste às outras. */
    private fun playFirstSoloFight(vm: RessonanciaViewModel) {
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        var turn = 0
        while (vm.uiState.value.activeCombat!!.phase != CombatPhase.VICTORY && turn < 40) {
            val state = vm.uiState.value.activeCombat!!
            assertTrue(vm.updateActiveHeroPlan { BotPlanner.plan(state, HeroId.RHEN).copy(isConfirmed = false) })
            mono += 15_000L
            vm.confirmActiveHeroPlan()
            val steps = vm.uiState.value.activeTurnResolutionModal!!.causeAndEffectSteps.size
            if (turn == 0) {
                vm.updateTurnPlaybackStepIndex(1)
                mono += 2_000L
                vm.skipTurnPlaybackToEnd()
            } else {
                mono += 3_000L
                vm.updateTurnPlaybackStepIndex(steps)
            }
            vm.dismissTurnResolutionModal()
            while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
                val combat = vm.uiState.value.activeCombat!!
                vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
            }
            turn++
        }
        assertEquals(CombatPhase.VICTORY, vm.uiState.value.activeCombat!!.phase)
    }

    @Test fun `a solo fight records planning, replay watched and skipped, the outcome and the abandoned journey`() {
        val dir = folders.newFolder("solo")
        val telemetry = store(dir)
        val vm = RessonanciaViewModel(SaveRepository(dir), productTelemetry = telemetry) { mono }
        vm.onAppForegrounded()
        playFirstSoloFight(vm)

        val fight = telemetry.snapshot().fights.single()
        assertEquals(ProductFightOutcome.VICTORY, fight.outcome)
        val turns = fight.turns
        assertEquals(vm.uiState.value.activeCombat!!.turnNumber, turns.size)
        assertEquals(15_000L, turns.first().rhenPlanningMs)
        // O tempo de tela do plano não inclui a reprodução anterior (o planningDurationMs do relatório inclui, no solo).
        assertTrue(turns.all { it.planningWallMs == 15_000L })
        if (turns.size > 1) assertEquals(17_000L, turns[1].rhenPlanningMs) // 2 s da 1ª reprodução + 15 s
        assertNull("o bot não planeja no relógio humano", turns.first().ilsaPlanningMs)
        assertTrue(turns.first().replaySkipped)
        assertEquals(1, turns.first().replayStepsSeen)
        assertEquals(2_000L, turns.first().replayWallMs)
        for (t in turns.drop(1)) {
            assertFalse(t.replaySkipped)
            assertEquals(3_000L, t.replayWallMs)
            assertEquals(t.replayStepsTotal, t.replayStepsSeen)
        }
        val journey = telemetry.snapshot().journeys.single()
        assertEquals(ProductJourneyStatus.STARTED, journey.status)
        assertEquals(1, journey.fightsStarted)
        assertEquals(1, journey.fightsWon)

        vm.confirmVictoryAndContinueAdventure()
        vm.restartEntireAdventure()
        val journeys = telemetry.snapshot().journeys
        assertEquals(2, journeys.size)
        assertEquals(ProductJourneyStatus.ABANDONED, journeys.first().status)
        assertEquals(ProductJourneyStatus.STARTED, journeys.last().status)

        // O save da jornada não leva nada da telemetria; o relatório exportado leva o resumo.
        val save = File(dir, "ressonancia_save_v1.json").readText()
        assertFalse(save.contains("productTelemetry"))
        assertFalse(save.contains("replayWallMs"))
        val exported = ReportExporter.reportJson(vm.uiState.value.playtestReport!!, null, telemetry.summaryNow())
        assertTrue(exported.contains("\"productTelemetry\""))
        assertTrue(exported.contains("\"replayWallMs\": 2000"))
        assertFalse(ReportExporter.reportJson(vm.uiState.value.playtestReport!!, null, null).contains("productTelemetry"))

        // O registro em disco é o mesmo que a memória (gravado nos marcos).
        assertEquals(telemetry.snapshot().journeys, SaveRepository(dir).loadProductLogOrNull()!!.journeys)
    }

    @Test fun `telemetry never changes the game - same fight with and without the store`() {
        val withDir = folders.newFolder("with")
        val withStore = RessonanciaViewModel(SaveRepository(withDir), productTelemetry = store(withDir)) { mono }
        withStore.onAppForegrounded()
        val startMono = mono
        playFirstSoloFight(withStore)
        mono = startMono
        val withoutDir = folders.newFolder("without")
        val without = RessonanciaViewModel(SaveRepository(withoutDir)) { mono }
        playFirstSoloFight(without)
        // O save (estado, relatório, resultado do turno) sai byte a byte igual, a menos dos ids aleatórios e do instante da gravação.
        fun normalizedSave(dir: File, vm: RessonanciaViewModel): String {
            val adv = vm.uiState.value.adventure!!
            return File(dir, "ressonancia_save_v1.json").readText().replace(adv.adventureId, "ADV").replace(adv.sessionId, "SESS")
                .replace(Regex("\"savedAtEpochMs\": \\d+"), "")
        }
        assertEquals(normalizedSave(withoutDir, without), normalizedSave(withDir, withStore))
        assertTrue(File(withDir, SaveRepository.PRODUCT_LOG_FILE_NAME).isFile)
        assertFalse(File(withoutDir, SaveRepository.PRODUCT_LOG_FILE_NAME).exists())
    }

    @Test fun `duo device passes are timed in the scene vote and in the fight`() {
        val dir = folders.newFolder("duo")
        val telemetry = store(dir)
        val vm = RessonanciaViewModel(SaveRepository(dir), productTelemetry = telemetry) { mono }
        vm.onAppForegrounded()
        vm.startNewAdventure(GameMode.LOCAL_DUO, HeroId.RHEN, 777L)
        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("rastros")
        assertTrue(vm.uiState.value.adventure!!.duoVoteState.awaitingPassDeviceForVote)
        mono += 5_000L
        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("rastros")
        assertTrue(vm.uiState.value.activeCombat!!.awaitingPassDeviceScreen)
        mono += 7_000L
        vm.unlockDuoCombatPassScreen()

        val journey = telemetry.snapshot().journeys.single()
        assertEquals(GameMode.LOCAL_DUO, journey.mode)
        assertEquals(listOf(5_000L, 7_000L), journey.devicePassWaitsMs.takeLast(2))
        val fight = telemetry.snapshot().fights.single()
        assertEquals(1, fight.devicePasses)
        assertEquals(7_000L, fight.devicePassWaitMs)
        assertNotNull(telemetry.summaryNow().medianDevicePassWaitMs)

        // Sair do app no meio do passe não conta o tempo fora.
        vm.confirmActiveHeroPlan()
        assertTrue(vm.uiState.value.activeCombat!!.awaitingPassDeviceScreen)
        vm.onAppBackgrounded()
        mono += 600_000L
        vm.onAppForegrounded()
        mono += 1_000L
        vm.unlockDuoCombatPassScreen()
        assertEquals(1_000L, telemetry.snapshot().journeys.single().devicePassWaitsMs.last())
    }
}
