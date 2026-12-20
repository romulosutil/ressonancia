package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BreakCoordinationCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DuoBreakFixtures
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/** 5.0-J.5 (docs/quebra-em-dupla-5.0-J.5.md §7): a `bridge-9-quebra` e o congelamento da `bridge-8-utilidade`. */
class UtilityBreakTest {
    private val f = DuoBreakFixtures

    private companion object {
        const val FROZEN_J4 = "0aad9d7c894252f7807ff1b812b9d801bcc7acfb8e2c53115753b1efcadba00e"
        const val FROZEN_J5 = "ae40dfaa45a5c26816948d266234090d7c31a24841f48e0dab1c0e6c816e1d81"
        /** Todo conjunto de sinais com até 2, mais o plano sem sinal. */
        val signalSets: List<List<PingType>> = listOf(emptyList<PingType>()) + PingType.entries.map { listOf(it) } +
            PingType.entries.flatMap { a -> PingType.entries.filter { it.ordinal > a.ordinal }.map { b -> listOf(a, b) } }

        /** Os estados de decisão das 6 lutas de Solvarra no 5.0-J.5, jogadas por dois bots bridge-8 com os decks-base, 2 sementes cada. */
        val j5States: List<CombatState> by lazy {
            val levels = linkedMapOf("vila" to 1, "rastros" to 1, "caravana" to 2, "ravinas" to 4, "sentinela" to 4, "kael" to 5)
            val out = mutableListOf<CombatState>()
            for ((key, level) in levels) for (seed in 1L..2L) {
                val rhenMax = 80 + (level - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
                val ilsaMax = 60 + (level - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
                val mods = JourneyBalance.modifiersFor(level, emptyList(), rhenMax, ilsaMax)
                var s = GameEngine.setupCombat("ub_${key}_$seed", "a1", seed, DuoBreakFixtures.encounter(key), bossOpeningCharge = 1,
                    config = JourneyBalance.deriveConfig(RulesetCatalogue.rulesetJ5, mods)).copy(modifiers = mods)
                var n = 0
                while (s.phase == CombatPhase.PLANNING && n < 30) {
                    val public = s.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                    out += public
                    s = GameEngine.resolveTurn(public, BotPolicies.plan(BotPolicyId.UTILITY_8, public, HeroId.RHEN),
                        BotPolicies.plan(BotPolicyId.UTILITY_8, public, HeroId.ILSA), "ub_${n++}", HeroId.entries.toSet()).nextState
                }
            }
            out
        }
        val j4States: List<CombatState> by lazy { utilityAdventureStates(2, RulesetCatalogue.rulesetJ4) }
    }

    private fun CombatState.signalled(bot: HeroId, vararg pings: PingType): CombatState =
        updatePlan(bot.partner()) { HeroTurnPlan(bot.partner(), pings = pings.toList(), isConfirmed = true) }

    private fun eachBot(states: List<CombatState>, block: (CombatState, HeroId) -> Unit) {
        for (s in states) for (bot in HeroId.entries) if (!s.hero(bot).isFallen) block(s, bot)
    }

    /** SHA-256 dos planos da bridge-8 com cada conjunto de sinais do parceiro, inclusive o "Quebrar". */
    private fun bridge8Digest(states: List<CombatState>): String {
        val md = MessageDigest.getInstance("SHA-256")
        eachBot(states) { s, bot ->
            for (pings in listOf(emptyList(), listOf(PingType.ATTACK), listOf(PingType.DEFEND, PingType.BRIDGE), listOf(PingType.BREAK), listOf(PingType.BREAK, PingType.ATTACK)))
                md.update(BotPolicies.plan(BotPolicyId.UTILITY_8, s.signalled(bot, *pings.toTypedArray()), bot).toString().toByteArray())
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Valores gravados com o código de antes da bridge-9: a bridge-8 planeja igual em qualquer ruleset, com qualquer sinal. */
    @Test
    fun bridge8UnchangedInJ4() {
        assertTrue(j4States.size > 20 && j5States.size > 40)
        assertEquals("5.0-J.4 / 5.0-J.5", FROZEN_J4 + " / " + FROZEN_J5, bridge8Digest(j4States) + " / " + bridge8Digest(j5States))
    }

    private fun plan9(s: CombatState, bot: HeroId): HeroTurnPlan = BotPolicies.plan(BotPolicyId.UTILITY_9, s, bot)

    /** Os acertos que [plan] faz no inimigo carregado, contados pela regra do motor, uma ação de cada vez. */
    private fun hitsOnCharged(state: CombatState, plan: HeroTurnPlan): Int {
        val id = DuoBreakRules.chargedEnemy(state)!!.instanceId
        var s = state
        plan.freeMove?.let { s = GameEngine.simulateOwnActionWithEventsForBot(s, plan.heroId, "M", it, RulesetCatalogue.configFor(state)).state }
        plan.paidActions.forEachIndexed { i, a ->
            if (a.verb != ActionVerb.PASS) s = GameEngine.simulateOwnActionWithEventsForBot(s, plan.heroId, "${i + 1}", a, RulesetCatalogue.configFor(state)).state
        }
        return DuoBreakRules.progress(s, id)!!.byHero.getValue(plan.heroId)
    }

    private fun CombatState.withHand(hero: HeroId, vararg cards: HandStack): CombatState = updateHero(hero) { it.copy(hand = cards.toList()) }

    /** Golpe carregado de Quebra N num inimigo com Guarda de sobra: bater nele não rende nada ao bot, a não ser a quebra. */
    private fun walled(n: Int): CombatState = with(f) {
        val s = when (n) {
            2 -> calling(1)
            3 -> calling(2, encounter("caravana"))
            // Kael é o único alvo: com Rhen ferido (mas sem cair), o que disputa a ação com o golpe é a Postura.
            else -> special(EnemyKind.KAEL, 5).updateHero(HeroId.RHEN) { it.copy(hp = 40, maxHp = 112) }
        }
        val charged = DuoBreakRules.chargedEnemy(s)!!.instanceId
        assertEquals(n, DuoBreakRules.progress(s, charged)!!.threshold)
        s.copy(enemies = s.enemies.map { if (it.instanceId == charged) it.copy(guard = 5000) else it.copy(hp = 900, maxHp = 900) })
            .withHand(HeroId.RHEN, forja(), stack(HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA), stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER),
                stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO))
    }

    @Test
    fun signalMakesBotReserveHalfRoundedUp() {
        for ((n, half) in listOf(2 to 1, 3 to 2, 5 to 3)) {
            val s = walled(n)
            val alone = hitsOnCharged(s, plan9(s.signalled(HeroId.RHEN), HeroId.RHEN))
            val called = s.signalled(HeroId.RHEN, PingType.BREAK)
            assertEquals("Quebra $n, com o sinal", half, hitsOnCharged(s, plan9(called, HeroId.RHEN)))
            assertTrue("Quebra $n, sem o sinal: $alone", alone < half)
            assertEquals("a bridge-8 não conhece o sinal", alone, hitsOnCharged(s, BotPolicies.plan(BotPolicyId.UTILITY_8, called, HeroId.RHEN)))
        }
    }

    @Test
    fun botFallsGateBeatsBreak() = with(f) {
        val veu = stack(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO)
        val needle = agulha()
        val base = calling(1).let { s -> s.copy(enemies = s.enemies.map { if (it.kind == EnemyKind.ECO_LOBO) it.copy(hp = 0) else it.copy(guard = 5000) }) }
            .withHand(HeroId.ILSA, needle, veu).signalled(HeroId.ILSA, PingType.BREAK)
        val oneSlot = RulesetCatalogue.configFor(base).copy(paidActionsPerTurn = 1)
        fun first(hp: Int) = BotPolicies.plan(BotPolicyId.UTILITY_9, base.updateHero(HeroId.ILSA) { it.copy(hp = hp) }, HeroId.ILSA, config = oneSlot)
            .paidActions.first().originPhysicalCardId
        assertEquals("sem risco, cumpre a sua metade", needle.primaryPhysicalId, first(4000))
        assertEquals("a Ilsa cairia: defende em vez de quebrar", veu.primaryPhysicalId, first(12))
    }

    @Test
    fun botWithoutDamageCardsStillPlansLegally() = with(f) {
        val posture = stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO)
        for (hand in listOf(emptyList(), listOf(posture))) {
            val s = calling(2, encounter("caravana")).withHand(HeroId.RHEN, *hand.toTypedArray()).signalled(HeroId.RHEN, PingType.BREAK)
            val plan = plan9(s, HeroId.RHEN)
            assertTrue(GameEngine.validatePlan(s, plan).isValid)
            assertEquals(0, hitsOnCharged(s, plan))
        }
        eachBot(j5States) { s, bot ->
            val v = GameEngine.validatePlan(s, plan9(s.signalled(bot, PingType.BREAK), bot))
            assertTrue("${s.combatId} T${s.turnNumber} $bot: ${v.messagePt}", v.isValid)
        }
    }

    @Test
    fun botNeverSendsBreak() = eachBot(j5States) { s, bot ->
        for (pings in signalSets) {
            val plan = plan9(s.signalled(bot, *pings.toTypedArray()), bot)
            assertFalse(PingType.BREAK in plan.pings)
            assertEquals("bridge-9-quebra", plan.botPolicyVersion)
        }
    }

    /** Sem "Quebrar" nem "Atacar" o plano é o da bridge-8; fora do 5.0-J.5, com qualquer sinal. */
    @Test
    fun withoutSignalsPlanEqualsBridge8() {
        fun same(s: CombatState, bot: HeroId) = assertEquals("${s.combatId} T${s.turnNumber} $bot",
            BotPolicies.plan(BotPolicyId.UTILITY_8, s, bot).copy(botPolicyVersion = null), plan9(s, bot).copy(botPolicyVersion = null))
        val quiet = signalSets.filter { PingType.BREAK !in it && PingType.ATTACK !in it }
        eachBot(j5States) { s, bot -> for (pings in quiet) same(s.signalled(bot, *pings.toTypedArray()), bot) }
        eachBot(j4States) { s, bot -> for (pings in signalSets) same(s.signalled(bot, *pings.toTypedArray()), bot) }
    }

    /** Com "Atacar", a quebra entra só na utilidade: peso × acertos próprios até a metade; nenhum plano avaliado muda de classe. */
    @Test
    fun attackSignalOnlyAddsTheBreakWeight() {
        val s = walled(3).signalled(HeroId.RHEN, PingType.ATTACK)
        val config = RulesetCatalogue.configFor(s)
        val public = s.publicPartnerStateFor(HeroId.RHEN)
        val old = UtilityBotPlanner.planDetailed(s, HeroId.RHEN, public, config).evaluated.associateBy { it.paidActions }
        val new = UtilityBotPlanner.planDetailed(s, HeroId.RHEN, public, config, UtilityBotPlanner.Variant.BRIDGE_9)
        val shared = new.evaluated.filter { it.paidActions in old }
        assertTrue(shared.size > 5)
        for (p in shared) {
            val hits = hitsOnCharged(s, HeroTurnPlan(HeroId.RHEN, freeMove = new.plan.freeMove, paidActions = p.paidActions))
            val bonus = BreakCoordinationCatalogue.BREAK_WEIGHT * BotUtilityCatalogue.SCALE * minOf(hits, 2) / 2
            assertEquals(p.paidActions.toString(), old.getValue(p.paidActions).utility + bonus, p.utility)
            assertEquals(0, p.breakShortfall)
        }
        assertTrue(new.traces.all { it.policyVersion == "bridge-9-quebra" })
    }

    /** Mesmo estado, mesmo plano; e o plano secreto do parceiro não muda nada. */
    @Test
    fun sameStateSamePlan() = eachBot(j5States) { s, bot ->
        val called = s.signalled(bot, PingType.BREAK, PingType.ATTACK)
        val plan = plan9(called, bot)
        assertEquals(plan, plan9(called, bot))
        val secret = called.updatePlan(bot.partner()) {
            it.copy(paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(s.enemies.first().instanceId))))
        }
        assertEquals("o plano secreto vazou", plan, plan9(secret, bot))
        assertEquals(plan, BotPolicies.planWithTrace(BotPolicyId.UTILITY_9, called, bot).plan)
    }

    @Test
    fun soloDefaultForPicksByRuleset() {
        for (config in RulesetCatalogue.supportedRulesets.values) assertEquals(config.rulesetVersion, BotPolicies.SOLO_DEFAULT, BotPolicies.soloDefaultFor(config))
        assertEquals(BotPolicyId.UTILITY_8, BotPolicies.soloDefaultFor(RulesetCatalogue.rulesetJ4))
        assertEquals(BotPolicyId.UTILITY_9, BotPolicies.soloDefaultFor(RulesetCatalogue.rulesetJ5))
        assertEquals(BotPolicyId.UTILITY_9, BotPolicies.soloDefaultFor(RulesetCatalogue.configFor(f.calling(2))))
        assertEquals(BotPolicyId.UTILITY_9, BotPolicyId.fromVersion("bridge-9-quebra"))
    }
}
