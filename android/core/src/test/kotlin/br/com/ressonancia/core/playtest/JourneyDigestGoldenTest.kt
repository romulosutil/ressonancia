package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.JourneyResult
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Golden digests for Journey 5.0-J.1 (seeds 1..50), recorded before the core refactor (0.6.0 Etapa 1).
 * - [journeyJ1MatchesGoldenDigests]: journeys without Provas (the 0.3.0 path).
 * - [journeyJ1WithProvasMatchesGoldenDigests]: journeys with Provas (the app's offline path: Provas on, PerkTriggered announced),
 *   recorded with the pre-Etapa-1 engine; each line also pins the SHA-256 of every combat event of the journey.
 * Golden policy in [GoldenDigestFiles]: a missing golden fails; PT2_DIGEST_WRITE=1 only writes build/reports/pt2;
 * JOURNEY_DIGEST_WRITE=1 rewrites src/test/resources/digests.
 *
 * 0.6.0 (Etapa 2): goldens J.2 ([journeyJ2MatchesGoldenDigests], [journeyJ2WithProvasMatchesGoldenDigests]) no mesmo padrão, gravados
 * só com JOURNEY_J2_DIGEST_WRITE=1. Os cenários "j2deck" levam as três cartas do Presente (Bigorna Firme no deck de Rhen, Runa da Fissura
 * no de Ilsa e a Ponte de Geada como Ponte da dupla) mesmo que alguma esteja fora da loja (o perfil a tem desbloqueada), e o teste exige
 * ActionExecuted PLAY > 0 de cada uma no conjunto.
 */
class JourneyDigestGoldenTest {
    private val scenarios = listOf(
        Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
        Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.RANDOM, OwnedPolicy.ALL),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.RANDOM, OwnedPolicy.ALL)
    )

    /** The six cards a journey deck can buy beyond the base three of each hero. */
    private val purchasable = listOf(
        CardAbilityId.CORTE_SOLAR, CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO,
        CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA
    ).map { it.code }

    private fun runAll(provas: Boolean, config: RulesetConfig = RulesetCatalogue.rulesetJ1, list: List<Scenario> = scenarios): List<JourneyResult> {
        val results = JourneyPlaytestHarness.run(
            scenarios = list,
            seeds = SEEDS,
            seedStart = 1L,
            threads = Runtime.getRuntime().availableProcessors(),
            provas = provas,
            config = config
        )
        val violations = results.flatMap { it.violations }
        assertTrue("violações na jornada ${config.rulesetVersion} (provas=$provas): ${violations.take(5)}", violations.isEmpty())
        return results
    }

    // ------------------------------------------------------------------ 5.0-J.2 (0.6.0)

    /** As três cartas do Presente. */
    private val presentCards = listOf(CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA)

    /** Decks com as três cartas novas: Bigorna no lugar da Postura, Runa no lugar do Elo, Ponte de Geada como Ponte da dupla. */
    private val presentDeck = DeckSelection(
        mapOf(
            HeroId.RHEN to listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.BIGORNA_FIRME, CardAbilityId.INVESTIDA_RUBRA),
            HeroId.ILSA to listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.VEU_ESPELHADO)
        ),
        bridgeAbility = CardAbilityId.PONTE_DE_GEADA
    )

    /** Perfil que tem as três desbloqueadas (compradas antes, ou à venda): vale mesmo para uma carta que saiu da loja. */
    private val presentOwned = HeroId.entries.associateWith { h ->
        CollectionCatalogue.baseAbilities(h).toSet() + presentCards.filter { CollectionCatalogue.ownerOf(it) == h || CollectionCatalogue.ownerOf(it) == null }
    }

    private val j2Scenarios = listOf(
        Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck"),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck"),
        Scenario(Profile.NOVATO to Profile.NOVATO, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck"),
        Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.RANDOM, OwnedPolicy.ALL)
    )

    /** Cada carta do Presente foi JOGADA (ActionExecuted PLAY) no conjunto; devolve a contagem. */
    private fun assertPresentPlayed(results: List<JourneyResult>, provas: Boolean): Map<String, Int> {
        val played = sortedMapOf<String, Int>()
        for (log in results.flatMap { it.combats }) log.played.forEach { (code, n) -> played.merge(code, n, Int::plus) }
        val counts = presentCards.associate { it.code to (played[it.code] ?: 0) }
        println("Jornada J.2 (provas=$provas): ActionExecuted PLAY das cartas do Presente $counts")
        val missing = counts.filterValues { it == 0 }.keys
        assertTrue("cartas do Presente nunca jogadas (provas=$provas): $missing; jogadas: $played", missing.isEmpty())
        return counts
    }

    @Test
    fun journeyJ2MatchesGoldenDigests() {
        val results = runAll(provas = false, config = RulesetCatalogue.rulesetJ2, list = j2Scenarios)
        assertTrue("jornada J.2 não gravou o ruleset J.2", results.all { it.finalAdventure.rulesetVersion == RulesetCatalogue.rulesetJ2.rulesetVersion })
        assertPresentPlayed(results, provas = false)
        val lines = results.map { r ->
            "${r.seed} ${r.scenario.label} ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest}"
        }
        GoldenDigestFiles.checkOrWrite("journey-5.0-J.2-seeds-1-$SEEDS.txt", lines, "JOURNEY_J2_DIGEST_WRITE")
    }

    @Test
    fun journeyJ2WithProvasMatchesGoldenDigests() {
        val results = runAll(provas = true, config = RulesetCatalogue.rulesetJ2, list = j2Scenarios)
        assertTrue("jornadas J.2 com Provas sem Prova", results.all { it.finalAdventure.journey?.provasEnabled == true })
        assertPresentPlayed(results, provas = true)
        val lines = results.map { r ->
            "${r.seed} ${r.scenario.label}/provas ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest} ev=${eventsSha(r)}"
        }
        GoldenDigestFiles.checkOrWrite("journey-5.0-J.2-provas-seeds-1-$SEEDS.txt", lines, "JOURNEY_J2_DIGEST_WRITE")
    }

    /** Every purchasable card was actually PLAYED (ActionExecuted PLAY), not only present in a deck. */
    private fun assertPurchasablePlayed(results: List<JourneyResult>, provas: Boolean) {
        val played = sortedMapOf<String, Int>()
        for (log in results.flatMap { it.combats }) log.played.forEach { (code, n) -> played.merge(code, n, Int::plus) }
        val counts = purchasable.associateWith { played[it] ?: 0 }
        println("Jornada J.1 (provas=$provas): cartas compráveis jogadas $counts")
        val missing = counts.filterValues { it == 0 }.keys
        assertTrue("cartas compráveis nunca jogadas (provas=$provas): $missing; jogadas: $played", missing.isEmpty())
    }

    private fun eventsSha(r: JourneyResult): String =
        MessageDigest.getInstance("SHA-256").digest(r.combats.joinToString("\n") { it.eventsSha }.toByteArray())
            .joinToString("") { "%02x".format(it) }

    @Test
    fun journeyJ1MatchesGoldenDigests() {
        val results = runAll(provas = false)

        // Alternative cards present in decks across the runs
        val allDeckAbilities: Set<String> = results.flatMap { it.combats }.flatMap { log ->
            (log.deckRhen.split('|') + log.deckIlsa.split('|')).filter { it.isNotBlank() }
        }.toSet()
        assertTrue(
            "Todas as cartas compráveis devem aparecer nos decks: faltam ${purchasable - allDeckAbilities}",
            allDeckAbilities.containsAll(purchasable)
        )
        assertPurchasablePlayed(results, provas = false)

        val lines = results.map { r ->
            "${r.seed} ${r.scenario.label} ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest}"
        }
        GoldenDigestFiles.checkOrWrite("journey-5.0-J.1-seeds-1-$SEEDS.txt", lines, "JOURNEY_DIGEST_WRITE")
    }

    @Test
    fun journeyJ1WithProvasMatchesGoldenDigests() {
        val results = runAll(provas = true)
        assertTrue("nenhuma jornada com Provas concluída", results.any { it.completed })
        assertTrue("jornadas com Provas sem Prova jogada", results.all { it.finalAdventure.journey?.provasEnabled == true })
        assertPurchasablePlayed(results, provas = true)
        val perkEvents = sortedMapOf<String, Int>()
        for (log in results.flatMap { it.combats }) log.perkEvents.forEach { (code, n) -> perkEvents.merge(code, n, Int::plus) }
        println("Jornada J.1 (provas=true): PerkTriggered $perkEvents")
        assertTrue("jornadas com Provas sem nenhum PerkTriggered", perkEvents.values.sum() > 0)

        val lines = results.map { r ->
            "${r.seed} ${r.scenario.label}/provas ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest} ev=${eventsSha(r)}"
        }
        GoldenDigestFiles.checkOrWrite("journey-5.0-J.1-provas-seeds-1-$SEEDS.txt", lines, "JOURNEY_DIGEST_WRITE")
    }

    private companion object {
        const val SEEDS = 50
    }
}
