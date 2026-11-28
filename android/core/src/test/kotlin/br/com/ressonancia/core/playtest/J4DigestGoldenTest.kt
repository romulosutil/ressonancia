package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * 0.7.0 Etapa 1, Passo 4: goldens novos do ruleset `5.0-J.4` (`behavior-5.0-J.4.txt`, `journey-5.0-J.4.txt` e `bot-5.0-J.4.txt`),
 * sem tocar nos 14 goldens congelados anteriores. Gravados só com `J4_DIGEST_WRITE=1`; conferidos sem a variável.
 */
class J4DigestGoldenTest {
    private val j4 = RulesetCatalogue.rulesetJ4
    private val writing = System.getenv(WRITE_ENV) == "1"

    @Test
    fun duoJ4BehaviourIsPinned() {
        val stats = PlaytestStats()
        val lines = (0 until DUO_SEEDS).map { i ->
            val r = DuoPlaytestRun(pt2RunConfig(1L, i), stats, j4).run()
            "${r.config.seed} ${r.outcome} ${r.turns} ${r.behaviorDigest}"
        }
        assertTrue("violações 5.0-J.4 duo: ${stats.violations.take(3)}", stats.violations.isEmpty())
        GoldenDigestFiles.checkOrWrite("behavior-5.0-J.4.txt", lines, WRITE_ENV)
    }

    @Test
    fun journeyJ4MatchesGoldenDigests() {
        val techDeck = DeckSelection(
            mapOf(
                HeroId.RHEN to listOf(CardAbilityId.GATILHO_CONTINUO, CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardAbilityId.DESPERTAR_RUBRO),
                HeroId.ILSA to listOf(CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.TROCA_EQUIVALENTE, CardAbilityId.GUARDIAO_RUBI)
            ),
            bridgeAbility = RulesetCatalogue.defaultBridgeAbility
        )
        val techOwned = HeroId.entries.associateWith { h ->
            CollectionCatalogue.baseAbilities(h, j4).toSet() + techDeck.forHero(h).toSet()
        }
        val scenarios = listOf(
            Scenario(Profile.BOT_UTILITY to Profile.BOT_UTILITY, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
            Scenario(Profile.BOT_UTILITY to Profile.BOT_UTILITY, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
            Scenario(Profile.NOVATO to Profile.NOVATO, GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
            Scenario(
                Profile.BOT_UTILITY to Profile.BOT_UTILITY,
                GameMode.SOLO_BOT,
                DeckPolicy.DEFAULT,
                OwnedPolicy.BASE,
                deckOverride = techDeck,
                ownedOverride = techOwned,
                tag = "j4techs"
            )
        )

        val lines = mutableListOf<String>()
        val baseKitPlayed = sortedMapOf<String, Int>()
        val techPlayed = sortedMapOf<String, Int>()
        for (provas in listOf(false, true)) {
            val results = JourneyPlaytestHarness.run(
                scenarios = scenarios,
                seeds = JOURNEY_SEEDS,
                seedStart = 1L,
                threads = Runtime.getRuntime().availableProcessors(),
                provas = provas,
                config = j4,
                definition = JourneyCatalogue.world1
            )
            val violations = results.flatMap { it.violations }
            assertTrue("violações em 5.0-J.4 jornada (provas=$provas): ${violations.take(5)}", violations.isEmpty())
            assertTrue(results.all { it.finalAdventure.rulesetVersion == j4.rulesetVersion })
            assertTrue("nenhuma jornada 5.0-J.4 concluída (provas=$provas)", results.any { it.completed })
            for (r in results) {
                for (log in r.combats) log.played.forEach { (code, n) ->
                    if (r.scenario.tag == "j4techs") techPlayed.merge(code, n, Int::plus)
                    else baseKitPlayed.merge(code, n, Int::plus)
                }
            }
            lines += results.map { r ->
                val tag = if (provas) "/provas" else ""
                val ev = if (provas) " ev=" + eventsSha(r) else ""
                "${r.seed} ${r.scenario.label}$tag ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest}$ev"
            }
        }
        val expectedBase = HeroId.entries.flatMap { CollectionCatalogue.baseAbilities(it, j4) }.map { it.code }
        val missingBase = expectedBase.filter { (baseKitPlayed[it] ?: 0) == 0 }
        assertTrue("cartas do kit base J.4 nunca jogadas nas jornadas: $missingBase", missingBase.isEmpty())
        val expectedTechs = listOf(
            CardAbilityId.GATILHO_CONTINUO, CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardAbilityId.DESPERTAR_RUBRO,
            CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.TROCA_EQUIVALENTE, CardAbilityId.GUARDIAO_RUBI
        ).map { it.code }
        val missingTech = expectedTechs.filter { (techPlayed[it] ?: 0) == 0 }
        assertTrue("técnicas do cenário j4techs nunca jogadas: $missingTech", missingTech.isEmpty())
        GoldenDigestFiles.checkOrWrite("journey-5.0-J.4.txt", lines, WRITE_ENV)
    }

    @Test
    fun botUtilityJ4BehaviourIsPinned() {
        val seeds = System.getenv("J4_DIGEST_BOT_SEEDS")?.toInt() ?: if (writing) BOT_SEEDS_FILE else BOT_SEEDS_DEFAULT
        val name = "bot-5.0-J.4.txt"
        val lines = mutableListOf<String>()
        for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            val a = MessageDigest.getInstance("SHA-256").also { runBotAdventure(j4, seed, route, camp, it) }.digest()
            val b = MessageDigest.getInstance("SHA-256").also { runBotAdventure(j4, seed, route, camp, it) }.digest()
            assertEquals("determinismo J.4 bot seed $seed $route $camp", a.toList(), b.toList())
            lines += "$seed $route $camp " + a.joinToString("") { "%02x".format(it) }
        }
        if (writing && seeds == BOT_SEEDS_FILE) {
            GoldenDigestFiles.checkOrWrite(name, lines, WRITE_ENV)
            return
        }
        File("build/reports/pt2").apply { mkdirs() }.resolve(name).writeText(lines.joinToString("\n"))
        val golden = File(GoldenDigestFiles.srcDigestDir(), name)
        check(golden.isFile) { "golden ausente: digests/$name (grave de propósito com $WRITE_ENV=1)" }
        val expected = golden.readLines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }
        assertEquals("o golden bot-5.0-J.4 tem as $BOT_SEEDS_FILE sementes", BOT_SEEDS_FILE * 4, expected.size)
        assertEquals("digests comportamentais do bot bridge-8 5.0-J.4", expected.take(lines.size), lines)
    }

    private fun eventsSha(r: JourneyPlaytestHarness.JourneyResult): String =
        MessageDigest.getInstance("SHA-256").digest(r.combats.joinToString("\n") { it.eventsSha }.toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun botTurn(config: RulesetConfig, state: CombatState, id: String): TurnResolutionResult {
        val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        return GameEngine.resolveTurn(
            public,
            BotPolicies.plan(BotPolicyId.UTILITY_8, public, HeroId.RHEN, config = config),
            BotPolicies.plan(BotPolicyId.UTILITY_8, public, HeroId.ILSA, config = config),
            id,
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA),
            config = config
        )
    }

    private fun runBotAdventure(config: RulesetConfig, seed: Long, route: String, camp: String, md: MessageDigest) {
        var adv = AdventureEngine.createNewAdventure("dg4", "dg4", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        for (fight in listOf("enc", "kael")) {
            var combat = adv.activeCombat!!
            var n = 0
            while (combat.phase == CombatPhase.PLANNING && n < 60) {
                val result = botTurn(config, combat, "${fight}_${n++}")
                md.update(result.events.joinToString("|").toByteArray())
                combat = result.nextState
            }
            md.update("$fight:${combat.phase}:${combat.turnNumber}:${combat.rhen.hp}:${combat.ilsa.hp}".toByteArray())
            if (combat.phase != CombatPhase.VICTORY) return
            adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = combat), "win_$fight", config)
            if (fight == "enc") {
                adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
                adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
            }
        }
        md.update("${adv.rhenHp}/${adv.ilsaHp}/${adv.bridgeBonusDamageFixed}".toByteArray())
    }

    private companion object {
        const val WRITE_ENV = "J4_DIGEST_WRITE"
        const val DUO_SEEDS = 200
        const val JOURNEY_SEEDS = 50
        const val BOT_SEEDS_FILE = 200
        const val BOT_SEEDS_DEFAULT = 25
    }
}
