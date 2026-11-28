package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * 0.6.0 Etapa 8: legalidade do `bridge-8-utilidade`. Em todos os estados de decisão das sementes do `behavior-bot-utility` e das 600
 * jornadas de Voltéria com `Profile.BOT_UTILITY`, o plano passa por [GameEngine.validatePlan] (as mesmas regras do app, do servidor e da
 * prévia), tem as ações pagas do ruleset e grava a versão; nenhuma luta trava (limite de turnos do harness). Uma mão sem Ataque, ou sem
 * nada jogável, sai com um plano legal (INICIO :186).
 */
class UtilityLegalityTest {

    private fun checkPlan(state: CombatState, bot: HeroId, where: String) {
        val config = RulesetCatalogue.configFor(state)
        val plan = UtilityBotPlanner.plan(state, bot, config = config)
        val v = GameEngine.validatePlan(state, plan, config)
        assertTrue("plano ilegal ($where T${state.turnNumber} ${bot.name}): ${v.messagePt} ${plan.describe()}", v.isValid)
        assertEquals(config.paidActionsPerTurn, plan.paidActions.size)
        assertEquals(UtilityBotPlanner.POLICY_VERSION, plan.botPolicyVersion)
        assertTrue(plan.isConfirmed)
    }

    @Test
    fun everyPlanOfTheBehaviorBotUtilitySeedsIsLegal() {
        val states = utilityAdventureStates(BotUtilityDigestGoldenTest.BOT_SEEDS_DEFAULT.toLong())
        for (s in states) for (bot in HeroId.entries) if (!s.hero(bot).isFallen) checkPlan(s, bot, s.combatId)
        println("LEGAL behavior-bot-utility: ${states.size} estados")
        assertTrue(states.size > 300)
    }

    @Test
    fun everyPlanOfTheVolteriaJourneysIsLegalAndNoFightStalls() {
        val chronicles = volteriaGoldenChronicles().toMap()
        val scenarios = chronicles.keys.flatMap { tag ->
            listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO).map { Scenario(Profile.BOT_UTILITY to Profile.BOT_UTILITY, it, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = tag) }
        }
        val checked = AtomicInteger()
        val illegal = java.util.concurrent.ConcurrentLinkedQueue<String>()
        var journeys = 0
        for (provas in listOf(false, true)) {
            val results = JourneyPlaytestHarness.run(
                scenarios = scenarios, seeds = BotUtilityDigestGoldenTest.VOLTERIA_SEEDS, seedStart = 1L,
                threads = Runtime.getRuntime().availableProcessors(), provas = provas, config = RulesetCatalogue.localJourneyRuleset,
                definition = JourneyCatalogue.volteria, chronicleOf = { chronicles.getValue(it.tag) },
                onTurn = { before, _ ->
                    val public = before.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                    for (bot in HeroId.entries) {
                        if (public.hero(bot).isFallen) continue
                        val config = RulesetCatalogue.configFor(public)
                        val plan = UtilityBotPlanner.plan(public, bot, config = config)
                        val v = GameEngine.validatePlan(public, plan, config)
                        if (!v.isValid) illegal += "${public.combatId} T${public.turnNumber} ${bot.name}: ${v.messagePt}"
                        checked.incrementAndGet()
                    }
                }
            )
            journeys += results.size
            val stalls = results.flatMap { it.violations }.filter { "limite de turnos" in it || "passos demais" in it }
            assertEquals("lutas travadas (provas=$provas)", emptyList<String>(), stalls)
            assertEquals("violações (provas=$provas)", emptyList<String>(), results.flatMap { it.violations }.take(5))
        }
        println("LEGAL jornadas de Voltéria: $journeys jornadas, ${checked.get()} planos conferidos")
        assertEquals(600, journeys)
        assertEquals("planos ilegais", emptyList<String>(), illegal.toList().take(5))
    }

    @Test
    fun handWithoutAttackOrWithoutAnythingPlayableLeavesALegalPlan() {
        val s = UtilityScene()
        val noAttack = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)),
            ilsaHand = listOf(s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE), s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 40, intention = s.hit(HeroId.ILSA, 8)))
        )
        for (bot in HeroId.entries) checkPlan(noAttack, bot, "sem Ataque")
        val inTransit = noAttack.updateHero(HeroId.RHEN) { h -> h.copy(hand = h.hand.map { it.copy(inTransit = true) }) }
        checkPlan(inTransit, HeroId.RHEN, "nada jogável")
        val plan = UtilityBotPlanner.plan(inTransit, HeroId.RHEN)
        assertTrue("só passar", plan.paidActions.all { it.verb == ActionVerb.PASS })
        val empty = noAttack.updateHero(HeroId.RHEN) { it.copy(hand = emptyList()) }
        checkPlan(empty, HeroId.RHEN, "mão vazia")
    }
}
