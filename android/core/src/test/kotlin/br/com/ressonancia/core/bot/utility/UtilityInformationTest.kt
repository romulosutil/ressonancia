package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (regra de ouro 2, GDD §11): informação permitida. Dois estados que diferem só no RNG, na ordem do monte, no plano secreto
 * do parceiro ou nos `abilityId` das cartas da mão do parceiro (mesmo tipo e rank: nomes ocultos, ex.: Alvorada Dupla × Ponte Flamejante)
 * produzem o mesmo plano, byte a byte. Estados: as decisões das aventuras T.2 do `behavior-bot-utility` e de lutas J.2 com técnicas de
 * Voltéria nos dois decks.
 */
class UtilityInformationTest {
    private val states: List<CombatState> by lazy { utilityAdventureStates(4) + volteriaUtilityStates(10) }

    /** Another ability of the same type for each catalogue card (a fixed rotation inside each type, never the same one). */
    private val sameTypeSwap: Map<CardAbilityId, CardAbilityId> by lazy {
        val config = RulesetCatalogue.localJourneyRuleset
        val byType = CardAbilityId.entries.mapNotNull { a -> RulesetCatalogue.cardDefinitionOrNull(a)?.let { a to RulesetCatalogue.cardDefinition(a, config).cardType } }
            .groupBy({ it.second }, { it.first })
        byType.values.filter { it.size > 1 }.flatMap { group -> group.mapIndexed { i, a -> a to group[(i + 1) % group.size] } }.toMap()
    }

    private fun withRng(s: CombatState) = s.copy(rng = s.rng.copy(currentState = s.rng.currentState xor 0x5DEECE66DL, stepCount = s.rng.stepCount + 7))

    private fun withDrawOrder(s: CombatState) = s.copy(
        rhen = s.rhen.copy(drawPile = s.rhen.drawPile.reversed()),
        ilsa = s.ilsa.copy(drawPile = s.ilsa.drawPile.reversed())
    )

    private fun withSecretPartnerPlan(s: CombatState, bot: HeroId): CombatState {
        val partner = bot.partner()
        val hand = s.hero(partner).hand
        val secret = hand.firstOrNull { !it.inTransit }?.let { PlannedAction(ActionVerb.PLAY, it.primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies.first().instanceId)) }
            ?: PlannedAction.pass()
        return s.updatePlan(partner) { it.copy(paidActions = listOf(secret, PlannedAction.pass(), secret), freeDiscardPhysicalCardId = hand.lastOrNull()?.primaryPhysicalId) }
    }

    private fun withHiddenNamesSwapped(s: CombatState, bot: HeroId): CombatState = s.updateHero(bot.partner()) { h ->
        h.copy(hand = h.hand.map { stack ->
            val other = sameTypeSwap[stack.abilityId] ?: return@map stack
            stack.copy(abilityId = other, members = stack.members.map { it.copy(abilityId = other) })
        })
    }

    @Test
    fun samePlanWhateverTheHiddenInformation() {
        var compared = 0
        var namesChanged = 0
        for (state in states) for (bot in HeroId.entries) {
            if (state.hero(bot).isFallen) continue
            val config = RulesetCatalogue.configFor(state)
            val base = UtilityBotPlanner.plan(state, bot, config = config)
            val swapped = withHiddenNamesSwapped(state, bot)
            if (swapped != state) namesChanged++
            val variants = listOf(
                "rng" to withRng(state),
                "monte" to withDrawOrder(state),
                "plano secreto" to withSecretPartnerPlan(state, bot),
                "nomes ocultos" to swapped,
                "tudo" to withHiddenNamesSwapped(withSecretPartnerPlan(withDrawOrder(withRng(state)), bot), bot)
            )
            for ((label, variant) in variants) {
                assertEquals("plano mudou com $label (T${state.turnNumber} ${bot.name} ${state.combatId})", base, UtilityBotPlanner.plan(variant, bot, config = config))
            }
            compared++
        }
        println("INFO estados comparados: $compared; com nomes ocultos trocados: $namesChanged")
        assertTrue(compared > 100 && namesChanged > 100)
    }

    private val bridgeNames = listOf(CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.ALVORADA_DUPLA, CardAbilityId.PONTE_DE_GEADA)

    /** The partner's Pontes renamed in hand order to [bridgeNames] from [shift] on (same type and rank: only the hidden name changes). */
    private fun withPartnerPontesNamed(s: CombatState, bot: HeroId, shift: Int): CombatState = s.updateHero(bot.partner()) { h ->
        var k = shift
        h.copy(hand = h.hand.map { stack ->
            if (stack.cardType != CardType.BRIDGE) return@map stack
            val name = bridgeNames[k++ % bridgeNames.size]
            stack.copy(abilityId = name, members = stack.members.map { it.copy(abilityId = name) })
        })
    }

    private fun isEloOrPromotion(state: CombatState, bot: HeroId, a: PlannedAction): Boolean =
        a.verb == ActionVerb.PLAY && (a.target is ActionTarget.PromotionTargets ||
            state.hero(bot).findStackByPhysicalId(a.originPhysicalCardId ?: "")?.abilityId == CardAbilityId.ELO_INSPIRACAO)

    /**
     * Vazamento estrutural (auditoria da Etapa 8, achado 5): o envio da Ponte e o Elo/promoção nos slots seguintes leem a mão do parceiro
     * por tipo, rank e posição. Nos estados reais em que o bridge-8 envia a Ponte e depois joga o Elo (ou promove), as Pontes da mão do
     * parceiro recebem `abilityId` diferentes entre si (mesmo tipo e rank) em três atribuições: o plano é o mesmo nas três e igual ao do
     * estado original (Ponte da dupla com um nome só).
     */
    @Test
    fun sendThenEloIgnoresTheHiddenNamesOfThePartnersPontes() {
        var scenarios = 0
        var withTwoPontes = 0
        for (state in states) for (bot in HeroId.entries) {
            if (state.hero(bot).isFallen) continue
            val config = RulesetCatalogue.configFor(state)
            val plan = UtilityBotPlanner.plan(state, bot, config = config)
            val send = plan.paidActions.indexOfFirst { it.verb == ActionVerb.BRIDGE }
            if (send < 0 || plan.paidActions.drop(send + 1).none { isEloOrPromotion(state, bot, it) }) continue
            val pontes = state.hero(bot.partner()).hand.count { it.cardType == CardType.BRIDGE }
            if (pontes == 0) continue
            scenarios++
            if (pontes >= 2) withTwoPontes++
            for (shift in bridgeNames.indices) {
                val variant = withPartnerPontesNamed(state, bot, shift)
                assertEquals("plano mudou com as Pontes do parceiro renomeadas (deslocamento $shift, T${state.turnNumber} ${bot.name} ${state.combatId})",
                    plan, UtilityBotPlanner.plan(variant, bot, config = config))
            }
        }
        println("INFO envio + Elo/promoção: $scenarios estados; com 2+ Pontes na mão do parceiro: $withTwoPontes")
        assertTrue("há estados com envio seguido de Elo/promoção", scenarios > 0)
    }

    /**
     * O mesmo num estado montado, com duas Pontes de nomes diferentes na mão do Rhen: o bot Ilsa avalia planos com o envio seguido do Elo
     * (BRIDGE | Elo | Lança, entre outros); trocar os nomes ocultos não muda nenhum plano avaliado, nem a sua utilidade, nem o escolhido.
     */
    @Test
    fun theEvaluatedSendThenPromotionPlansIgnoreTheHiddenNamesOfThePartnersPontes() {
        val s = UtilityScene()
        val base = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, bridgeNames[0], CardRank.BRONZE), s.stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE),
                s.stack(HeroId.RHEN, bridgeNames[1], CardRank.BRONZE), s.stack(HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardRank.BRONZE)),
            ilsaHand = listOf(s.stack(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardRank.SILVER), s.stack(HeroId.ILSA, bridgeNames[0], CardRank.BRONZE),
                s.stack(HeroId.ILSA, CardAbilityId.LANCA_DE_CRISTAL, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 60, intention = s.hit(HeroId.RHEN, 6)))
        )
        val bot = HeroId.ILSA
        val config = RulesetCatalogue.configFor(base)
        val r = UtilityBotPlanner.planDetailed(base, bot, config = config)
        val sendThenPromotion = r.evaluated.filter { p ->
            val send = p.paidActions.indexOfFirst { it.verb == ActionVerb.BRIDGE }
            send >= 0 && p.paidActions.drop(send + 1).any { it.target is ActionTarget.PromotionTargets }
        }
        assertTrue("planos com envio seguido de promoção foram avaliados", sendThenPromotion.isNotEmpty())
        for (shift in 1 until bridgeNames.size) {
            val variant = withPartnerPontesNamed(base, bot, shift)
            assertTrue(variant != base)
            val v = UtilityBotPlanner.planDetailed(variant, bot, config = config)
            assertEquals("plano escolhido (deslocamento $shift)", r.plan, v.plan)
            assertEquals("planos avaliados e utilidades (deslocamento $shift)", r.evaluated, v.evaluated)
        }
    }
}
