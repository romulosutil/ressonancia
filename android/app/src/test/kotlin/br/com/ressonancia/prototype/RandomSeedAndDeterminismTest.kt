package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.REFERENCE_SCENARIO_DEFAULT_SEED
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.defaultRandomSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * PN-3: novas jornadas e aventuras sem semente explícita sorteiam e gravam a própria semente no save/relatório,
 * mantendo retomada, repetição de luta (`retryVariesSeed`), replay, reinício e cenários de referência 100% determinísticos.
 */
class RandomSeedAndDeterminismTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File, seedGenerator: () -> Long) =
        RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir), seedGenerator = seedGenerator)

    @Test
    fun newJourneysWithoutCustomSeedDrawDistinctRecordedSeedsInJ2AndJ4() {
        val dir = folders.newFolder("pn3_journeys")
        val drawn = ArrayDeque(listOf(10101L, 20202L, 30303L))
        val vm = vm(dir) { drawn.removeFirst() }

        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN)
        val firstAdv = vm.uiState.value.adventure!!
        assertEquals(10101L, firstAdv.seed)
        assertEquals(10101L, vm.uiState.value.playtestReport!!.adventureSeed)
        val snap1 = (SaveRepository(dir).load() as SaveLoadOutcome.Loaded).snapshot
        assertEquals(10101L, snap1.adventure.seed)
        assertEquals(10101L, snap1.playtestReport.adventureSeed)

        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.ILSA, customSeed = null)
        val secondAdv = vm.uiState.value.adventure!!
        assertEquals("5.0-J.4", secondAdv.rulesetVersion)
        assertEquals(20202L, secondAdv.seed)
        assertNotEquals(firstAdv.seed, secondAdv.seed)

        vm.setJ4TechniquesEnabled(false)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, customSeed = null)
        val j2Adv = vm.uiState.value.adventure!!
        assertEquals("5.0-J.2", j2Adv.rulesetVersion)
        assertEquals(30303L, j2Adv.seed)
        assertTrue(drawn.isEmpty())
    }

    @Test
    fun newClassicAdventuresWithoutCustomSeedAlsoDrawFromGenerator() {
        val dir = folders.newFolder("pn3_classic")
        val drawn = ArrayDeque(listOf(55555L, 66666L))
        val vm = vm(dir) { drawn.removeFirst() }

        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN)
        assertEquals(55555L, vm.uiState.value.adventure!!.seed)
        assertEquals(55555L, vm.uiState.value.playtestReport!!.adventureSeed)

        vm.setPlaytestRulesEnabled(true)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.LOCAL_DUO, HeroId.RHEN, customSeed = null)
        assertEquals(RulesetCatalogue.rulesetT3Cand4.rulesetVersion, vm.uiState.value.adventure!!.rulesetVersion)
        assertEquals(66666L, vm.uiState.value.adventure!!.seed)
    }

    @Test
    fun resumeRetryReplayRestartAndReportRemainDeterministicFromSavedSeed() {
        val dirA = folders.newFolder("pn3_det_a")
        val dirB = folders.newFolder("pn3_det_b")

        fun runJourneySlice(dir: File): Triple<Long, Long, Pair<String, String>> {
            val generated = ArrayDeque(listOf(777888L))
            val vm = vm(dir) { generated.removeFirst() }
            vm.setJ4TechniquesEnabled(true)
            vm.openJourneySetup()
            vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, customSeed = null)
            assertEquals(777888L, vm.uiState.value.adventure!!.seed)

            // Retomar o save num ViewModel novo NUNCA deve sortear nova semente.
            val resumed = vm(dir) { error("retomar save não deve chamar seedGenerator") }
            resumed.continueSavedAdventure()
            assertEquals(777888L, resumed.uiState.value.adventure!!.seed)

            val sceneOption = AdventureEngine.currentValidatedScene(resumed.uiState.value.adventure!!).options.first().optionId
            resumed.selectNarrativeOptionInSoloOrConfirm(sceneOption)
            assertEquals(JourneyPhase.DECK, resumed.uiState.value.adventure!!.journey!!.phase)
            val decks = HeroId.entries.associateWith { JourneyDirector.effectiveDeck(resumed.uiState.value.adventure!!, it) }
            resumed.confirmJourneyDeck(decks)

            val combat = resumed.uiState.value.activeCombat!!
            val initialCombatSeed = combat.rng.initialSeed
            assertTrue(RulesetCatalogue.configFor(resumed.uiState.value.adventure!!).retryVariesSeed)

            // Joga 1 turno determinístico, verifica rebuild de playback e executa retryCurrentFightWithFullHp.
            resumed.updateActiveHeroPlan {
                BotPlanner.plan(combat, HeroId.RHEN).copy(isConfirmed = false)
            }
            resumed.confirmActiveHeroPlan()
            val modal = resumed.uiState.value.activeTurnResolutionModal!!
            val rebuilt = TurnPlaybackBuilder.withRebuiltPresentation(modal)
            assertEquals(modal.events, rebuilt.events)
            resumed.dismissTurnResolutionModal()

            if (resumed.uiState.value.activeCombat?.phase == CombatPhase.PLANNING) {
                resumed.retryCurrentFightWithFullHp()
            }
            val retriedSeed = resumed.uiState.value.activeCombat!!.rng.initialSeed
            assertNotEquals(initialCombatSeed, retriedSeed)

            val expectedRetrySeed = AdventureEngine.retrySeedFor(initialCombatSeed, resumed.uiState.value.adventure!!.attemptCounter)
            assertEquals(expectedRetrySeed, retriedSeed)

            // Recomeçar a aventura mantém exatamente a semente gravada sem chamar seedGenerator.
            resumed.restartEntireAdventure()
            assertEquals(777888L, resumed.uiState.value.adventure!!.seed)

            val report = resumed.uiState.value.playtestReport!!
            val md = ReportExporter.reportMarkdown(report, resumed.economyReport())
            val json = ReportExporter.reportJson(report, resumed.economyReport())
            assertTrue(md.contains("777888"))
            assertTrue(json.contains("777888"))
            val normalizedDecisions = report.narratorDecisions.map {
                it.copy(decisionId = it.decisionId.substringAfter(':'))
            }
            return Triple(initialCombatSeed, retriedSeed, normalizedDecisions.toString() to md.substringAfter("## Decisões do mestre"))
        }

        val runA = runJourneySlice(dirA)
        val runB = runJourneySlice(dirB)
        assertEquals(runA.first, runB.first)
        assertEquals(runA.second, runB.second)
        assertEquals(runA.third.first, runB.third.first)
        assertEquals(runA.third.second, runB.third.second)
    }

    @Test
    fun explicitCustomSeedAndReferenceScenariosDoNotCallGenerator() {
        val dir = folders.newFolder("pn3_ref")
        var generatorCalls = 0
        val vm = vm(dir) {
            generatorCalls++
            999999L
        }

        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, customSeed = 424242L)
        assertEquals(424242L, vm.uiState.value.adventure!!.seed)
        assertEquals(0, generatorCalls)

        vm.startReferenceScenario("RESONANCE", GameMode.SOLO_BOT, HeroId.RHEN)
        assertEquals(REFERENCE_SCENARIO_DEFAULT_SEED, vm.uiState.value.adventure!!.seed)
        assertEquals(0, generatorCalls)
    }

    @Test
    fun defaultRandomSeedProducesPositiveNonZeroVaryingValues() {
        val samples = (1..32).map { defaultRandomSeed() }
        assertTrue(samples.all { it > 0L })
        assertTrue(samples.toSet().size > 1)
    }
}
