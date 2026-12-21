package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.DuoBreakMeasure
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.availableIn
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lote 2, MOB-2: a política `bridge-10-anuncia` ([UtilityBotPlanner.Variant.BRIDGE_10], [BotPolicyId.UTILITY_10]).
 *
 * - O anúncio é determinístico e só lê informação permitida: o mesmo com outro RNG, outra ordem do monte, outros nomes ocultos na mão do
 *   parceiro, e com qualquer coisa nos dois planos do estado (o sinal, o pedido e as ações secretas do humano vêm depois).
 * - O plano da bridge-10 carrega o anúncio; com o parceiro calado, cumpre o anúncio em todo estado.
 * - Com anúncio vazio, a busca da bridge-10 é a da bridge-9, plano a plano: a camada nova é inerte. A bridge-8 e a bridge-9 nunca têm a
 *   camada (os goldens e a linha travada da sonda provam o resto, byte a byte).
 */
class UtilityAnnounceTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    /** Estados de lutas `bot+bot` do J.4 e do J.5 (as da sonda) mais as aventuras T.2 e as lutas J.2 dos outros testes do bot. */
    private val states: List<CombatState> by lazy {
        val out = mutableListOf<CombatState>()
        for (key in listOf("vila", "caravana", "kael")) for (seed in 1L..2L) {
            DuoBreakMeasure.play(DuoBreakMeasure.fights.first { it.key == key }, Profile.BOT_UTILITY to Profile.BOT_UTILITY, seed, DuoBreakMeasure.j4, out)
        }
        for (seed in 1L..2L) DuoBreakMeasure.play(DuoBreakMeasure.fights.first { it.key == "caravana" }, Profile.BOT_UTILITY to Profile.BOT_UTILITY, seed, DuoBreakMeasure.j5, out)
        out + utilityAdventureStates(2) + volteriaUtilityStates(4)
    }

    private fun standing(): List<Pair<CombatState, HeroId>> =
        states.flatMap { s -> HeroId.entries.filter { !s.hero(it).isFallen && s.enemies.any { e -> e.isAlive } }.map { s to it } }

    // ---- variantes de informação oculta (as mesmas da regra de ouro 2, UtilityInformationTest)

    private fun withRng(s: CombatState) = s.copy(rng = s.rng.copy(currentState = s.rng.currentState xor 0x5DEECE66DL, stepCount = s.rng.stepCount + 7))

    private fun withDrawOrder(s: CombatState) = s.copy(
        rhen = s.rhen.copy(drawPile = s.rhen.drawPile.reversed()),
        ilsa = s.ilsa.copy(drawPile = s.ilsa.drawPile.reversed())
    )

    private val sameTypeSwap: Map<CardAbilityId, CardAbilityId> by lazy {
        val config = RulesetCatalogue.localJourneyRuleset
        CardAbilityId.entries.mapNotNull { a -> RulesetCatalogue.cardDefinitionOrNull(a)?.let { a to RulesetCatalogue.cardDefinition(a, config).cardType } }
            .groupBy({ it.second }, { it.first })
            .values.filter { it.size > 1 }.flatMap { group -> group.mapIndexed { i, a -> a to group[(i + 1) % group.size] } }.toMap()
    }

    private fun withHiddenNamesSwapped(s: CombatState, bot: HeroId): CombatState = s.updateHero(bot.partner()) { h ->
        h.copy(hand = h.hand.map { stack ->
            val other = sameTypeSwap[stack.abilityId] ?: return@map stack
            stack.copy(abilityId = other, members = stack.members.map { it.copy(abilityId = other) })
        })
    }

    /** O humano já planejou: ações secretas, sinais e pedido de promoção públicos, plano confirmado. E lixo no plano do próprio bot. */
    private fun withBothPlansFilled(s: CombatState, bot: HeroId): CombatState {
        val human = bot.partner()
        val hand = s.hero(human).hand
        val secret = hand.firstOrNull { !it.inTransit }?.let { PlannedAction(ActionVerb.PLAY, it.primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies.first().instanceId)) }
            ?: PlannedAction.pass()
        val request = s.hero(bot).hand.firstOrNull()?.let { PromotionRequest(2, listOf(it.primaryPhysicalId)) }
        return s.updatePlan(human) {
            HeroTurnPlan(human, paidActions = listOf(secret, PlannedAction.pass(), secret), pings = listOf(PingType.ULTIMATE_READY, PingType.BRIDGE),
                promotionRequest = request, isConfirmed = true)
        }.updatePlan(bot) { HeroTurnPlan(bot, pings = listOf(PingType.DEFEND), botPolicyVersion = "outra") }
    }

    @Test
    fun announcementIsDeterministicBoundedAndAllowed() {
        var n = 0
        var nonEmpty = 0
        val seen = sortedMapOf<String, Int>()
        for ((state, bot) in standing()) {
            val config = RulesetCatalogue.configFor(state)
            val a = UtilityBotPlanner.announce(state, bot, config)
            assertEquals("duas execuções", a, UtilityBotPlanner.announce(state, bot, config))
            val reloaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), state))
            assertEquals("ida e volta em JSON", a, UtilityBotPlanner.announce(reloaded, bot, RulesetCatalogue.configFor(reloaded)))
            assertTrue("no máximo ${BotUtilityCatalogue.MAX_PINGS}", a.size <= BotUtilityCatalogue.MAX_PINGS)
            assertEquals("sem repetição", a.distinct(), a)
            assertTrue("só sinais do ruleset", PingType.availableIn(config).containsAll(a))
            assertEquals("na ordem de prioridade", UtilityCoordination.PING_PRIORITY.filter { it in a }, a)
            assertTrue("o bot nunca anuncia Quebrar", PingType.BREAK !in a)
            if (a.isNotEmpty()) nonEmpty++
            seen.merge(a.joinToString("+").ifEmpty { "(nada)" }, 1, Int::plus)
            n++
        }
        println("MOB-2 anúncios: $n pontos, $nonEmpty com sinal; $seen")
        assertTrue(n > 150 && nonEmpty * 10 > n * 8)
    }

    @Test
    fun announcementReadsOnlyPermittedInformation() {
        var n = 0
        for ((state, bot) in standing()) {
            val config = RulesetCatalogue.configFor(state)
            val base = UtilityBotPlanner.announce(state, bot, config)
            val variants = listOf(
                "rng" to withRng(state),
                "monte" to withDrawOrder(state),
                "nomes ocultos do parceiro" to withHiddenNamesSwapped(state, bot),
                "planos preenchidos (sinais, pedido e ações secretas do humano)" to withBothPlansFilled(state, bot),
                "tudo" to withBothPlansFilled(withHiddenNamesSwapped(withDrawOrder(withRng(state)), bot), bot)
            )
            for ((label, v) in variants) {
                assertEquals("anúncio mudou com $label (T${state.turnNumber} ${bot.name} ${state.combatId})", base, UtilityBotPlanner.announce(v, bot, config))
            }
            n++
        }
        assertTrue(n > 150)
    }

    @Test
    fun bridge10CarriesTheAnnouncementAndKeepsItWithASilentPartner() {
        var n = 0
        var kept = 0
        for ((state, bot) in standing()) {
            val config = RulesetCatalogue.configFor(state)
            val silent = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
            val announced = UtilityBotPlanner.announce(silent, bot, config)
            val r = UtilityBotPlanner.planDetailed(silent, bot, config = config, variant = UtilityBotPlanner.Variant.BRIDGE_10)
            assertEquals("o plano carrega o anúncio", announced, r.plan.pings)
            assertEquals("bridge-10-anuncia", r.plan.botPolicyVersion)
            assertTrue(r.plan.isConfirmed)
            if (r.chosen!!.announcementMissing == 0) kept++
            n++
        }
        println("MOB-2 parceiro calado: anúncio cumprido no plano em $kept de $n")
        assertEquals("com o parceiro calado o bot sempre cumpre o que anunciou", n, kept)
    }

    @Test
    fun emptyAnnouncementIsTheBridge9AndOldPoliciesNeverCarryTheLayer() {
        var n = 0
        for ((state, bot) in standing()) {
            val config = RulesetCatalogue.configFor(state)
            val nine = UtilityBotPlanner.planDetailed(state, bot, config = config, variant = UtilityBotPlanner.Variant.BRIDGE_9)
            val eight = UtilityBotPlanner.planDetailed(state, bot, config = config)
            assertTrue(nine.evaluated.all { it.announcementMissing == 0 } && eight.evaluated.all { it.announcementMissing == 0 })
            val empty = UtilityBotPlanner.planHonoring(state, bot, emptyList(), config = config)
            assertEquals("mesmas ações", nine.plan.paidActions, empty.plan.paidActions)
            assertEquals("mesmo movimento e descarte", nine.plan.freeMove to nine.plan.freeDiscardPhysicalCardId, empty.plan.freeMove to empty.plan.freeDiscardPhysicalCardId)
            assertEquals("mesmos planos avaliados", nine.evaluated, empty.evaluated)
            assertTrue(empty.plan.pings.isEmpty())
            n++
        }
        assertTrue(n > 150)
    }

    @Test
    fun selectorFacadeAndFallenBot() {
        assertEquals("bridge-10-anuncia", BotPolicyId.UTILITY_10.version)
        assertEquals("bridge-10-anuncia", UtilityBotPlanner.Variant.BRIDGE_10.policyVersion)
        assertEquals(BotPolicyId.UTILITY_10, BotPolicyId.fromVersion("bridge-10-anuncia"))
        assertTrue(BotPolicyId.UTILITY_10.announcesFirst && BotPolicyId.entries.count { it.announcesFirst } == 1)
        // A chave desligada é exatamente o padrão de hoje; o padrão não muda (AUT-3).
        assertEquals(BotPolicyId.UTILITY_8, BotPolicies.SOLO_DEFAULT)
        for (cfg in listOf(RulesetCatalogue.rulesetJ4, RulesetCatalogue.rulesetJ5)) {
            assertEquals(BotPolicies.soloDefaultFor(cfg), BotPolicies.soloPolicyFor(cfg, botAnnouncesFirst = false))
            assertEquals(BotPolicyId.UTILITY_10, BotPolicies.soloPolicyFor(cfg, botAnnouncesFirst = true))
        }
        var n = 0
        for ((state, bot) in standing().take(60)) {
            val config = RulesetCatalogue.configFor(state)
            val announced = BotPolicies.announce(BotPolicyId.UTILITY_10, state, bot, config)
            assertEquals(UtilityBotPlanner.announce(state, bot, config), announced)
            for (other in listOf(BotPolicyId.BRIDGE_7, BotPolicyId.UTILITY_8, BotPolicyId.UTILITY_9)) assertTrue(BotPolicies.announce(other, state, bot, config).isEmpty())
            // O humano planejou depois de ver o anúncio: o plano pelo seletor recalcula o mesmo anúncio a partir do estado.
            val afterHuman = withBothPlansFilled(state, bot)
            val viaSelector = BotPolicies.planWithTrace(BotPolicyId.UTILITY_10, afterHuman, bot, config = config)
            val viaStored = UtilityBotPlanner.planHonoring(afterHuman, bot, announced, config = config)
            assertEquals(viaStored.plan, viaSelector.plan)
            assertEquals(viaStored.traces, viaSelector.traces)
            assertEquals(viaSelector.plan, BotPolicies.plan(BotPolicyId.UTILITY_10, afterHuman, bot, config = config))
            assertEquals(announced, viaSelector.plan.pings)
            n++
        }
        assertTrue(n > 30)
        val (state, bot) = standing().first()
        val fallen = state.updateHero(bot) { it.copy(hp = 0) }
        assertTrue(BotPolicies.announce(BotPolicyId.UTILITY_10, fallen, bot).isEmpty())
        val p = BotPolicies.plan(BotPolicyId.UTILITY_10, fallen, bot)
        assertTrue(p.isConfirmed && p.paidActions.all { it.verb == ActionVerb.PASS } && p.pings.isEmpty() && p.botPolicyVersion == "bridge-10-anuncia")
        assertNull(UtilityBotPlanner.planHonoring(fallen, bot, listOf(PingType.ATTACK)).chosen)
    }

    /**
     * R4-2: o resultado diz ao app se o anúncio foi cumprido. Parceiro calado: cumprido em todo estado. Humano que sinaliza e pede
     * promoção: há turnos em que o plano descumpre parte do anúncio, e o plano ainda carrega o anúncio inteiro (o que o humano viu).
     * Anúncio impossível (Supremo que o plano não usa): descumprido. As outras políticas não têm o campo.
     */
    @Test
    fun announcementOutcomeTellsKeptAndBrokenSignals() {
        fun check(o: AnnouncementOutcome, plan: HeroTurnPlan, missing: Int) {
            assertEquals("o plano carrega o anúncio inteiro", o.announced, plan.pings)
            assertEquals("cumpridos + descumpridos = anúncio", o.announced.toSet(), (o.kept + o.broken).toSet())
            assertTrue("sem interseção", o.kept.none { it in o.broken })
            assertEquals("na ordem do anúncio", o.announced.filter { it in o.kept }, o.kept)
            assertEquals("bate com a camada da busca", missing, o.broken.size)
            assertEquals(o.broken.isEmpty(), o.isKept)
        }
        var silent = 0
        var withHuman = 0
        var brokenWithHuman = 0
        for ((state, bot) in standing().take(80)) {
            val config = RulesetCatalogue.configFor(state)
            // Cumprido: parceiro calado.
            val quiet = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
            val q = BotPolicies.planWithTrace(BotPolicyId.UTILITY_10, quiet, bot, config = config)
            val qr = UtilityBotPlanner.planDetailed(quiet, bot, config = config, variant = UtilityBotPlanner.Variant.BRIDGE_10)
            check(q.announcement!!, q.plan, qr.chosen!!.announcementMissing)
            assertEquals(qr.announcement, q.announcement)
            assertEquals(true, q.announcementKept)
            assertTrue(q.announcement!!.broken.isEmpty() && q.announcement!!.kept == q.announcement!!.announced)
            silent++
            // Humano sinalizou e pediu promoção depois do anúncio.
            val afterHuman = withBothPlansFilled(state, bot)
            val h = BotPolicies.planWithTrace(BotPolicyId.UTILITY_10, afterHuman, bot, config = config)
            val hr = UtilityBotPlanner.planDetailed(afterHuman, bot, config = config, variant = UtilityBotPlanner.Variant.BRIDGE_10)
            check(h.announcement!!, h.plan, hr.chosen!!.announcementMissing)
            assertEquals(h.announcement!!.isKept, h.announcementKept)
            if (!h.announcement!!.isKept) brokenWithHuman++
            withHuman++
            // As outras políticas não têm o campo (nada muda nelas).
            for (other in listOf(BotPolicyId.BRIDGE_7, BotPolicyId.UTILITY_8, BotPolicyId.UTILITY_9)) {
                val o = BotPolicies.planWithTrace(other, afterHuman, bot, config = config)
                assertNull(o.announcement)
                assertNull(o.announcementKept)
            }
            assertNull(UtilityBotPlanner.planDetailed(afterHuman, bot, config = config, variant = UtilityBotPlanner.Variant.BRIDGE_9).announcement)
        }
        println("R4-2: parceiro calado $silent cumpridos; humano que sinaliza: $brokenWithHuman descumpridos em $withHuman")
        assertTrue(silent > 30)
        assertTrue("com o humano sinalizando, há planos que descumprem o anúncio", brokenWithHuman > 0)

        // Descumprido de forma determinística: um anúncio de Supremo que o plano não usa.
        var broken = 0
        for ((state, bot) in standing()) {
            val r = UtilityBotPlanner.planHonoring(state, bot, listOf(PingType.ULTIMATE_READY))
            val o = r.announcement!!
            check(o, r.plan, r.chosen!!.announcementMissing)
            if (r.plan.paidActions.none { it.verb == ActionVerb.ULTIMATE }) {
                assertEquals(listOf(PingType.ULTIMATE_READY), o.broken)
                assertTrue(o.kept.isEmpty() && !o.isKept)
                assertEquals(listOf(PingType.ULTIMATE_READY), r.plan.pings)
                broken++
            }
        }
        assertTrue("há casos descumpridos", broken > 0)

        // Caído: nada anunciado, nada descumprido.
        val (state, bot) = standing().first()
        val fallen = state.updateHero(bot) { it.copy(hp = 0) }
        val f = BotPolicies.planWithTrace(BotPolicyId.UTILITY_10, fallen, bot)
        assertEquals(AnnouncementOutcome.NONE, f.announcement)
        assertEquals(true, f.announcementKept)
    }

    @Test
    fun storedAnnouncementIsCleanedToTheRuleset() {
        val (state, bot) = standing().first { RulesetCatalogue.configFor(it.first).duoBreak == null }
        val config = RulesetCatalogue.configFor(state)
        val dirty = listOf(PingType.BREAK, PingType.ATTACK, PingType.ATTACK, PingType.DEFEND, PingType.FREEZE)
        val r = UtilityBotPlanner.planHonoring(state, bot, dirty, config = config)
        assertEquals(listOf(PingType.ATTACK, PingType.DEFEND), r.plan.pings)
    }
}
