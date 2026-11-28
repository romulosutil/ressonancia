package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.9): o empréstimo pós-luta do bot no solo por política. bridge-7: a primeira da oferta na ordem do catálogo, sem mudança.
 * bridge-8: por variedade, (1) a candidata cujo lugar no deck do bot (o do `alternativeTo`) ainda tem a carta-base, (2) empate: rotação
 * pela quantidade de empréstimos do herói. Nas jornadas de Voltéria no solo (as do golden), a contagem por técnica do bridge-8 fica mais
 * plana que a do bridge-7, e o Último Compasso e o Espelho Reverso saem mais.
 */
class UtilityLoanPickTest {
    @Test
    fun bridge7PickIsUnchanged() {
        val candidates = listOf(ULTIMO_COMPASSO, CANHAO_DE_FORJA, FORNALHA_AZUL)
        val deck = CollectionCatalogue.baseAbilities(HeroId.RHEN)
        for (n in 0..4) {
            assertEquals(JourneyBalance.botPostFightLoanPick(HeroId.RHEN, candidates),
                JourneyBalance.botPostFightLoanPick(HeroId.RHEN, candidates, BotPolicyId.BRIDGE_7, deck, n))
        }
        assertEquals(CANHAO_DE_FORJA, JourneyBalance.botPostFightLoanPick(HeroId.RHEN, candidates))
    }

    @Test
    fun utilityPickPrefersANewPlaceThenRotates() {
        // Rhen's deck: Impacto's place already holds a loaned Canhão; Postura's and Investida's places still hold the base card.
        val deck = listOf(CANHAO_DE_FORJA, POSTURA_LEAO, INVESTIDA_RUBRA)
        val candidates = listOf(NUCLEO_GIRATORIO, ULTIMO_COMPASSO, MARTELO_DO_COLOSSO) // alternativeTo: Impacto, Postura, Investida
        val altOf = candidates.associateWith { RulesetCatalogue.cardDefinitionOrNull(it)!!.alternativeTo }
        println("LOAN alternativeTo: $altOf")
        val newPlace = candidates.filter { altOf[it] in deck }
        assertTrue("o Núcleo trocaria o Canhão emprestado antes", NUCLEO_GIRATORIO !in newPlace)
        val picks = (0..3).map { JourneyBalance.botPostFightLoanPick(HeroId.RHEN, candidates, BotPolicyId.UTILITY_8, deck, it) }
        val order = CollectionCatalogue.collectibleAbilities(HeroId.RHEN)
        val tied = newPlace.sortedBy { order.indexOf(it) }
        assertEquals("rotação entre as de lugar novo, na ordem do catálogo", (0..3).map { tied[it % tied.size] }, picks)
        // Every place taken by a loan: the rotation runs over all the candidates.
        val allLoaned = listOf(NUCLEO_GIRATORIO, FORNALHA_AZUL, MARTELO_DO_COLOSSO)
        val c2 = listOf(CANHAO_DE_FORJA, ULTIMO_COMPASSO, QUEDA_DA_BIGORNA)
        val all = c2.sortedBy { order.indexOf(it) }
        assertEquals((0..5).map { all[it % all.size] }, (0..5).map { JourneyBalance.botPostFightLoanPick(HeroId.RHEN, c2, BotPolicyId.UTILITY_8, allLoaned, it) })
        assertEquals(null, JourneyBalance.botPostFightLoanPick(HeroId.RHEN, emptyList(), BotPolicyId.UTILITY_8, deck, 0))
    }

    /** Loans of the bot's hero in the solo journeys of the Voltéria golden set (three Chronicles × seeds × with and without Provas). */
    private fun soloLoans(profile: Profile): Map<CardAbilityId, Int> {
        val chronicles = volteriaGoldenChronicles().toMap()
        val scenarios = chronicles.keys.map { Scenario(profile to profile, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = it) }
        val counts = sortedMapOf<CardAbilityId, Int>()
        for (provas in listOf(false, true)) {
            val results = JourneyPlaytestHarness.run(
                scenarios = scenarios, seeds = BotUtilityDigestGoldenTest.VOLTERIA_SEEDS, seedStart = 1L,
                threads = Runtime.getRuntime().availableProcessors(), provas = provas, config = RulesetCatalogue.localJourneyRuleset,
                definition = JourneyCatalogue.volteria, chronicleOf = { chronicles.getValue(it.tag) }
            )
            for (r in results) {
                val j = r.finalAdventure.journey!!
                val botHero = r.finalAdventure.humanHero.partner()
                for (card in j.loanedFor(botHero).filter { it in RulesetCatalogue.volteriaAbilities }) counts.merge(card, 1, Int::plus)
            }
        }
        return counts
    }

    @Test
    fun utilityLoansAreFlatterThanBridge7InTheVolteriaSoloJourneys() {
        val b7 = soloLoans(Profile.BOT)
        val b8 = soloLoans(Profile.BOT_UTILITY)
        println("LOAN empréstimos do bot por técnica (as 300 jornadas solo do conjunto do golden): bridge-7 $b7")
        println("LOAN empréstimos do bot por técnica (as 300 jornadas solo do conjunto do golden): bridge-8 $b8")
        val techniques = RulesetCatalogue.volteriaAbilities.filter { CollectionCatalogue.ownerOf(it) != null }
        fun spread(c: Map<CardAbilityId, Int>): Double {
            val total = c.values.sum().toDouble()
            val shares = techniques.map { (c[it] ?: 0) / total }
            return shares.max() - shares.min()
        }
        println("LOAN amplitude das parcelas: bridge-7 ${"%.3f".format(spread(b7))}, bridge-8 ${"%.3f".format(spread(b8))}")
        assertTrue("bridge-8 mais plano", spread(b8) < spread(b7))
        assertTrue("Último Compasso sai mais", (b8[ULTIMO_COMPASSO] ?: 0) > (b7[ULTIMO_COMPASSO] ?: 0))
        assertTrue("Espelho Reverso sai mais", (b8[ESPELHO_REVERSO] ?: 0) > (b7[ESPELHO_REVERSO] ?: 0))
    }
}
