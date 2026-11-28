package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.CombatAttemptReport
import br.com.ressonancia.core.replay.HeroTurnTelemetry
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.core.rules.GameEngine

/**
 * PT2: command-level emulation of the LOCAL_DUO paths of the app's RessonanciaViewModel
 * (android/app/.../ui/RessonanciaViewModel.kt). Only engine calls and the state the app persists
 * are reproduced; UI-only state (sound, toasts, timers) is ignored. The emulation is copied, not
 * imported, because :app is an Android module unavailable to :core tests.
 */
sealed class DuoCommand {
    data class Vote(val voter: HeroId, val optionId: String, val commitId: String) : DuoCommand()
    data object UnlockVote : DuoCommand()
    data object UnlockCombatPass : DuoCommand()
    /** Draft plan persisted by updateActiveHeroPlan (already validated by the emulated setters). */
    data class DraftPlan(val hero: HeroId, val plan: HeroTurnPlan) : DuoCommand()
    data class ConfirmPlan(val hero: HeroId) : DuoCommand()
    data object AckPlayback : DuoCommand()
    data class ExcessDiscard(val hero: HeroId, val physicalCardId: String, val commandId: String) : DuoCommand()
    data class ConfirmVictory(val commitId: String) : DuoCommand()
    data class Retry(val commandId: String) : DuoCommand()
}

data class SimSnapshot(
    val adventure: AdventureState,
    val report: PlaytestReport?,
    val pendingResult: TurnResolutionResult?,
    val lastResult: TurnResolutionResult?
)

class DuoAppSimulator(initial: AdventureState) {
    var adventure: AdventureState = initial
    var report: PlaytestReport? = null
    var pendingResult: TurnResolutionResult? = null
    var lastResult: TurnResolutionResult? = null

    /** Last engine call results, for idempotency checks by the harness. */
    var lastResolution: TurnResolutionResult? = null
        private set
    var lastResolutionPlans: Pair<HeroTurnPlan, HeroTurnPlan>? = null
        private set
    var lastExcessResult: TurnResolutionResult? = null
        private set
    var lastPreTurnCombat: CombatState? = null
        private set

    fun snapshot() = SimSnapshot(adventure, report, pendingResult, lastResult)
    fun restore(s: SimSnapshot) {
        adventure = s.adventure; report = s.report; pendingResult = s.pendingResult; lastResult = s.lastResult
    }

    fun apply(cmd: DuoCommand) {
        lastResolution = null; lastExcessResult = null; lastResolutionPlans = null; lastPreTurnCombat = null
        when (cmd) {
            is DuoCommand.Vote -> {
                val next = AdventureEngine.submitDuoSceneVote(adventure, cmd.voter, cmd.optionId, cmd.commitId)
                report = syncReport(report, next)
                val c = next.activeCombat
                adventure = if (c != null) next.copy(activeCombat = c.copy(awaitingPassDeviceScreen = true)) else next
            }
            DuoCommand.UnlockVote -> adventure = AdventureEngine.unlockDuoVotePassScreen(adventure)
            DuoCommand.UnlockCombatPass -> {
                val c = adventure.activeCombat!!
                adventure = adventure.copy(activeCombat = c.copy(awaitingPassDeviceScreen = false))
            }
            is DuoCommand.DraftPlan -> {
                val c = adventure.activeCombat!!
                adventure = adventure.copy(activeCombat = c.updatePlan(cmd.hero) { cmd.plan })
            }
            is DuoCommand.ConfirmPlan -> confirm(cmd.hero)
            DuoCommand.AckPlayback -> {
                lastResult = pendingResult ?: lastResult
                pendingResult = null
            }
            is DuoCommand.ExcessDiscard -> {
                val c = adventure.activeCombat!!
                val res = GameEngine.resolveMandatoryExcessDiscard(c, cmd.hero, cmd.physicalCardId, cmd.commandId)
                lastExcessResult = res
                val nc = if (res.nextState.phase == CombatPhase.PLANNING) res.nextState.copy(awaitingPassDeviceScreen = true) else res.nextState
                adventure = adventure.copy(rhenHp = nc.rhen.hp, ilsaHp = nc.ilsa.hp, rng = nc.rng, activeCombat = nc)
            }
            is DuoCommand.ConfirmVictory -> {
                val next = AdventureEngine.confirmCombatVictoryAndAdvance(adventure, cmd.commitId)
                report = syncReport(report, next)
                adventure = next
                pendingResult = null
            }
            is DuoCommand.Retry -> {
                val next = AdventureEngine.retryCurrentCombatWithFullHp(adventure, cmd.commandId)
                val rc = next.activeCombat
                adventure = if (rc != null) next.copy(activeCombat = rc.copy(awaitingPassDeviceScreen = true)) else next
                report = syncReport(report, adventure)
                pendingResult = null
            }
        }
    }

    private fun confirm(activeHero: HeroId) {
        val combat = adventure.activeCombat!!
        val confirmed = combat.planFor(activeHero).copy(isConfirmed = true)
        val updated = combat.updatePlan(activeHero) { confirmed }
        val partner = activeHero.partner()
        if (updated.hero(partner).isFallen || updated.planFor(partner).isConfirmed) {
            val finalCombat = if (updated.hero(partner).isFallen) updated.updatePlan(partner) { it.copy(isConfirmed = true) } else updated
            resolveAndPersist(finalCombat)
        } else {
            adventure = adventure.copy(activeCombat = updated.copy(activePlannerInDuo = partner, awaitingPassDeviceScreen = true))
        }
    }

    private fun resolveAndPersist(combat: CombatState) {
        val resultId = "turn_${combat.combatId}_${combat.attemptId}_${combat.turnNumber}"
        val resolution = GameEngine.resolveTurn(combat, combat.planRhen, combat.planIlsa, resultId, emptySet())
        lastResolution = resolution
        lastResolutionPlans = combat.planRhen to combat.planIlsa
        lastPreTurnCombat = combat
        val telemetry = TelemetryRecorder.recordTurnTelemetry(
            botHeroId = null,
            botPolicyVersion = combat.planFor(adventure.humanHero.partner()).botPolicyVersion ?: "legacy-unknown",
            preTurnState = combat,
            postTurnResult = resolution,
            rhenPlanningMs = 0L,
            ilsaPlanningMs = 0L
        )
        val next = if (resolution.nextState.phase == CombatPhase.PLANNING) resolution.nextState.copy(awaitingPassDeviceScreen = true) else resolution.nextState
        val updatedAdventure = adventure.copy(rhenHp = next.rhen.hp, ilsaHp = next.ilsa.hp, rng = next.rng, activeCombat = next)
        report = appendTurnTelemetry(resolution, report, updatedAdventure, next, telemetry)
        adventure = updatedAdventure
        pendingResult = resolution
        lastResult = resolution
    }

    companion object {
        fun syncReport(existing: PlaytestReport?, adventure: AdventureState): PlaytestReport {
            val base = existing ?: PlaytestReport(
                appVersion = "pt2-harness",
                rulesetVersion = adventure.rulesetVersion,
                contentVersion = adventure.contentVersion,
                sessionId = adventure.sessionId,
                adventureId = adventure.adventureId,
                adventureSeed = adventure.seed,
                mode = adventure.mode,
                humanHero = adventure.humanHero
            )
            return base.copy(
                chosenRoute = adventure.chosenRoute?.code,
                chosenCampfire = adventure.chosenCampfire?.code,
                committedChoices = adventure.committedChoices
            )
        }

        fun appendTurnTelemetry(
            resolution: TurnResolutionResult,
            report: PlaytestReport?,
            adventure: AdventureState,
            combatAfterTurn: CombatState,
            turnTelemetry: List<HeroTurnTelemetry>
        ): PlaytestReport {
            val base = syncReport(report, adventure)
            val outcomeLabel = when (combatAfterTurn.phase) {
                CombatPhase.VICTORY -> "VICTORY"
                CombatPhase.DEFEAT -> "DEFEAT"
                else -> "IN_PROGRESS"
            }
            val list = base.naturalAttempts.toMutableList()
            val idx = list.indexOfFirst { it.combatId == combatAfterTurn.combatId && it.attemptId == combatAfterTurn.attemptId }
            val previousLogs = if (idx != -1) list[idx].heroTurnLogs else emptyList()
            val updated = CombatAttemptReport(
                combatId = combatAfterTurn.combatId,
                attemptId = combatAfterTurn.attemptId,
                isReferenceScenario = combatAfterTurn.isReferenceScenario,
                scenarioName = combatAfterTurn.scenarioName,
                combatSeed = combatAfterTurn.rng.initialSeed,
                outcome = outcomeLabel,
                totalTurns = combatAfterTurn.turnNumber,
                resonanceTriggered = combatAfterTurn.resonanceTriggeredThisCombat,
                rhenFirstUltimateReadyTurn = combatAfterTurn.rhen.firstUltimateReadyTurn,
                rhenFirstUltimateUsedTurn = combatAfterTurn.rhen.firstUltimateUsedTurn,
                rhenUltimateExpiredCount = combatAfterTurn.rhen.ultimateExpiredCount,
                ilsaFirstUltimateReadyTurn = combatAfterTurn.ilsa.firstUltimateReadyTurn,
                ilsaFirstUltimateUsedTurn = combatAfterTurn.ilsa.firstUltimateUsedTurn,
                ilsaUltimateExpiredCount = combatAfterTurn.ilsa.ultimateExpiredCount,
                heroTurnLogs = previousLogs + turnTelemetry,
                sharedTurnDamageLogs = (if (idx != -1) list[idx].sharedTurnDamageLogs else emptyList()) +
                    TelemetryRecorder.recordSharedTurnDamage(resolution)
            )
            if (idx != -1) list[idx] = updated else list.add(updated)
            return base.copy(naturalAttempts = list)
        }
    }
}
