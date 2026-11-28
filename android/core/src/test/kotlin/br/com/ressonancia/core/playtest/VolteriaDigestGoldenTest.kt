package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.CodexRules
import br.com.ressonancia.core.chronicle.EchoCatalogue
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.JourneyResult
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Golden da jornada de Voltéria (Etapa 4, Passo 3): ruleset local 5.0-J.2, bot+bot, solo e dupla, seeds 1..50, sem e com Provas, e três
 * Crônicas congeladas diferentes no snapshot: vazia (nenhum eco), caravana SALVA + vila RASTROS (E1 e E4, opções novas) e caravana
 * PERDIDA + vila PROTEGIDA + sentinela VENCIDA (E2, E3 e E5, variantes de cena). Cada linha fixa o SHA-256 do estado final (com o
 * snapshot) e das lutas; com Provas, também o de todos os eventos de combate. Política em [GoldenDigestFiles]: gravado só com
 * JOURNEY_VOLTERIA_DIGEST_WRITE=1, conferido sem a variável; os goldens antigos não são tocados.
 */
class VolteriaDigestGoldenTest {
    private fun chronicleOf(vararg facts: Pair<String, String>): Chronicle =
        facts.fold(Chronicle()) { c, (pivot, outcome) -> c.record("golden_presente", pivot, outcome) }

    /** Rótulo (vai no cenário e, portanto, no sorteio) -> Crônica congelada. */
    private val chronicles: List<Pair<String, Chronicle>> = listOf(
        "cronica-vazia" to Chronicle(),
        "caravana-salva+vila-rastros" to chronicleOf(
            ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA,
            ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS
        ),
        "caravana-perdida+vila-protegida+sentinela-vencida" to chronicleOf(
            ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_PERDIDA,
            ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA,
            ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA
        )
    )
    private val chronicleByTag = chronicles.toMap()

    private val scenarios: List<Scenario> = chronicles.flatMap { (tag, _) ->
        listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO).map { mode ->
            Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = tag)
        }
    }

    private fun runAll(provas: Boolean): List<JourneyResult> {
        val results = JourneyPlaytestHarness.run(
            scenarios = scenarios,
            seeds = SEEDS,
            seedStart = 1L,
            threads = Runtime.getRuntime().availableProcessors(),
            provas = provas,
            config = RulesetCatalogue.localJourneyRuleset,
            definition = JourneyCatalogue.volteria,
            chronicleOf = { chronicleByTag.getValue(it.tag) }
        )
        val violations = results.flatMap { it.violations }
        assertTrue("violações em Voltéria (provas=$provas): ${violations.take(5)}", violations.isEmpty())
        assertTrue(results.all { it.finalAdventure.rulesetVersion == RulesetCatalogue.rulesetJ2.rulesetVersion })
        assertTrue(results.all { it.finalAdventure.journey!!.definitionId == JourneyCatalogue.VOLTERIA_ID })
        assertTrue(results.all { it.finalAdventure.journey!!.chronicleSnapshot == chronicleByTag.getValue(it.scenario.tag).snapshot() })
        assertTrue("Voltéria não escreve pivô", results.all { ChronicleRules.confirmedPivots(it.finalAdventure).isEmpty() })
        return results
    }

    /** Toda variante de eco foi vista no conjunto, e as duas opções criadas por eco foram escolhidas ao menos uma vez. */
    private fun assertEchoesPlayed(results: List<JourneyResult>, provas: Boolean) {
        val seen = results.flatMap { CodexRules.seenKeys(it.finalAdventure) }.toSet()
        val sceneKeys = EchoCatalogue.echoes.map { EchoRules.sceneKeyOf(it) }
        assertEquals("variantes vistas (provas=$provas)", sceneKeys.toSet(), sceneKeys.filter { it in seen }.toSet())
        val chosen = results.flatMap { r -> r.finalAdventure.journey!!.choices.map { it.optionId } }.toSet()
        val echoOptions = EchoCatalogue.echoes.mapNotNull { it.option?.optionId }
        val counts = echoOptions.associateWith { o -> results.count { r -> r.finalAdventure.journey!!.choices.any { it.optionId == o } } }
        println("Voltéria (provas=$provas): jornadas que escolheram opção de eco $counts")
        assertTrue("opções de eco nunca escolhidas: ${echoOptions - chosen}", chosen.containsAll(echoOptions))
        val emptyTag = chronicles.first().first
        assertTrue("Crônica vazia não vê eco", results.filter { it.scenario.tag == emptyTag }.all { r -> CodexRules.seenKeys(r.finalAdventure).none { it in sceneKeys } })
    }

    /**
     * Etapa 5, Passo 4 (B5.9 e B5.10): vitórias, quantas vezes cada técnica de Voltéria foi emprestada (prêmio da luta, mais a Alvorada pela
     * oficina) e a distribuição das escolhas do ato 3 (critério T da B5.10: nenhuma opção acima de 60%; medido e registrado, sem forçar).
     */
    private fun printLoanStats(results: List<JourneyResult>, provas: Boolean) {
        val completed = results.count { it.completed }
        val volteriaCards = RulesetCatalogue.volteriaAbilities
        val loans = sortedMapOf<String, Int>()
        for (r in results) {
            val j = r.finalAdventure.journey!!
            for (card in j.loaned.values.flatten().filter { it in volteriaCards } + j.loanedBridges) loans.merge(card.code, 1, Int::plus)
        }
        val act3 = results.mapNotNull { r -> r.finalAdventure.journey!!.choices.firstOrNull { it.actIndex == 2 }?.optionId }
            .groupingBy { it }.eachCount().toSortedMap()
        val total = act3.values.sum()
        val pct = act3.mapValues { (_, n) -> String.format(java.util.Locale.ROOT, "%.1f%%", 100.0 * n / total) }
        println("Voltéria (provas=$provas): concluídas $completed/${results.size}; empréstimos por técnica $loans; ato 3 $act3 $pct")
        // B5.9: a técnica emprestada nunca vai para a coleção (a política do teste é OwnedPolicy.BASE) e cada herói só leva as dele.
        assertTrue(results.all { r -> r.finalAdventure.journey!!.owned.values.flatten().none { it in volteriaCards } })
        assertTrue(results.all { r -> r.finalAdventure.journey!!.pendingPostFightLoans.isEmpty() })
    }

    private fun eventsSha(r: JourneyResult): String =
        MessageDigest.getInstance("SHA-256").digest(r.combats.joinToString("\n") { it.eventsSha }.toByteArray())
            .joinToString("") { "%02x".format(it) }

    @Test
    fun volteriaJourneyMatchesGoldenDigests() {
        val lines = mutableListOf<String>()
        for (provas in listOf(false, true)) {
            val results = runAll(provas)
            assertTrue("nenhuma jornada de Voltéria concluída (provas=$provas)", results.any { it.completed })
            assertEchoesPlayed(results, provas)
            printLoanStats(results, provas)
            lines += results.map { r ->
                "${r.seed} ${r.scenario.label}${if (provas) "/provas" else ""} ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest}" +
                    if (provas) " ev=${eventsSha(r)}" else ""
            }
        }
        GoldenDigestFiles.checkOrWrite("journey-volteria-5.0-J.2-seeds-1-$SEEDS.txt", lines, "JOURNEY_VOLTERIA_DIGEST_WRITE")
    }

    private companion object {
        const val SEEDS = 50
    }
}
