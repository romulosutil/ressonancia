package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * Bot+bot adventures (both routes and campfires) digested event by event. The digest must not change
 * when numbers move into the central catalogue or when assistance/report code changes; it pins the
 * confirmed rules (damage, intentions, Brasa, campfire) used by the shipped bot.
 * Env BOT_DIGEST_SEEDS (default 12) widens the run; build/reports/pt2/bot-digest.txt keeps the result.
 * Pinned to 5.0-T.1 and compared with the digests the 0.2.3 code produced (resources/digests), so a T.1
 * adventure keeps resolving exactly as before 5.0-T.2 existed.
 */
class BotAdventureDigestProbeTest {
    private val config = RulesetCatalogue.rulesetT1

    private fun turn(state: CombatState, id: String): TurnResolutionResult {
        val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        return GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = config),
            BotPlanner.plan(public, HeroId.ILSA, config = config), id,
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
    }

    private fun runAdventure(seed: Long, route: String, camp: String, md: MessageDigest) {
        var adv = AdventureEngine.createNewAdventure("dg", "dg", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        for (fight in listOf("enc", "kael")) {
            var combat = adv.activeCombat!!
            var n = 0
            while (combat.phase == CombatPhase.PLANNING && n < 60) {
                val result = turn(combat, "${fight}_${n++}")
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
    fun botAdventuresAreDeterministicAndDigestible() {
        val seeds = (System.getenv("BOT_DIGEST_SEEDS") ?: "12").toInt()
        val lines = mutableListOf<String>()
        for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            val a = MessageDigest.getInstance("SHA-256").also { runAdventure(seed, route, camp, it) }.digest()
            val b = MessageDigest.getInstance("SHA-256").also { runAdventure(seed, route, camp, it) }.digest()
            assertEquals("determinismo seed $seed $route $camp", a.toList(), b.toList())
            lines += "$seed $route $camp " + a.joinToString("") { "%02x".format(it) }
        }
        File("build/reports/pt2").apply { mkdirs() }.resolve("bot-digest-$seeds.txt").writeText(lines.joinToString("\n"))
        val reference = javaClass.getResourceAsStream("/digests/bot-5.0-T.1-seeds-1-200.txt")!!.bufferedReader().readLines()
            .map { it.trimEnd('\r') }.filter { it.isNotBlank() }
        assertEquals("digests T.1 do bot", reference.take(lines.size), lines)
    }
}
