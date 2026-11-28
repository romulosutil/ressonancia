package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * Behavioural golden digests (A5-07): confirmed events, HP and turn counters only, so a rule regression is
 * told apart from a serialization-format change (the state-JSON digests live in RulesetDigestRegressionTest).
 * References in resources/digests/behavior-*.txt were recorded from the code as it stood before the
 * 0.2.5 core refactors. Env BEHAVIOR_DIGEST_WRITE=1 rewrites build/reports/pt2/behavior-*.txt without
 * comparing (copy them to resources only for an intentional rule change). Env BEHAVIOR_DIGEST_SEEDS
 * narrows/widens the solo-bot run (default 200 for duo, 25 for the bot).
 */
class BehaviorDigestGoldenTest {
    private val write = System.getenv("BEHAVIOR_DIGEST_WRITE") == "1"

    private fun reference(name: String): List<String> =
        javaClass.getResourceAsStream("/digests/$name")!!.bufferedReader().readLines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }

    private fun report(name: String, lines: List<String>) {
        File("build/reports/pt2").apply { mkdirs() }.resolve(name).writeText(lines.joinToString("\n"))
    }

    private fun duoLines(ruleset: RulesetConfig): List<String> {
        val stats = PlaytestStats()
        val lines = (0 until 200).map { i ->
            val r = DuoPlaytestRun(pt2RunConfig(1L, i), stats, ruleset).run()
            "${r.config.seed} ${r.outcome} ${r.turns} ${r.behaviorDigest}"
        }
        assertTrue("violações ${ruleset.rulesetVersion}: ${stats.violations.take(3)}", stats.violations.isEmpty())
        return lines
    }

    private fun checkDuo(ruleset: RulesetConfig) {
        val name = "behavior-duo-${ruleset.rulesetVersion}-seeds-1-200.txt"
        val actual = duoLines(ruleset)
        report(name, actual)
        if (write) return
        val expected = reference(name)
        assertEquals(200, expected.size)
        val diverging = expected.indices.filter { expected[it] != actual[it] }
        assertTrue("${ruleset.rulesetVersion} duo: ${diverging.size} digests comportamentais divergem; 1ª: ${diverging.firstOrNull()?.let { "${expected[it]} -> ${actual[it]}" }}",
            diverging.isEmpty())
    }

    // ---------------------------------------------------------------- solo with the shipped bot
    private fun botTurn(config: RulesetConfig, state: CombatState, id: String): TurnResolutionResult {
        val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        return GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = config),
            BotPlanner.plan(public, HeroId.ILSA, config = config), id,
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

    private fun checkBot(ruleset: RulesetConfig) {
        val seeds = (System.getenv("BEHAVIOR_DIGEST_SEEDS") ?: "25").toInt()
        val name = "behavior-bot-${ruleset.rulesetVersion}-seeds-1-200.txt"
        val lines = mutableListOf<String>()
        for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            val a = MessageDigest.getInstance("SHA-256").also { runBotAdventure(ruleset, seed, route, camp, it) }.digest()
            val b = MessageDigest.getInstance("SHA-256").also { runBotAdventure(ruleset, seed, route, camp, it) }.digest()
            assertEquals("determinismo seed $seed $route $camp", a.toList(), b.toList())
            lines += "$seed $route $camp " + a.joinToString("") { "%02x".format(it) }
        }
        report(name, lines)
        if (write) return
        assertEquals("digests comportamentais do bot ${ruleset.rulesetVersion}", reference(name).take(lines.size), lines)
    }

    @Test fun duoT1BehaviourIsPinned() = checkDuo(RulesetCatalogue.rulesetT1)
    @Test fun duoT2BehaviourIsPinned() = checkDuo(RulesetCatalogue.rulesetT2)
    @Test fun soloBotT2BehaviourIsPinned() = checkBot(RulesetCatalogue.rulesetT2)
}
