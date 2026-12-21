package br.com.ressonancia.prototype.telemetry

import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.AdventureNodeId
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.replay.AppSessionRecord
import br.com.ressonancia.core.replay.FightPaceRecord
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.ProductFightOutcome
import br.com.ressonancia.core.replay.ProductJourneyRecord
import br.com.ressonancia.core.replay.ProductJourneyStatus
import br.com.ressonancia.core.replay.ProductTelemetryCatalogue
import br.com.ressonancia.core.replay.ProductTelemetryLog
import br.com.ressonancia.core.replay.ProductTelemetrySummary
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.core.replay.TurnPaceRecord
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaUiState
import java.io.File
import java.util.TimeZone
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/** Dia local (epoch day) de [epochMs] no fuso do aparelho. */
fun localEpochDayOf(epochMs: Long): Long =
    Math.floorDiv(epochMs + TimeZone.getDefault().getOffset(epochMs), 86_400_000L)

/**
 * L1-4 (MOB-1 ≡ PR-1): o registro local de ritmo e retenção. Observa o estado já confirmado da tela ([observe]) e o ciclo de vida do app
 * ([onAppForeground]/[onAppBackground]); nunca devolve nada ao jogo, então nenhuma regra, RNG, bot ou prévia lê o que ele mede.
 *
 * Tudo muda em memória (comparações baratas, sem disco) e o arquivo é gravado só em marcos (sessão, jornada, ato, luta), numa única
 * thread de fundo que grava apenas o retrato mais recente ([writer]). Nenhuma falha daqui chega ao jogador: a medição se perde, o jogo não.
 */
class ProductTelemetryStore(
    private val repository: SaveRepository,
    private val wallClockMs: () -> Long = System::currentTimeMillis,
    private val monotonicClockMs: () -> Long = { System.nanoTime() / 1_000_000L },
    private val epochDayOf: (Long) -> Long = ::localEpochDayOf,
    private val writer: Executor = defaultWriter()
) {
    private val lock = Any()
    private var log: ProductTelemetryLog = runCatching { repository.loadProductLogOrNull() }.getOrNull()
        ?.let(::closeSessionLeftOpen) ?: ProductTelemetryLog()
    private val pendingWrite = AtomicReference<ProductTelemetryLog?>(null)

    // Em memória apenas (nunca no arquivo): o primeiro plano atual, a reprodução e a tela de passe em curso.
    private var foregroundStartMono: Long? = null
    private var foregroundBaseMs: Long = 0L
    private var lastJourneyKey: String? = null
    private var lastFightKey: String? = null
    private var replay: ReplayTracking? = null
    private var passStartMono: Long? = null
    private var passFightKey: String? = null
    private var planningFightKey: String? = null
    private var planningOpenSinceMono: Long? = null
    private var planningAccumMs: Long? = null

    private data class ReplayTracking(
        val resultId: String,
        val fightKey: String,
        val turnNumber: Int,
        val startMono: Long,
        val stepsTotal: Int,
        val speed: Int,
        val skippedAtStep: Int? = null
    )

    /** O app veio para o primeiro plano: abre uma sessão (ou retoma a última, se voltou antes de [ProductTelemetryCatalogue.SESSION_RESUME_GAP_MS]). */
    fun onAppForeground() = guarded {
        if (foregroundStartMono != null) return@guarded
        val now = wallClockMs()
        val day = epochDayOf(now)
        val last = log.sessions.lastOrNull()
        val lastEnd = last?.endEpochMs
        log = if (last != null && lastEnd != null && !last.recovered && now - lastEnd in 0 until ProductTelemetryCatalogue.SESSION_RESUME_GAP_MS) {
            foregroundBaseMs = last.foregroundMs
            log.copy(sessions = log.sessions.dropLast(1) + last.copy(endEpochMs = null))
        } else {
            foregroundBaseMs = 0L
            log.copy(
                firstOpenEpochMs = log.firstOpenEpochMs ?: now,
                firstOpenDay = log.firstOpenDay ?: day,
                sessionCount = log.sessionCount + 1,
                sessions = (log.sessions + AppSessionRecord(startEpochMs = now, startDay = day)).takeLast(ProductTelemetryCatalogue.MAX_SESSIONS)
            )
        }
        foregroundStartMono = monotonicClockMs()
        markActiveDay(day)
        flush()
    }

    /** O app saiu do primeiro plano: fecha a sessão e grava. Reprodução e passe em curso deixam de ser medidos (o tempo fora não conta). */
    fun onAppBackground() = guarded {
        val start = foregroundStartMono ?: return@guarded
        val now = wallClockMs()
        val foreground = foregroundBaseMs + maxOf(0L, monotonicClockMs() - start)
        log.sessions.lastOrNull()?.let { last ->
            log = log.copy(sessions = log.sessions.dropLast(1) + last.copy(endEpochMs = now, foregroundMs = foreground))
        }
        foregroundStartMono = null
        foregroundBaseMs = foreground
        replay = null
        passStartMono = null
        passFightKey = null
        closePlanningSegment(monotonicClockMs())
        flush()
    }

    /** "Pular" na reprodução: marca a reprodução em curso; o fim é registrado pelo [observe] seguinte. */
    fun onReplaySkipped(stepIndex: Int) = guarded {
        replay = replay?.let { if (it.skippedAtStep == null) it.copy(skippedAtStep = stepIndex) else it }
    }

    /** Lê o estado confirmado ([RessonanciaUiState]) e atualiza jornada, luta, turno, reprodução e passe. Grava só em marcos. */
    fun observe(state: RessonanciaUiState) = guarded {
        val now = wallClockMs()
        val mono = monotonicClockMs()
        var milestone = false
        val adv = state.adventure
        val reference = adv != null && (adv.adventureId.startsWith(REFERENCE_ADVENTURE_PREFIX) || adv.activeCombat?.isReferenceScenario == true)
        val journeyKey = adv?.adventureId?.takeUnless { reference }
        val combat = adv?.activeCombat?.takeUnless { reference }
        val fightKey = if (journeyKey != null && combat != null) "$journeyKey|${combat.combatId}|${combat.attemptId}" else null

        // Reprodução: termina quando chega ao último quadro, é pulada ou some (fechada, outra luta).
        replay?.let { r ->
            val modal = state.activeTurnResolutionModal
            if (modal == null || modal.resultId != r.resultId || state.activeTurnPlaybackStepIndex >= r.stepsTotal || fightKey != r.fightKey) {
                val seen = r.skippedAtStep ?: minOf(state.activeTurnPlaybackStepIndex, r.stepsTotal)
                updateTurn(r.fightKey, r.turnNumber) {
                    it.copy(replayWallMs = maxOf(0L, mono - r.startMono), replaySkipped = r.skippedAtStep != null,
                        replaySpeed = r.speed, replayStepsSeen = seen, replayStepsTotal = r.stepsTotal)
                }
                replay = null
            }
        }

        // Outra aventura tomou o lugar da anterior (há um save só): a anterior foi abandonada onde estava.
        val previousJourney = lastJourneyKey
        if (adv != null && previousJourney != null && previousJourney != journeyKey) {
            abandonFight(lastFightKey, now)
            updateJourney(previousJourney) {
                if (it.status == ProductJourneyStatus.STARTED) it.copy(status = ProductJourneyStatus.ABANDONED, endedAtEpochMs = now) else it
            }
            milestone = true
        }

        if (adv != null && journeyKey != null) {
            val stage = stageOf(adv)
            val screen = screenOf(state)
            val known = log.journeys.any { it.journeyKey == journeyKey }
            if (!known) {
                log = log.copy(journeys = (log.journeys + ProductJourneyRecord(
                    journeyKey = journeyKey,
                    definitionId = adv.journey?.definitionId,
                    rulesetVersion = adv.rulesetVersion,
                    mode = adv.mode,
                    humanHero = adv.humanHero,
                    startedAtEpochMs = now,
                    startedDay = epochDayOf(now),
                    actIndex = adv.journey?.actIndex,
                    actsTotal = adv.journey?.let { JourneyCatalogue.definitionOrNull(it.definitionId)?.acts?.size },
                    stage = stage,
                    lastScreen = screen,
                    lastActivityEpochMs = now
                )).takeLast(ProductTelemetryCatalogue.MAX_JOURNEYS))
                milestone = true
            }
            val finished = adv.journey?.phase == JourneyPhase.FINISHED || (adv.journey == null && adv.currentNode == AdventureNodeId.ENCERRAMENTO)
            updateJourney(journeyKey) { j ->
                if (j.stage != stage) milestone = true
                val done = finished && j.status == ProductJourneyStatus.STARTED
                if (done) milestone = true
                j.copy(
                    stage = stage,
                    actIndex = adv.journey?.actIndex ?: j.actIndex,
                    lastScreen = screen,
                    lastActivityEpochMs = now,
                    status = if (done) ProductJourneyStatus.COMPLETED else j.status,
                    endedAtEpochMs = if (done) now else j.endedAtEpochMs
                )
            }

            // Luta: uma tentativa nova começa; a anterior que sumiu sem resultado foi abandonada.
            if (lastFightKey != null && lastFightKey != fightKey && previousJourney == journeyKey) {
                if (abandonFight(lastFightKey, now)) milestone = true
            }
            if (combat != null && fightKey != null) {
                if (log.fights.none { it.fightKeyOf() == fightKey }) {
                    log = log.copy(fights = (log.fights + FightPaceRecord(
                        journeyKey = journeyKey,
                        combatId = combat.combatId,
                        attemptId = combat.attemptId,
                        mode = adv.mode,
                        actIndex = adv.journey?.actIndex,
                        startedAtEpochMs = now
                    )).takeLast(ProductTelemetryCatalogue.MAX_FIGHTS))
                    updateJourney(journeyKey) { it.copy(fightsStarted = it.fightsStarted + 1) }
                    milestone = true
                }
                val outcome = when (combat.phase) {
                    CombatPhase.VICTORY -> ProductFightOutcome.VICTORY
                    CombatPhase.DEFEAT -> ProductFightOutcome.DEFEAT
                    else -> null
                }
                if (outcome != null && log.fights.any { it.fightKeyOf() == fightKey && it.outcome == ProductFightOutcome.STARTED }) {
                    updateFight(fightKey) { it.copy(outcome = outcome, endedAtEpochMs = now) }
                    updateJourney(journeyKey) {
                        if (outcome == ProductFightOutcome.VICTORY) it.copy(fightsWon = it.fightsWon + 1) else it.copy(fightsLost = it.fightsLost + 1)
                    }
                    milestone = true
                }

                // Tempo com a tela de planejamento aberta (sem reprodução, passe, descarte, outra tela): soma de trechos até o turno sair.
                val modal = state.activeTurnResolutionModal
                if (planningFightKey != fightKey) {
                    planningFightKey = fightKey
                    planningOpenSinceMono = null
                    planningAccumMs = null
                }
                val planningOpen = state.currentScreen == AppScreen.COMBAT && combat.phase == CombatPhase.PLANNING && modal == null &&
                    !(adv.mode == GameMode.LOCAL_DUO && combat.awaitingPassDeviceScreen)
                if (planningOpen && planningOpenSinceMono == null) planningOpenSinceMono = mono
                if (!planningOpen) closePlanningSegment(mono)

                // Turno confirmado: o planejamento de cada herói humano também vem do relatório (planningDurationMs); a reprodução começa.
                if (modal != null && replay?.resultId != modal.resultId) {
                    val turnKnown = log.fights.firstOrNull { it.fightKeyOf() == fightKey }?.turns?.any { it.turnNumber == modal.turnNumber } == true
                    if (!turnKnown) {
                        val planning = planningOf(state.playtestReport, combat.combatId, combat.attemptId, modal.turnNumber, adv)
                        val planningWall = planningAccumMs
                        planningAccumMs = null
                        updateFight(fightKey) {
                            it.copy(turns = it.turns + TurnPaceRecord(modal.turnNumber, planningWall, planning[HeroId.RHEN], planning[HeroId.ILSA]))
                        }
                        val total = modal.causeAndEffectSteps.size
                        if (total > 0 && state.activeTurnPlaybackStepIndex < total) {
                            replay = ReplayTracking(modal.resultId, fightKey, modal.turnNumber, mono, total, state.playbackSpeedMultiplier)
                        }
                    }
                }
            }

            // Passe do aparelho (dupla): da tela "Passe o aparelho" ao desbloqueio, em luta ou no voto da cena.
            val awaitingPass = adv.mode == GameMode.LOCAL_DUO && (
                (combat != null && combat.phase == CombatPhase.PLANNING && combat.awaitingPassDeviceScreen) ||
                    adv.duoVoteState.awaitingPassDeviceForVote)
            val passStart = passStartMono
            if (awaitingPass && passStart == null) {
                passStartMono = mono
                passFightKey = fightKey.takeIf { combat?.awaitingPassDeviceScreen == true }
            } else if (!awaitingPass && passStart != null) {
                val wait = maxOf(0L, mono - passStart)
                updateJourney(journeyKey) {
                    it.copy(devicePassWaitsMs = (it.devicePassWaitsMs + wait).takeLast(ProductTelemetryCatalogue.MAX_PASS_WAITS_PER_JOURNEY))
                }
                passFightKey?.let { key -> updateFight(key) { it.copy(devicePasses = it.devicePasses + 1, devicePassWaitMs = it.devicePassWaitMs + wait) } }
                passStartMono = null
                passFightKey = null
            }
        }

        if (adv != null) {
            lastJourneyKey = journeyKey
            lastFightKey = fightKey
        }
        if (milestone) {
            markActiveDay(epochDayOf(now))
            flush()
        }
    }

    /** O registro como está agora (a sessão aberta com o tempo em primeiro plano até este instante). */
    fun snapshot(): ProductTelemetryLog = synchronized(lock) { logForWrite(wallClockMs()) }

    /** O resumo para o relatório exportado, calculado agora no aparelho. */
    fun summaryNow(): ProductTelemetrySummary = synchronized(lock) {
        val now = wallClockMs()
        TelemetryRecorder.summarizeProduct(logForWrite(now), now, epochDayOf(now))
    }

    // --- internos ---

    private inline fun guarded(block: () -> Unit) {
        synchronized(lock) { runCatching(block) }
    }

    private fun FightPaceRecord.fightKeyOf(): String = "$journeyKey|$combatId|$attemptId"

    private fun stageOf(adv: AdventureState): String = adv.journey?.let { "ato ${it.actIndex + 1}" } ?: adv.currentNode.code

    private fun screenOf(state: RessonanciaUiState): String {
        val phase = state.adventure?.journey?.phase
        return if (state.currentScreen == AppScreen.ADVENTURE_SCENE && phase != null) "${state.currentScreen.name}/${phase.name}" else state.currentScreen.name
    }

    private fun planningOf(report: PlaytestReport?, combatId: String, attemptId: String, turn: Int, adv: AdventureState): Map<HeroId, Long> {
        val humans = if (adv.mode == GameMode.SOLO_BOT) setOf(adv.humanHero) else HeroId.entries.toSet()
        val attempt = report?.naturalAttempts?.firstOrNull { it.combatId == combatId && it.attemptId == attemptId } ?: return emptyMap()
        return attempt.heroTurnLogs.filter { it.turnNumber == turn && it.heroId in humans }.associate { it.heroId to it.planningDurationMs }
    }

    /** Fecha o trecho de planejamento aberto (se houver) e soma ao turno em curso. */
    private fun closePlanningSegment(mono: Long) {
        val since = planningOpenSinceMono ?: return
        planningAccumMs = (planningAccumMs ?: 0L) + maxOf(0L, mono - since)
        planningOpenSinceMono = null
    }

    /** Marca como abandonada a luta [key] se ela ainda não tinha resultado; true se mudou. */
    private fun abandonFight(key: String?, now: Long): Boolean {
        if (key == null || log.fights.none { it.fightKeyOf() == key && it.outcome == ProductFightOutcome.STARTED }) return false
        updateFight(key) { it.copy(outcome = ProductFightOutcome.ABANDONED, endedAtEpochMs = now) }
        return true
    }

    private fun updateJourney(key: String, transform: (ProductJourneyRecord) -> ProductJourneyRecord) {
        log = log.copy(journeys = log.journeys.map { if (it.journeyKey == key) transform(it) else it })
    }

    private fun updateFight(key: String, transform: (FightPaceRecord) -> FightPaceRecord) {
        log = log.copy(fights = log.fights.map { if (it.fightKeyOf() == key) transform(it) else it })
    }

    private fun updateTurn(fightKey: String, turn: Int, transform: (TurnPaceRecord) -> TurnPaceRecord) =
        updateFight(fightKey) { f -> f.copy(turns = f.turns.map { if (it.turnNumber == turn) transform(it) else it }) }

    private fun markActiveDay(day: Long) {
        if (day !in log.activeDays) log = log.copy(activeDays = (log.activeDays + day).sorted())
    }

    private fun logForWrite(now: Long): ProductTelemetryLog {
        val start = foregroundStartMono
        val sessions = if (start != null && log.sessions.isNotEmpty()) {
            val live = foregroundBaseMs + maxOf(0L, monotonicClockMs() - start)
            log.sessions.dropLast(1) + log.sessions.last().copy(foregroundMs = live)
        } else log.sessions
        return log.copy(sessions = sessions, lastSeenEpochMs = now)
    }

    private fun flush() {
        val now = wallClockMs()
        markActiveDay(epochDayOf(now))
        pendingWrite.set(logForWrite(now))
        runCatching {
            writer.execute { pendingWrite.getAndSet(null)?.let { repository.saveProductLogAtomic(it) } }
        }
    }

    companion object {
        /** Cenários de referência (ferramentas de teste) ficam fora do registro de produto. */
        private const val REFERENCE_ADVENTURE_PREFIX = "ref_adv_"

        /** Uma única thread de fundo, de baixa prioridade, que morre com o processo. */
        fun defaultWriter(): Executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "ressonancia-telemetria").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }
        }

        /** Uma sessão que ficou aberta (processo morto em primeiro plano) fecha no último instante gravado. */
        internal fun closeSessionLeftOpen(log: ProductTelemetryLog): ProductTelemetryLog {
            val last = log.sessions.lastOrNull() ?: return log
            if (last.endEpochMs != null) return log
            return log.copy(sessions = log.sessions.dropLast(1) + last.copy(endEpochMs = log.lastSeenEpochMs ?: last.startEpochMs, recovered = true))
        }

        @Volatile
        private var processInstance: ProductTelemetryStore? = null

        /** O registro do processo (um só, mesmo com a Activity recriada); a exportação do relatório o lê por [currentSummary]. */
        fun obtain(storageDir: File): ProductTelemetryStore =
            processInstance ?: synchronized(this) { processInstance ?: ProductTelemetryStore(SaveRepository(storageDir)).also { processInstance = it } }

        /** O resumo do registro do processo, ou null quando não há (testes, prévias). */
        fun currentSummary(): ProductTelemetrySummary? = processInstance?.let { runCatching { it.summaryNow() }.getOrNull() }

        /** PR-2: o registro do processo para o pedido de exportação, ou null quando não há registro (testes, prévias). */
        fun currentLog(): ProductTelemetryLog? = processInstance?.let { runCatching { it.snapshot() }.getOrNull() }
    }
}
