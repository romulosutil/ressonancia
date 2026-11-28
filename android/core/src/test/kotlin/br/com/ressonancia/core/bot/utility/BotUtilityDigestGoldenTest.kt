package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.GoldenDigestFiles
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * 0.6.0 Etapa 8 (B8.11): os goldens da política nova `bridge-8-utilidade`, arquivos novos (os 13 de antes não são tocados). Política de
 * [GoldenDigestFiles]: gravados só com BOT_UTILITY_DIGEST_WRITE=1, conferidos sem a variável.
 *
 * (a) `behavior-bot-utility-5.0-T.2-seeds-1-200.txt`: o mesmo cenário e a mesma chave de linha do `behavior-bot-5.0-T.2`
 *     ([br.com.ressonancia.core.playtest.BehaviorDigestGoldenTest]), com os dois bots no bridge-8. Como lá, o arquivo tem as 200 sementes
 *     e o teste confere as primeiras [BOT_SEEDS_DEFAULT] (BOT_UTILITY_DIGEST_SEEDS muda; a gravação usa 200).
 * (b) o mesmo conjunto do golden de Voltéria (`journey-volteria-5.0-J.2`: três Crônicas × solo e dupla × sem e com Provas) com
 *     `Profile.BOT_UTILITY`, inclusive o empréstimo pós-luta da B8.9. Subconjunto declarado pela regra de tempo da B8.11: ver [VOLTERIA_SEEDS].
 */
class BotUtilityDigestGoldenTest {
    private val writing = System.getenv(WRITE_ENV) == "1"

    // ---------------------------------------------------------------- (a) solo T.2 with both bots on the bridge-8
    private fun botTurn(config: RulesetConfig, state: CombatState, id: String): TurnResolutionResult {
        val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        return GameEngine.resolveTurn(public, BotPolicies.plan(BotPolicyId.UTILITY_8, public, HeroId.RHEN, config = config),
            BotPolicies.plan(BotPolicyId.UTILITY_8, public, HeroId.ILSA, config = config), id,
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
    }

    private fun runBotAdventure(config: RulesetConfig, seed: Long, route: String, camp: String, md: MessageDigest) {
        var adv = AdventureEngine.createNewAdventure("dg", "dg", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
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

    @Test
    fun soloBotUtilityT2BehaviourIsPinned() {
        val ruleset = RulesetCatalogue.rulesetT2
        val seeds = System.getenv("BOT_UTILITY_DIGEST_SEEDS")?.toInt() ?: if (writing) BOT_SEEDS_FILE else BOT_SEEDS_DEFAULT
        val name = "behavior-bot-utility-${ruleset.rulesetVersion}-seeds-1-$BOT_SEEDS_FILE.txt"
        val lines = mutableListOf<String>()
        for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            val a = MessageDigest.getInstance("SHA-256").also { runBotAdventure(ruleset, seed, route, camp, it) }.digest()
            val b = MessageDigest.getInstance("SHA-256").also { runBotAdventure(ruleset, seed, route, camp, it) }.digest()
            assertEquals("determinismo seed $seed $route $camp", a.toList(), b.toList())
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
        assertEquals("o golden (a) tem as $BOT_SEEDS_FILE sementes", BOT_SEEDS_FILE * 4, expected.size)
        assertEquals("digests comportamentais do bot bridge-8 ${ruleset.rulesetVersion}", expected.take(lines.size), lines)
    }

    // ---------------------------------------------------------------- (b) Voltéria journeys with BOT_UTILITY (B8.9 loans included)
    private val chronicles = volteriaGoldenChronicles()
    private val chronicleByTag = chronicles.toMap()

    private val scenarios: List<Scenario> = chronicles.flatMap { (tag, _) ->
        listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO).map { mode ->
            Scenario(Profile.BOT_UTILITY to Profile.BOT_UTILITY, mode, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = tag)
        }
    }

    private fun runAll(provas: Boolean): List<JourneyPlaytestHarness.JourneyResult> {
        val results = JourneyPlaytestHarness.run(
            scenarios = scenarios,
            seeds = VOLTERIA_SEEDS,
            seedStart = 1L,
            threads = Runtime.getRuntime().availableProcessors(),
            provas = provas,
            config = RulesetCatalogue.localJourneyRuleset,
            definition = JourneyCatalogue.volteria,
            chronicleOf = { chronicleByTag.getValue(it.tag) }
        )
        val violations = results.flatMap { it.violations }
        assertTrue("violações em Voltéria com o bridge-8 (provas=$provas): ${violations.take(5)}", violations.isEmpty())
        assertTrue(results.all { it.finalAdventure.journey!!.definitionId == JourneyCatalogue.VOLTERIA_ID })
        return results
    }

    private fun eventsSha(r: JourneyPlaytestHarness.JourneyResult): String =
        MessageDigest.getInstance("SHA-256").digest(r.combats.joinToString("\n") { it.eventsSha }.toByteArray())
            .joinToString("") { "%02x".format(it) }

    @Test
    fun volteriaJourneyWithUtilityBotMatchesGoldenDigests() {
        val lines = mutableListOf<String>()
        for (provas in listOf(false, true)) {
            val results = runAll(provas)
            assertTrue("nenhuma jornada de Voltéria concluída com o bridge-8 (provas=$provas)", results.any { it.completed })
            lines += results.map { r ->
                "${r.seed} ${r.scenario.label}${if (provas) "/provas" else ""} ${if (r.completed) "COMPLETED" else "FAILED"} ${r.digest}" +
                    if (provas) " ev=${eventsSha(r)}" else ""
            }
        }
        GoldenDigestFiles.checkOrWrite("journey-volteria-utility-5.0-J.2-seeds-1-$VOLTERIA_SEEDS.txt", lines, WRITE_ENV)
    }

    companion object {
        const val WRITE_ENV = "BOT_UTILITY_DIGEST_WRITE"
        const val BOT_SEEDS_FILE = 200
        const val BOT_SEEDS_DEFAULT = 25
        /** Sementes do golden (b); ver o relatório da etapa (regra dos 50% da B8.11). */
        const val VOLTERIA_SEEDS = 50
    }
}
