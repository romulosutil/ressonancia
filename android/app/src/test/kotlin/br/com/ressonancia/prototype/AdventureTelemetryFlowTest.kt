package br.com.ressonancia.prototype

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AdventureTelemetryFlowTest {
    @get:Rule val folders = TemporaryFolder()

    @Test fun naturalSoloReportsConserveEncounterAndBossHpAcrossBothHeroesRoutesAndCampfires() {
        for (hero in HeroId.entries) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            val dir = folders.newFolder("${hero}_${route}_$camp")
            var vm = RessonanciaViewModel(SaveRepository(dir))
            vm.startNewAdventure(GameMode.SOLO_BOT, hero, 20261019L)
            vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_$route")
            for (battle in 0..1) {
                var safety = 0
                while (vm.uiState.value.activeCombat!!.phase != CombatPhase.VICTORY && safety++ < 40) {
                    val state = vm.uiState.value.activeCombat!!
                    assertEquals(CombatPhase.PLANNING, state.phase)
                    assertTrue(vm.updateActiveHeroPlan { BotPlanner.plan(state, hero).copy(isConfirmed = false) })
                    vm.confirmActiveHeroPlan()
                    val result = vm.uiState.value.activeTurnResolutionModal!!
                    for (event in result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()) {
                        assertEquals(event.receivedDamage, event.hpLost + event.absorbedByGuard + event.overkillDamage)
                    }
                    val reportBefore = vm.uiState.value.playtestReport
                    vm = RessonanciaViewModel(SaveRepository(dir))
                    assertEquals(reportBefore, vm.uiState.value.playtestReport)
                    assertEquals(result, vm.uiState.value.activeTurnResolutionModal)
                    vm.dismissTurnResolutionModal()
                    while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
                        val combat = vm.uiState.value.activeCombat!!
                        vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
                    }
                }
                assertEquals(CombatPhase.VICTORY, vm.uiState.value.activeCombat!!.phase)
                vm.confirmVictoryAndContinueAdventure()
                if (battle == 0) {
                    vm.selectNarrativeOptionInSoloOrConfirm("opt_fogueira_$camp")
                    vm.selectNarrativeOptionInSoloOrConfirm("opt_iniciar_kael")
                    assertEquals(RulesetCatalogue.defaultRuleset.kaelMaxHp, vm.uiState.value.activeCombat!!.enemies.single().hp)
                }
            }
            val report = vm.uiState.value.playtestReport!!
            assertEquals(2, report.naturalAttempts.size)
            for ((index, attempt) in report.naturalAttempts.withIndex()) {
                assertEquals("VICTORY", attempt.outcome)
                assertTrue(attempt.heroTurnLogs.all { it.damageAccountingVersion == DamageAccounting.CURRENT_VERSION })
                assertTrue(attempt.heroTurnLogs.filter { it.heroId != hero }.all { it.botPolicyVersion == BotPolicies.SOLO_DEFAULT.version })
                assertTrue(attempt.heroTurnLogs.filter { it.heroId == hero }.all { it.botPolicyVersion == null })
                val effectiveHp = attempt.heroTurnLogs.sumOf { it.damageDealtToEnemyHp } +
                    attempt.sharedTurnDamageLogs.sumOf { it.damageToEnemyHp }
                val rules = RulesetCatalogue.defaultRuleset
                val expected = if (index == 1) rules.kaelMaxHp else if (route == "vila") rules.ecoLoboMaxHp * 2 else rules.sentinelaMaxHp + rules.ecoLoboMaxHp
                assertEquals(expected, effectiveHp)
                val heroTurns = attempt.heroTurnLogs.size / 2
                assertEquals(heroTurns, attempt.sharedTurnDamageLogs.size)
            }
            assertTrue(TelemetryRecorder.exportReportAsMarkdownSummary(report).contains("dano efetivo em Vida"))
        }
    }

    @Test fun sharedResonanceIsSavedOnceThroughViewModelAndAnimationRestart() {
        val dir = folders.newFolder("shared")
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.startReferenceScenario("RESONANCE", humanHero = HeroId.RHEN)
        val state = vm.uiState.value.activeCombat!!
        vm.updateActiveHeroPlan { HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(state.enemies.first().instanceId)))) }
        vm.confirmActiveHeroPlan()
        val report = vm.uiState.value.playtestReport!!
        val attempt = report.referenceScenarioAttempts.single()
        assertTrue(attempt.resonanceTriggered)
        assertEquals(RulesetCatalogue.defaultRuleset.resonanceFixedDamage, attempt.sharedTurnDamageLogs.single().damageToEnemyHp)
        val restored = RessonanciaViewModel(SaveRepository(dir))
        assertEquals(report, restored.uiState.value.playtestReport)
        restored.confirmActiveHeroPlan()
        assertEquals(report, restored.uiState.value.playtestReport)
    }
}
