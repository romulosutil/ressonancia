package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.narrator.NarratorDecisionKind.PERK_OFFER
import br.com.ressonancia.core.narrator.NarratorDecisionKind.SCENE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 7, regra de ouro 4 e B7.7: cada decisão é gravada uma vez só, na transição que entra no ato (ou abre a oferta), antes de qualquer
 * consumidor. Pedir a mesma decisão de novo não chama o provedor nem duplica o registro; ida e volta em JSON no meio de cada fase preserva
 * os registros; repetir um commit não cria registro.
 */
class NarratorOnceTest {
    private val seed = 23L

    @Test fun askingForTheSameDecisionTwiceDoesNotCallTheProviderAgain() {
        val start = NarratorTestSupport.newJourney(seed)
        val provider = ScriptedNarratorProvider { ctx -> OfflineNarrator.propose(ctx, seed) }
        val once = NarratorTestSupport.redecide(start, SCENE, provider)
        assertEquals(1, provider.calls)
        val twice = NarratorTurn.decide(once, SCENE, provider)
        assertSame("o mesmo estado, sem mudança", once, twice)
        assertEquals(1, provider.calls)
        assertEquals(1, twice.journey!!.narratorDecisions.count { it.kind == SCENE && it.actIndex == 0 })
        // O offline também: o motor já gravou a cena do ato 1 ao criar a jornada.
        assertSame(start, NarratorTurn.decide(start, SCENE))
        // A oferta, uma vez gravada, também não chama de novo.
        val offer = NarratorTurn.decide(once, PERK_OFFER, provider)
        assertEquals(2, provider.calls)
        assertSame(offer, NarratorTurn.decide(offer, PERK_OFFER, provider))
        assertEquals(2, provider.calls)
    }

    @Test fun theRecordIsWrittenInTheTransitionThatEntersTheActOrOpensTheOffer() {
        val driver = NarratorTestSupport.Driver(NarratorTestSupport.volteriaAllPhases)
        var a = NarratorTestSupport.newJourney(seed)
        // Ao criar: só a cena do ato 1.
        assertEquals(listOf(NarratorTurn.decisionId(a.adventureId, 0, SCENE)), a.journey!!.narratorDecisions.map { it.decisionId })
        var guard = 0
        while (a.journey!!.phase != JourneyPhase.FINISHED && guard++ < 400) {
            val before = a.journey!!
            a = driver.step(a)
            val after = a.journey!!
            val added = after.narratorDecisions.drop(before.narratorDecisions.size)
            when {
                after.phase == JourneyPhase.PERK_PICK && before.phase != JourneyPhase.PERK_PICK -> {
                    // A mesma transição que abre a oferta grava a decisão, e a oferta pendente é a gravada.
                    assertEquals(listOf(PERK_OFFER), added.map { it.kind })
                    assertEquals(added.single().perkOffer, after.pendingPerkOffer)
                }
                after.actIndex != before.actIndex -> {
                    assertEquals(after.actIndex, added.last().actIndex)
                    assertEquals(SCENE, added.last().kind)
                }
                else -> assertTrue("registro fora de transição: ${added.map { it.decisionId }} em ${before.phase} -> ${after.phase}", added.isEmpty())
            }
        }
        val ids = a.journey!!.narratorDecisions.map { it.decisionId }
        assertEquals(ids.distinct(), ids)
        assertEquals(
            (1..5).map { "${a.adventureId}:act$it:scene" } + (1..4).map { "${a.adventureId}:act$it:perks" },
            a.journey!!.narratorDecisions.sortedBy { it.kind }.map { it.decisionId }
        )
    }

    @Test fun aJsonRoundTripInEveryPhaseKeepsTheRecords() {
        val driver = NarratorTestSupport.Driver(NarratorTestSupport.volteriaAllPhases)
        val phases = mutableSetOf<JourneyPhase>()
        val end = driver.playToEnd(NarratorTestSupport.newJourney(seed)) { a ->
            phases += a.journey!!.phase
            val back = NarratorTestSupport.roundTrip(a)
            assertEquals(a.journey!!.narratorDecisions, back.journey!!.narratorDecisions)
            assertEquals(a, back)
            back
        }
        assertEquals(JourneyPhase.entries.toSet() - JourneyPhase.FINISHED, phases)
        assertEquals(9, end.journey!!.narratorDecisions.size)
    }

    @Test fun repeatingACommitOrReadingTheSceneCreatesNoRecord() {
        var a = NarratorTestSupport.newJourney(seed, definition = JourneyCatalogue.world1, provas = false)
        repeat(3) { AdventureEngine.currentValidatedScene(a); JourneyDirector.decisionFor(a, 0, SCENE) }
        assertEquals(1, a.journey!!.narratorDecisions.size)
        val committed = AdventureEngine.commitChoice(a, "opt_j1_vila", "same")
        assertSame(committed, AdventureEngine.commitChoice(committed, "opt_j1_vila", "same"))
        a = AdventureEngine.commitChoice(committed, JourneyDirector.OPT_DECK_CONFIRM, "deck")
        val won = a.copy(activeCombat = a.activeCombat!!.copy(phase = br.com.ressonancia.core.model.CombatPhase.VICTORY))
        val after = AdventureEngine.confirmCombatVictoryAndAdvance(won, "win")
        assertSame(after, AdventureEngine.confirmCombatVictoryAndAdvance(after, "win"))
        assertEquals(2, after.journey!!.narratorDecisions.size)
        val perk = AdventureEngine.commitChoice(after, JourneyDirector.PERK_PREFIX + after.journey!!.pendingPerkOffer.first().code, "perk")
        assertEquals(3, perk.journey!!.narratorDecisions.size)
        assertSame(perk, AdventureEngine.commitChoice(perk, JourneyDirector.PERK_PREFIX + after.journey!!.pendingPerkOffer.first().code, "perk"))
        // Uma vitória da mesma luta confirmada de novo com outro id não reabre a oferta.
        assertEquals(perk, AdventureEngine.confirmCombatVictoryAndAdvance(perk, "win2"))
    }
}
