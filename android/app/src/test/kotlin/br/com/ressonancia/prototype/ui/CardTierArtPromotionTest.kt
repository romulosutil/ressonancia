package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Test

/**
 * 0.7.0 E1: quando a carta sobe de nível no combate, a ilustração mostrada muda junto, no relógio da animação que já existe.
 * Os quadros vêm do motor de verdade (eventos confirmados); a tabela de artes é uma de teste, para o resultado não depender de quais
 * arquivos de arte já chegaram. O último teste confere a tabela real, de forma explícita, com ela vazia ou cheia.
 */
class CardTierArtPromotionTest {
    private val base = 100
    private val bronzeArt = 101
    private val silverArt = 102
    private val goldArt = 103

    /** Corte Solar com arte própria nos três níveis; as outras cartas não têm nenhuma. */
    private val table = CardTierArtTable(listOf(
        CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.BRONZE, bronzeArt),
        CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.SILVER, silverArt),
        CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.GOLD, goldArt)
    ))

    private fun artOf(table: CardTierArtTable, card: CardAbilityId): (CardRank?) -> Int = { rank -> table.resolve(card, rank, base) }

    private fun stack(id: String, hero: HeroId, ability: CardAbilityId, type: CardType, rank: CardRank = CardRank.BRONZE) =
        HandStack(ability, type, rank, listOf(PhysicalCard(id, hero, ability, type)))

    private fun start(): CombatState =
        GameEngine.setupCombat("tier-art", "attempt", 20261126L, listOf(EnemyKind.KAEL), config = RulesetCatalogue.rulesetT1)
            .updateHero(HeroId.RHEN) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList(), guard = 0) }
            .updateHero(HeroId.ILSA) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList(), guard = 0) }

    /** Ilsa joga o Elo de Inspiração Prata e promove o Corte Solar Bronze de Rhen. */
    private fun promotionFrames(): List<BattleFrame> {
        val elo = stack("elo", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.SILVER)
        val attack = stack("corte", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val state = start().updateHero(HeroId.ILSA) { it.copy(hand = listOf(elo)) }.updateHero(HeroId.RHEN) { it.copy(hand = listOf(attack)) }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, elo.primaryPhysicalId,
            ActionTarget.PromotionTargets(listOf(attack.primaryPhysicalId)))))
        return CombatPresentation.frames(GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), plan))
    }

    private fun layersAt(frame: BattleFrame, progress: Float, motionOff: Boolean = false): CardArtLayers {
        val card = frame.card!!
        return cardArtLayers(artOf(table, card.abilityId!!), card.artRank, frame.artRankBefore, rankUpArtBlend(progress, motionOff))
    }

    @Test
    fun `a promoção muda o recurso mostrado na mão e na carta em destaque`() {
        val promotion = promotionFrames().first { it.event is CombatDomainEvent.CardPromoted }
        val event = promotion.event as CombatDomainEvent.CardPromoted
        assertEquals(CardRank.BRONZE, event.fromRank)
        assertEquals(CardRank.SILVER, event.toRank)
        assertEquals(CardAbilityId.CORTE_SOLAR, promotion.card!!.abilityId)
        assertEquals("a carta em destaque já vale o nível novo", CardRank.SILVER, promotion.card!!.artRank)
        assertEquals("o nível anterior vem do evento confirmado", CardRank.BRONZE, promotion.artRankBefore)

        // Mão: antes do impacto a carta está em Bronze; depois, em Prata. O recurso da face muda com o estado confirmado.
        val art = artOf(table, CardAbilityId.CORTE_SOLAR)
        val before = promotion.before.rhen.hand.single { it.containsPhysicalId("corte") }
        val after = promotion.after.rhen.hand.single { it.containsPhysicalId("corte") }
        assertEquals(bronzeArt, art(before.rank))
        assertEquals(silverArt, art(after.rank))

        // Carta em destaque: surge no impacto ainda com a arte do Bronze e termina com a da Prata.
        val atImpact = layersAt(promotion, BATTLE_IMPACT)
        assertEquals(CardArtLayers(underRes = bronzeArt, topRes = silverArt, topAlpha = 0f), atImpact)
        assertEquals(bronzeArt, atImpact.shownRes)
        val atEnd = layersAt(promotion, 1f)
        assertEquals(CardArtLayers(underRes = null, topRes = silverArt, topAlpha = 1f), atEnd)
        assertEquals(silverArt, atEnd.shownRes)
        assertNotEquals("a promoção troca o recurso mostrado", atImpact.shownRes, atEnd.shownRes)
    }

    @Test
    fun `a troca acompanha o relógio da animação de promoção`() {
        val promotion = promotionFrames().first { it.event is CombatDomainEvent.CardPromoted }
        assertEquals("antes do impacto nada da arte nova", 0f, rankUpArtBlend(0f, false), 0f)
        assertEquals(0f, rankUpArtBlend(BATTLE_IMPACT, false), 0f)
        assertEquals("a troca termina antes do fim do quadro", 1f, rankUpArtBlend(RANK_UP_ART_SWAP_END, false), 0f)
        assertEquals(1f, rankUpArtBlend(1f, false), 0f)
        assertTrue(RANK_UP_ART_SWAP_END > BATTLE_IMPACT && RANK_UP_ART_SWAP_END < 1f)
        // Só avança: do impacto ao fim a arte nova nunca volta a sumir.
        val steps = (0..100).map { rankUpArtBlend(it / 100f, false) }
        assertEquals(steps.sorted(), steps)
        val middle = layersAt(promotion, (BATTLE_IMPACT + RANK_UP_ART_SWAP_END) / 2)
        assertEquals(bronzeArt, middle.underRes)
        assertEquals(silverArt, middle.topRes)
        assertEquals(.5f, middle.topAlpha, .001f)
    }

    @Test
    fun `com movimento reduzido ou animações do sistema em 0 a troca é direta`() {
        val promotion = promotionFrames().first { it.event is CombatDomainEvent.CardPromoted }
        for (progress in listOf(0f, BATTLE_IMPACT, .7f, 1f)) {
            assertEquals(1f, rankUpArtBlend(progress, motionOff = true), 0f)
            assertEquals("sem camada intermediária em $progress",
                CardArtLayers(underRes = null, topRes = silverArt, topAlpha = 1f), layersAt(promotion, progress, motionOff = true))
        }
    }

    @Test
    fun `a fusão também parte da arte do nível mais alto que entrou`() {
        val a = stack("corte_a", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val b = stack("corte_b", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val between = stack("postura", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
        val state = start().updateHero(HeroId.RHEN) { it.copy(hand = listOf(a, between, b)) }
        val plan = HeroTurnPlan(HeroId.RHEN,
            freeMove = PlannedAction(ActionVerb.FREE_MOVE, b.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(a.primaryPhysicalId))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA)))
        val merge = frames.first { it.event is CombatDomainEvent.HandMerged }
        assertEquals(CardRank.SILVER, merge.card!!.rank)
        assertEquals(CardRank.BRONZE, merge.artRankBefore)
        assertEquals(bronzeArt, layersAt(merge, BATTLE_IMPACT).shownRes)
        assertEquals(silverArt, layersAt(merge, 1f).shownRes)
        // Quadros em que nenhuma carta sobe de nível não têm nível anterior: uma arte só, a do nível da carta.
        val others = frames.filter { it.event !is CombatDomainEvent.HandMerged && it.event !is CombatDomainEvent.CardPromoted }
        assertTrue(others.isNotEmpty() && others.all { it.artRankBefore == null })
    }

    @Test
    fun `níveis que usam a mesma arte não piscam e a base cobre o nível sem arquivo`() {
        // Só o Bronze tem arte própria: Bronze -> Prata troca (arte do Bronze -> base); Prata -> Ouro fica na base, sem camada extra.
        val onlyBronze = CardTierArtTable(listOf(CardTierArtEntry(CardAbilityId.CORTE_SOLAR, CardRank.BRONZE, bronzeArt)))
        val art = artOf(onlyBronze, CardAbilityId.CORTE_SOLAR)
        assertEquals(CardArtLayers(bronzeArt, base, 0f), cardArtLayers(art, CardRank.SILVER, CardRank.BRONZE, 0f))
        assertEquals(CardArtLayers(null, base, 1f), cardArtLayers(art, CardRank.GOLD, CardRank.SILVER, 0f))
        // Carta sem variante nenhuma: a base em qualquer nível e em qualquer ponto da troca.
        val plain = artOf(onlyBronze, CardAbilityId.POSTURA_LEAO)
        for (blend in listOf(0f, .5f, 1f)) assertEquals(CardArtLayers(null, base, 1f), cardArtLayers(plain, CardRank.SILVER, CardRank.BRONZE, blend))
    }

    @Test
    fun `fora do combate a face fica na arte base`() {
        val rules = RulesetCatalogue.defaultRuleset
        val inCombat = BattleCardVisual(CardAbilityId.CORTE_SOLAR, CardRank.SILVER, HeroId.RHEN, listOf("c"), rules = rules)
        val inCollection = BattleCardVisual(CardAbilityId.CORTE_SOLAR, CardRank.BRONZE, HeroId.RHEN, listOf("collection"), rules = rules, baseArt = true)
        val art = artOf(table, CardAbilityId.CORTE_SOLAR)
        assertEquals(silverArt, cardArtLayers(art, inCombat.artRank).topRes)
        assertEquals("Coleção e montagem de baralho mostram a base, mesmo com arte própria no Bronze", base, cardArtLayers(art, inCollection.artRank).topRes)
        assertEquals("a cópia com outro nível leva a arte desse nível", bronzeArt, cardArtLayers(art, inCombat.copy(rank = CardRank.BRONZE).artRank).topRes)
    }

    @Test
    fun `na tabela real toda carta com arte de nível troca de recurso em alguma promoção`() {
        val steps = listOf(CardRank.BRONZE to CardRank.SILVER, CardRank.SILVER to CardRank.GOLD)
        val changing = CardAbilityId.entries.filter { card ->
            steps.any { (from, to) -> SolvarraVisualAssets.cardArtRes(card, from) != SolvarraVisualAssets.cardArtRes(card, to) }
        }
        val withTierArt = SolvarraCardTierArt.entries.map { it.abilityId }.toSet()
        // Vazia: nenhuma carta troca. Cheia: trocam exatamente as cartas ligadas na tabela (nunca um teste vazio em silêncio).
        assertEquals(withTierArt, changing.toSet())
        for (card in changing) for ((from, to) in steps) {
            val art: (CardRank?) -> Int = { rank -> SolvarraVisualAssets.cardArtRes(card, rank) }
            if (art(from) == art(to)) continue
            assertEquals("$card ${from.displayName} no impacto", art(from), cardArtLayers(art, to, from, rankUpArtBlend(BATTLE_IMPACT, false)).shownRes)
            assertEquals("$card ${to.displayName} no fim", art(to), cardArtLayers(art, to, from, rankUpArtBlend(1f, false)).shownRes)
            assertEquals("$card ${to.displayName} direto", CardArtLayers(null, art(to), 1f), cardArtLayers(art, to, from, rankUpArtBlend(0f, true)))
        }
    }
}
