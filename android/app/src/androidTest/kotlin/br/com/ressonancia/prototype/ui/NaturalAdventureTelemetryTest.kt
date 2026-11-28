package br.com.ressonancia.prototype.ui

import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Automatic Android application flow with bot-surrogate inputs, not a manual usability playtest. */
class NaturalAdventureTelemetryTest {
    @Test fun naturalIlsaAdventurePersistsEffectiveDamageAndResumesWithoutDuplicatingTurns() = runAdventure(false)

    @Test fun committedBridgeSignalKeepsBotPolicyAndPhysicalResultAcrossRestarts() = runAdventure(true)

    @Test fun naturalRhenAdventureWithIlsaBotResumesWithoutTransitFailures() = runAdventure(false, HeroId.RHEN)

    @Test fun rhenBridgeSignalWithIlsaBotResumesWithoutTransitFailures() = runAdventure(true, HeroId.RHEN)

    private fun runAdventure(bridgeSignal: Boolean, humanHero: HeroId = HeroId.ILSA) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.cacheDir, "telemetry-${System.nanoTime()}").apply { mkdirs() }
        val repository = SaveRepository(dir)
        var vm = RessonanciaViewModel(repository)
        vm.startNewAdventure(GameMode.SOLO_BOT, humanHero, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        for (battle in 0..1) {
            var safety = 0
            while (vm.uiState.value.activeCombat!!.phase == CombatPhase.PLANNING && safety++ < 40) {
                val state = vm.uiState.value.activeCombat!!
                vm.updateActiveHeroPlan { BotPlanner.plan(state, humanHero).copy(isConfirmed = false,
                    pings = if (bridgeSignal) listOf(PingType.BRIDGE) else emptyList()) }
                vm.confirmActiveHeroPlan()
                val report = vm.uiState.value.playtestReport!!
                val result = vm.uiState.value.activeTurnResolutionModal!!
                vm = RessonanciaViewModel(repository)
                assertEquals(report, vm.uiState.value.playtestReport)
                assertEquals(result, vm.uiState.value.activeTurnResolutionModal)
                vm.confirmActiveHeroPlan()
                assertEquals(report, vm.uiState.value.playtestReport)
                vm.dismissTurnResolutionModal()
                while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
                    val combat = vm.uiState.value.activeCombat!!
                    vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
                }
            }
            assertEquals(CombatPhase.VICTORY, vm.uiState.value.activeCombat!!.phase)
            vm.confirmVictoryAndContinueAdventure()
            if (battle == 0) {
                vm.selectNarrativeOptionInSoloOrConfirm(if (humanHero == HeroId.RHEN) "opt_fogueira_descansar" else "opt_fogueira_ponte")
                vm.selectNarrativeOptionInSoloOrConfirm("opt_iniciar_kael")
                assertEquals(RulesetCatalogue.defaultRuleset.kaelMaxHp, vm.uiState.value.activeCombat!!.enemies.single().hp)
            }
        }
        val report = vm.uiState.value.playtestReport!!
        assertEquals(2, report.naturalAttempts.size)
        for ((index, attempt) in report.naturalAttempts.withIndex()) {
            assertEquals(if (index == 0) RulesetCatalogue.defaultRuleset.ecoLoboMaxHp * 2 else RulesetCatalogue.defaultRuleset.kaelMaxHp,
                attempt.heroTurnLogs.sumOf { it.damageDealtToEnemyHp } + attempt.sharedTurnDamageLogs.sumOf { it.damageToEnemyHp })
            assertTrue(attempt.heroTurnLogs.all { it.damageAccountingVersion == DamageAccounting.CURRENT_VERSION })
            assertTrue(attempt.heroTurnLogs.filter { it.heroId == humanHero.partner() }.all { it.botPolicyVersion == BotPolicies.SOLO_DEFAULT.version })
            assertTrue(attempt.heroTurnLogs.filter { it.heroId == humanHero }.all { it.botPolicyVersion == null })
            assertTrue(attempt.heroTurnLogs.flatMap { it.failedActionsWithReasons }.none { it.contains("ORIGIN_IN_TRANSIT") })
        }
        val evidence = File(context.getExternalFilesDir(null), "bot-bridge-evidence").apply { mkdirs() }
        val label = if (bridgeSignal) "bridge-signal" else "no-signal"
        File(evidence, "natural-${humanHero.name.lowercase()}-$label.json").writeText(TelemetryRecorder.exportReportAsJson(report))
        File(evidence, "natural-${humanHero.name.lowercase()}-$label.md").writeText(TelemetryRecorder.exportReportAsMarkdownSummary(report))
    }
}
