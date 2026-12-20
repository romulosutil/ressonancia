package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 0.6.0 Etapa 2: dados de catálogo das cartas compráveis (alternativa e troca), a regra da Ponte da dupla (um só ID de Ponte por combate,
 * Ponte do ruleset) e o bot com a Runa da Fissura.
 */
class PresentCatalogueAndBridgeTest {

    /**
     * Alternatives of 0.3.0 whose type differs from the base card BY DESIGN (Brado Rubro is a Guarda card with damage; Lança de Cristal is an
     * Attack, so it carries the Attack bonuses and consumes Estilhaçar). Changing either type would change the fights, so the "same type"
     * rule of the Etapa 2 prompt holds for every other purchasable card and these two stay listed here for the author (relatório).
     */
    private fun crossTypeAlternativesByDesign(config: br.com.ressonancia.core.content.RulesetConfig): Set<CardAbilityId> =
        if (config.baseKitJ4) {
            setOf(
                CardAbilityId.BRADO_RUBRO,
                CardAbilityId.PRISAO_CRISTAL,
                CardAbilityId.NEVASCA_FINA,
                CardAbilityId.GAIOLA_DE_PRISMAS,
                CardAbilityId.SENTENCA_EM_CONTAGEM
            )
        } else {
            setOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL)
        }

    /** Every purchasable card of every ruleset: alternativeTo is a card of the same owner and the same type, and the trade text exists. */
    @Test
    fun everyPurchasableCardHasAnAlternativeOfTheSameOwnerAndTypeAndATradeText() {
        var checked = 0
        for (config in RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values) {
            val cards = RulesetCatalogue.cardsFor(config)
            val crossType = crossTypeAlternativesByDesign(config)
            // À venda e fora da loja (unsoldAbilities): toda carta que um deck do ruleset pode levar além das três-base.
            for (ability in config.journeyAbilities) {
                val where = "${config.rulesetVersion} ${ability.code}"
                val def = RulesetCatalogue.cardDefinition(ability, config)
                val alternative = def.alternativeTo
                assertNotNull("$where: alternativeTo ausente", alternative)
                assertTrue("$where: alternativa ${alternative!!.code} fora das regras", alternative in cards)
                assertTrue("$where: alternativa é ela mesma", alternative != ability)
                val altDef = RulesetCatalogue.cardDefinition(alternative, config)
                assertEquals("$where: dono", CollectionCatalogue.ownerOf(ability), CollectionCatalogue.ownerOf(alternative))
                if (ability in crossType) {
                    assertTrue("$where: deixou de ser de outro tipo; tire-a da lista", def.cardType != altDef.cardType)
                } else {
                    assertEquals("$where: tipo", def.cardType, altDef.cardType)
                }
                assertFalse("$where: tradeoffTextPt vazio", def.tradeoffTextPt.isNullOrBlank())
                checked++
            }
        }
        assertTrue("nenhuma carta comprável verificada", checked > 0)
        // The three Presente cards are purchasable/present in J.2, J.4 and J.5 only.
        val present = setOf(CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA)
        val presentRulesets = setOf(RulesetCatalogue.rulesetJ2.rulesetVersion, RulesetCatalogue.rulesetJ4.rulesetVersion, RulesetCatalogue.rulesetJ5.rulesetVersion)
        for (config in RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values) {
            val listed = present.filter { it in RulesetCatalogue.cardsFor(config) }
            assertEquals(config.rulesetVersion, if (config.rulesetVersion in presentRulesets) present.toList() else emptyList(), listed.sortedBy { it.ordinal })
        }
    }

    // ------------------------------------------------------------------ Ponte da dupla

    private fun deck(bridge: CardAbilityId) = DeckSelection.default().withBridge(bridge)

    @Test
    fun aDeckRefusesAPonteThatIsNotInTheRuleset() {
        // Ponte de Geada exists only in J.2.
        for (config in listOf(RulesetCatalogue.rulesetT1, RulesetCatalogue.rulesetT2, RulesetCatalogue.rulesetJ1)) {
            try {
                RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, config, deck(CardAbilityId.PONTE_DE_GEADA))
                fail("${config.rulesetVersion} aceitou a Ponte de Geada")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message, e.message.orEmpty().contains(CardAbilityId.PONTE_DE_GEADA.code))
            }
        }
        // A non-Ponte card cannot be the Ponte of the pair.
        try {
            RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, RulesetCatalogue.rulesetJ2, deck(CardAbilityId.IMPACTO_ALVORECER))
            fail("aceitou uma carta que não é Ponte")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message, e.message.orEmpty().contains(CardAbilityId.IMPACTO_ALVORECER.code))
        }
        val geada = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetCatalogue.rulesetJ2, deck(CardAbilityId.PONTE_DE_GEADA))
        assertEquals(3, geada.count { it.abilityId == CardAbilityId.PONTE_DE_GEADA && it.cardType == CardType.BRIDGE })
    }

    /** Two different Ponte ids in the same fight are refused by setupCombat's rule (the merge of two BRIDGE cards relies on it). */
    @Test
    fun twoDifferentPontesInTheSameFightAreRefused() {
        val config = RulesetCatalogue.rulesetJ2
        val flamejante = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, config, deck(CardAbilityId.PONTE_FLAMEJANTE))
        val geada = RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, config, deck(CardAbilityId.PONTE_DE_GEADA))
        try {
            GameEngine.requireSharedBridge(flamejante, geada)
            fail("dois IDs de Ponte no mesmo combate foram aceitos")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message, e.message.orEmpty().contains("mesma"))
        }
        // One deck with both Pontes is refused too.
        val mixed = flamejante.filter { it.cardType != CardType.BRIDGE } + geada.filter { it.cardType == CardType.BRIDGE }.take(1) +
            flamejante.filter { it.cardType == CardType.BRIDGE }.take(2)
        try {
            GameEngine.requireSharedBridge(mixed, RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, config, deck(CardAbilityId.PONTE_FLAMEJANTE)))
            fail("um deck com duas Pontes diferentes foi aceito")
        } catch (_: IllegalArgumentException) {
        }
        // Through setupCombat, every Ponte of the fight has the pair's single id.
        for (bridge in listOf(CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.PONTE_DE_GEADA)) {
            val combat = GameEngine.setupCombat("ponte", "a1", 3L, listOf(EnemyKind.ECO_LOBO), config = config, deck = deck(bridge))
            val bridges = HeroId.entries.flatMap { h ->
                val hs = combat.hero(h)
                hs.hand.flatMap { it.members } + hs.drawPile + hs.discardPile
            }.filter { it.cardType == CardType.BRIDGE }
            assertEquals(6, bridges.size)
            assertEquals(listOf(bridge), bridges.map { it.abilityId }.distinct())
            assertEquals(RulesetCatalogue.cardDefinition(bridge, config).namePt, GameEngine.bridgeNameInPlay(combat, config))
        }
    }

    // ------------------------------------------------------------------ bot com a Runa

    private val config = RulesetCatalogue.rulesetJ2
    private var nextId = 0
    private fun stack(owner: HeroId, a: CardAbilityId, rank: CardRank = CardRank.BRONZE): HandStack {
        val type = RulesetCatalogue.cardDefinition(a, config).cardType
        return HandStack(a, type, rank, listOf(PhysicalCard("${owner.name.lowercase()}_b${nextId++}", owner, a, type)))
    }

    private fun fight(rhenHand: List<HandStack>, ilsaHand: List<HandStack>, initiative: HeroId = HeroId.ILSA): CombatState {
        val base = GameEngine.setupCombat("bot_runa", "a1", 5L, listOf(EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA), config = config)
        return base.copy(
            initiative = initiative,
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList()),
            enemies = base.enemies.map { it.copy(guard = 0, hasShatter = false) }
        )
    }

    /** The bot plays a Runa Bronze (no damage preview) before Rhen's expected Attack, on the enemy his damage priority picks. */
    @Test
    fun botPlaysRunaBronzeBeforeAnExpectedAttackOfRhen() {
        val runa = stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA)
        val state = fight(rhenHand = listOf(stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER)), ilsaHand = listOf(runa))
        val plan = BotPlanner.plan(state, HeroId.ILSA, config = config)
        val runaPlays = plan.paidActions.filter { it.originPhysicalCardId == runa.primaryPhysicalId }
        assertEquals(1, runaPlays.size)
        val weakest = state.enemies.filter { it.isAlive }.minWith(compareBy<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })
        assertEquals(ActionTarget.EnemyTarget(weakest.instanceId), runaPlays.single().target)
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), plan, "bot_runa_1", config = config)
        assertTrue(result.events.none { it is CombatDomainEvent.ActionFailed })
    }

    /** With an Elo and a Runa (and two Runas) the bot never plans a second Inspiration: no ELO/INSPIRATION_LIMIT failure. */
    @Test
    fun botNeverPlansTwoInspirationsInOneTurn() {
        val hands = listOf(
            listOf(stack(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO), stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.SILVER)),
            listOf(stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.GOLD), stack(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO),
                stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.SILVER)),
            listOf(stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.SILVER), stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL),
                stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.GOLD))
        )
        for (initiative in HeroId.entries) for (ilsaHand in hands) {
            val state = fight(rhenHand = listOf(stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER)), ilsaHand = ilsaHand, initiative = initiative)
            val plan = BotPlanner.plan(state, HeroId.ILSA, config = config)
            val inspirations = plan.paidActions.count { act ->
                ilsaHand.any { it.primaryPhysicalId == act.originPhysicalCardId && it.cardType == CardType.INSPIRATION }
            }
            assertTrue("mão ${ilsaHand.map { it.abilityId.code }}: $inspirations Inspirações no plano ${plan.paidActions}", inspirations <= 1)
            val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), plan, "bot_runa_${nextId++}", config = config)
            val limit = setOf(ActionFailureReason.ELO_LIMIT_EXCEEDED, ActionFailureReason.INSPIRATION_LIMIT_EXCEEDED)
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().none { it.reason in limit })
        }
    }

    /**
     * Uma fonte de verdade para "à venda / desbloqueável": [RulesetConfig.collectibleAbilities] do ruleset da jornada local. O catálogo
     * de coleção ([CollectionCatalogue.collectibleAbilities] por herói e as Pontes colecionáveis) é o conjunto de cartas que existem (dono,
     * desbloqueio); a loja é a interseção. Toda carta do catálogo existe no ruleset local (à venda ou mantida fora da loja).
     */
    @Test
    fun shopComesOnlyFromTheLocalJourneyRuleset() {
        val local = RulesetCatalogue.localJourneyRuleset
        val activeShop = RulesetCatalogue.closedTestJourneyRuleset
        val presentCatalogue = HeroId.entries.flatMap { CollectionCatalogue.collectibleAbilities(it) } + CollectionCatalogue.collectibleBridgeAbilities
        val fullCatalogue = presentCatalogue + HeroId.entries.flatMap { CollectionCatalogue.j4TechniqueAbilities(it) }
        assertTrue("carta à venda fora do catálogo de coleção", local.collectibleAbilities.all { it in presentCatalogue })
        assertTrue("carta do catálogo que não existe no ruleset local", presentCatalogue.all { it in local.journeyAbilities })
        assertTrue("carta à venda no Teste Fechado fora do catálogo", activeShop.collectibleAbilities.all { it in fullCatalogue })
        for (id in CardAbilityId.entries) {
            assertEquals(id.code, id in local.collectibleAbilities, CollectionCatalogue.isForSale(id, local))
            assertEquals(id.code, id in activeShop.collectibleAbilities, CollectionCatalogue.isForSale(id))
            assertEquals(id.code, id in activeShop.collectibleAbilities, CollectionCatalogue.priceOf(id) != null)
        }
        for (h in HeroId.entries) {
            assertEquals(CollectionCatalogue.collectibleAbilities(h).filter { it in activeShop.collectibleAbilities }, CollectionCatalogue.shopAbilities(h))
            assertEquals(CollectionCatalogue.j4TechniqueAbilities(h).filter { it in activeShop.collectibleAbilities }, CollectionCatalogue.shopTechniqueAbilities(h))
        }
        assertEquals(CollectionCatalogue.collectibleBridgeAbilities.filter { it in activeShop.collectibleAbilities }, CollectionCatalogue.shopBridgeAbilities)
        // Veredito da paridade de sidegrade (sidegrade-presente.md): Bigorna à venda; Runa e Ponte de Geada fora da loja.
        assertTrue(CardAbilityId.BIGORNA_FIRME in local.collectibleAbilities)
        // 0.6.0 Etapa 5 (D5.b): the técnicas de Voltéria are in J.2 but out of the shop too.
        assertEquals(setOf(CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA) + RulesetCatalogue.volteriaAbilities, local.unsoldAbilities)
        for (id in RulesetCatalogue.volteriaAbilities) assertNull(id.code, CollectionCatalogue.priceOf(id))
        assertNull(CollectionCatalogue.priceOf(CardAbilityId.RUNA_DA_FISSURA))
        assertNull(CollectionCatalogue.priceOf(CardAbilityId.PONTE_DE_GEADA))
        // O remoto (J.1) não conhece as cartas do Presente.
        assertTrue(RulesetCatalogue.remoteJourneyRuleset.journeyAbilities.none { it in local.unsoldAbilities || it == CardAbilityId.BIGORNA_FIRME })
    }

    /** Carta fora da loja continua com quem já a desbloqueou: o deck J.2 a aceita desbloqueada e a recusa sem desbloqueio; o J.1 nunca. */
    @Test
    fun cardOutOfTheShopStaysPlayableForWhoUnlockedIt() {
        val j2 = RulesetCatalogue.rulesetJ2
        val deck = listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.VEU_ESPELHADO)
        val base = CollectionCatalogue.baseAbilities(HeroId.ILSA).toSet()
        assertEquals(emptyList<String>(), DeckRules.validate(HeroId.ILSA, deck, j2, base + CardAbilityId.RUNA_DA_FISSURA))
        assertTrue(DeckRules.validate(HeroId.ILSA, deck, j2, base).any { "desbloqueada" in it })
        assertTrue(DeckRules.validate(HeroId.ILSA, deck, RulesetCatalogue.rulesetJ1, base + CardAbilityId.RUNA_DA_FISSURA).any { "não existe" in it })
        assertTrue(CardAbilityId.RUNA_DA_FISSURA in DeckRules.abilitiesFor(HeroId.ILSA, j2))
        val unlocked = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it).toSet() + CardAbilityId.PONTE_DE_GEADA }
        assertEquals(emptyList<String>(), DeckRules.validateBridge(CardAbilityId.PONTE_DE_GEADA, j2, unlocked))
        assertTrue(DeckRules.validateBridge(CardAbilityId.PONTE_DE_GEADA, j2, HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it).toSet() }).isNotEmpty())
    }
}
