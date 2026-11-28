package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.collection.PurchaseStatus
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.NoBonusOffers
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SynergyRules
import br.com.ressonancia.core.content.SynergyTag
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** 0.3.0 (5.0-J.1): the ruleset, the six collectible cards, per-fight decks, the collection/Diamantes model and the synergy helper. */
class JourneyCardsAndCollectionTest {
    private val j1 = RulesetCatalogue.rulesetJ1
    private val j2 = RulesetCatalogue.rulesetJ2
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private val newCards = listOf(
        CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO,
        CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA
    )
    private val rhenCustom = listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO, CardAbilityId.CORTE_SOLAR)
    private val ilsaCustom = listOf(CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA)
    private val allUnlocked = HeroId.entries.associateWith { CollectionCatalogue.ownedAbilities(it).toSet() }

    // ---- ruleset ------------------------------------------------------------------------------------------------------------

    @Test fun j1IsRegisteredResolvableAndNotTheDefault() {
        assertEquals("5.0-J.1", j1.rulesetVersion)
        assertEquals("0.3.0", j1.contentVersion)
        assertSame(j1, RulesetCatalogue.rulesetFor("5.0-J.1"))
        assertSame(j1, RulesetCatalogue.rulesetFor("5.0-J.1", "0.3.0"))
        assertTrue(RulesetCatalogue.isSupported("5.0-J.1", "0.3.0"))
        assertFalse(RulesetCatalogue.isSupported("5.0-J.1", "0.2.0"))
        assertSame(j1, RulesetCatalogue.configForVersion("5.0-J.1"))
        assertSame(t2, RulesetCatalogue.defaultRuleset)
        assertEquals(listOf("5.0-T.1", "5.0-T.2", "5.0-J.1", "5.0-J.2", "5.0-J.4"), RulesetCatalogue.supportedRulesets.keys.toList())
        assertEquals(-1, RulesetCatalogue.compareRulesetVersions("5.0-T.2", "5.0-J.1")!!.coerceIn(-1, 1))
        assertEquals(-1, RulesetCatalogue.compareRulesetVersions("5.0-J.1", "5.0-J.2")!!.coerceIn(-1, 1))
        assertTrue(RulesetCatalogue.candidateRulesets.keys.none { it in RulesetCatalogue.supportedRulesets })
        assertEquals("5.0-J.2", j2.rulesetVersion)
        assertEquals("0.6.0", j2.contentVersion)
        assertSame(j2, RulesetCatalogue.rulesetFor("5.0-J.2"))
        assertTrue(RulesetCatalogue.isSupported("5.0-J.2", "0.6.0"))
    }

    @Test fun j1IsT2PlusEloOverrideRetrySeedAndCollectibles() {
        val plain = j1.copy(
            rulesetVersion = t2.rulesetVersion, contentVersion = t2.contentVersion, retryVariesSeed = false,
            cardOverrides = emptyMap(), collectibleAbilities = emptySet()
        )
        assertEquals("todos os números de T.2", t2, plain)
        assertTrue(j1.retryVariesSeed)
        assertEquals(setOf(CardAbilityId.ELO_INSPIRACAO), j1.cardOverrides.keys)
        assertEquals(RulesetCatalogue.rulesetT3Cand4.cardOverrides.getValue(CardAbilityId.ELO_INSPIRACAO), j1.cardOverrides.getValue(CardAbilityId.ELO_INSPIRACAO))
        assertEquals(8, RulesetCatalogue.cardDefinition(CardAbilityId.ELO_INSPIRACAO, j1).spec(CardRank.BRONZE).rhenNextAttackBonusFixed)
        assertEquals(4, RulesetCatalogue.cardDefinition(CardAbilityId.ELO_INSPIRACAO, t2).spec(CardRank.BRONZE).rhenNextAttackBonusFixed)
        assertTrue(t1.collectibleAbilities.isEmpty() && t2.collectibleAbilities.isEmpty())
    }

    @Test fun collectibleCardsAreListedOnlyByJ1AndJ2() {
        for (config in listOf(t1, t2)) {
            val cards = RulesetCatalogue.cardsFor(config)
            assertEquals(config.rulesetVersion, 8, cards.size)
            assertTrue(config.rulesetVersion, newCards.none { it in cards })
        }
        val j1Cards = RulesetCatalogue.cardsFor(j1)
        assertEquals(13, j1Cards.size)
        assertTrue(j1Cards.keys.none { it in setOf(CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA) })
        val j2Cards = RulesetCatalogue.cardsFor(j2)
        // 0.6.0 Etapa 5: 16 + the 13 técnicas de Voltéria of the first lot (the Sentença em Contagem came in Passo 2).
        assertEquals(29, j2Cards.size)
        val j2Set = CardAbilityId.entries.filter { it !in RulesetCatalogue.cardsFor(RulesetCatalogue.rulesetJ4).keys || it in j2Cards }.toSet()
        assertEquals(j2Set, j2Cards.keys)
        assertTrue(j1Cards.keys.none { it in RulesetCatalogue.volteriaAbilities })
        assertEquals(8, RulesetCatalogue.cardsFor(RulesetCatalogue.rulesetT3Cand4).size)
    }

    // ---- the six cards ------------------------------------------------------------------------------------------------------

    @Test fun cardFinalNumbers() {
        fun d(id: CardAbilityId, r: CardRank) = RulesetCatalogue.cardDefinition(id, j1).spec(r)
        // Lâmina Ascendente: main hit / wave, Ouro removes the Guarda of the main target.
        assertEquals(listOf(9 to 4, 13 to 8, 18 to 14), CardRank.entries.map { d(CardAbilityId.LAMINA_ASCENDENTE, it).let { s -> s.baseDamage to s.secondaryEnemyDamage } })
        assertTrue(d(CardAbilityId.LAMINA_ASCENDENTE, CardRank.GOLD).removesGuardBeforeHit)
        // Brado Rubro: damage / own Guarda / partner Guarda.
        assertEquals(listOf(Triple(4, 3, 3), Triple(6, 6, 6), Triple(8, 9, 9)), CardRank.entries.map { d(CardAbilityId.BRADO_RUBRO, it).let { s -> Triple(s.baseDamage, s.selfGuardGain, s.allyGuardGain) } })
        // Lança de Cristal: removes Guarda at every rank, Estilhaçar at Ouro.
        assertEquals(listOf(7, 10, 14), CardRank.entries.map { d(CardAbilityId.LANCA_DE_CRISTAL, it).baseDamage })
        assertTrue(CardRank.entries.all { d(CardAbilityId.LANCA_DE_CRISTAL, it).removesGuardBeforeHit })
        assertEquals(listOf(false, false, true), CardRank.entries.map { d(CardAbilityId.LANCA_DE_CRISTAL, it).appliesShatter })
        // Nevasca Fina: main / others, Congelar only at Ouro.
        assertEquals(listOf(6 to 5, 8 to 8, 10 to 10), CardRank.entries.map { d(CardAbilityId.NEVASCA_FINA, it).let { s -> s.baseDamage to s.secondaryEnemyDamage } })
        assertEquals(listOf(false, false, true), CardRank.entries.map { d(CardAbilityId.NEVASCA_FINA, it).appliesFreeze })
        // Geada Protetora: damage / partner Guarda.
        assertEquals(listOf(6 to 6, 8 to 9, 10 to 14), CardRank.entries.map { d(CardAbilityId.GEADA_PROTETORA, it).let { s -> s.baseDamage to s.allyGuardGain } })
    }

    @Test fun newCardsAreAlternativesNotUpgrades() {
        fun dmg(id: CardAbilityId, r: CardRank) = RulesetCatalogue.cardDefinition(id, j1).spec(r).baseDamage
        val counterpart = mapOf(
            CardAbilityId.LAMINA_ASCENDENTE to CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.BRADO_RUBRO to CardAbilityId.INVESTIDA_RUBRA,
            CardAbilityId.LANCA_DE_CRISTAL to CardAbilityId.PRISAO_CRISTAL, CardAbilityId.NEVASCA_FINA to CardAbilityId.PRISAO_CRISTAL
        )
        for ((new, base) in counterpart) for (r in CardRank.entries) assertTrue("$new $r", dmg(new, r) <= dmg(base, r))
        // None keeps the base card's signature effect: Lâmina no Atordoar, Lança no Congelar, Nevasca no Estilhaçar.
        assertTrue(CardRank.entries.none { RulesetCatalogue.cardDefinition(CardAbilityId.LAMINA_ASCENDENTE, j1).spec(it).appliesStun })
        assertTrue(CardRank.entries.none { RulesetCatalogue.cardDefinition(CardAbilityId.LANCA_DE_CRISTAL, j1).spec(it).appliesFreeze })
        assertTrue(CardRank.entries.none { RulesetCatalogue.cardDefinition(CardAbilityId.NEVASCA_FINA, j1).spec(it).appliesShatter })
        for (id in newCards) assertNotNull(RulesetCatalogue.cardDefinition(id, j1).synergyPt)
    }

    // ---- deck specification --------------------------------------------------------------------------------------------------

    @Test fun nullDeckKeepsTheClassicDecksExactly() {
        for (config in listOf(t1, t2, j1, RulesetCatalogue.rulesetT3Cand4)) for (hero in HeroId.entries) {
            val classic = RulesetCatalogue.buildInitialDeckFor(hero, config)
            assertEquals(12, classic.size)
            assertEquals(classic, RulesetCatalogue.buildInitialDeckFor(hero, config, null))
            // The default selection (base three) builds the very same list for every ruleset that plays Impacto.
            assertEquals("${config.rulesetVersion} $hero", classic, RulesetCatalogue.buildInitialDeckFor(hero, config, DeckSelection.default()))
        }
        assertEquals(
            listOf("rhen_impacto_alvorecer_1", "rhen_impacto_alvorecer_2", "rhen_impacto_alvorecer_3", "rhen_postura_leao_1", "rhen_postura_leao_2",
                "rhen_postura_leao_3", "rhen_investida_rubra_1", "rhen_investida_rubra_2", "rhen_investida_rubra_3",
                "rhen_ponte_flamejante_1", "rhen_ponte_flamejante_2", "rhen_ponte_flamejante_3"),
            RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, t2).map { it.id }
        )
        val a = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = t2)
        val b = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = t2, deck = null)
        assertEquals(a, b)
    }

    @Test fun customDeckIsThreeAbilitiesTimesThreeCopiesPlusThreePontes() {
        val selection = DeckSelection(mapOf(HeroId.RHEN to rhenCustom, HeroId.ILSA to ilsaCustom))
        for (hero in HeroId.entries) {
            val deck = RulesetCatalogue.buildInitialDeckFor(hero, j1, selection)
            assertEquals(12, deck.size)
            assertTrue(deck.all { it.owner == hero })
            assertEquals(12, deck.map { it.id }.toSet().size)
            assertEquals(3, deck.count { it.abilityId == CardAbilityId.PONTE_FLAMEJANTE })
            for (c in deck) assertTrue(c.id, Regex("${hero.name.lowercase()}_${c.abilityId.code}_[123]").matches(c.id))
            assertEquals(selection.forHero(hero) + CardAbilityId.PONTE_FLAMEJANTE, deck.map { it.abilityId }.distinct())
            assertTrue(deck.all { it.cardType == RulesetCatalogue.cardDefinition(it.abilityId, j1).cardType })
        }
        val combat = GameEngine.setupCombat("c", "a", 5L, listOf(EnemyKind.ECO_LOBO), config = j1, deck = selection)
        val rhenCards = combat.rhen.drawPile.map { it.abilityId } + combat.rhen.hand.flatMap { s -> s.members.map { it.abilityId } }
        assertEquals(12, rhenCards.size)
        assertEquals(setOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO, CardAbilityId.CORTE_SOLAR, CardAbilityId.PONTE_FLAMEJANTE), rhenCards.toSet())
    }

    @Test fun deckValidation() {
        fun errors(hero: HeroId, list: List<CardAbilityId>, unlocked: Set<CardAbilityId>? = null, config: br.com.ressonancia.core.content.RulesetConfig = j1) =
            DeckRules.validate(hero, list, config, unlocked)
        assertTrue(errors(HeroId.RHEN, rhenCustom, allUnlocked.getValue(HeroId.RHEN)).isEmpty())
        assertTrue(errors(HeroId.RHEN, CollectionCatalogue.baseAbilities(HeroId.RHEN), emptySet()).isEmpty())
        // Size.
        assertFalse(errors(HeroId.RHEN, rhenCustom.take(2)).isEmpty())
        assertFalse(errors(HeroId.RHEN, rhenCustom + CardAbilityId.IMPACTO_ALVORECER).isEmpty())
        // Distinct.
        assertFalse(errors(HeroId.RHEN, listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO)).isEmpty())
        // Belongs to the hero.
        assertFalse(errors(HeroId.RHEN, listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO, CardAbilityId.PRISAO_CRISTAL)).isEmpty())
        assertFalse(errors(HeroId.ILSA, rhenCustom).isEmpty())
        // Ponte is automatic, never one of the three.
        assertFalse(errors(HeroId.RHEN, listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO, CardAbilityId.PONTE_FLAMEJANTE)).isEmpty())
        // Not unlocked.
        assertFalse(errors(HeroId.RHEN, rhenCustom, CollectionCatalogue.baseAbilities(HeroId.RHEN).toSet()).isEmpty())
        // Collectibles do not exist in T.1/T.2, only the base three are decks there.
        assertFalse(errors(HeroId.RHEN, rhenCustom, config = t2).isEmpty())
        assertTrue(errors(HeroId.RHEN, CollectionCatalogue.baseAbilities(HeroId.RHEN), config = t2).isEmpty())
        // The engine refuses an invalid selection instead of building it.
        try {
            GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.ECO_LOBO), config = t2, deck = DeckSelection(mapOf(HeroId.RHEN to rhenCustom)))
            fail("deck inválido deveria ser recusado")
        } catch (expected: IllegalArgumentException) { }
    }

    // ---- play: the new effects go through the shared engine path ---------------------------------------------------------------

    private fun combatWithCardInHand(hero: HeroId, ability: CardAbilityId, enemies: List<EnemyKind>): CombatState {
        val selection = DeckSelection(mapOf(HeroId.RHEN to rhenCustom, HeroId.ILSA to ilsaCustom))
        for (seed in 1L..300L) {
            val s = GameEngine.setupCombat("jc", "a", seed, enemies, config = j1, deck = selection)
            if (s.hero(hero).hand.any { it.abilityId == ability && !it.inTransit }) return s
        }
        error("sem $ability na mão inicial")
    }

    private fun playOnly(state: CombatState, hero: HeroId, ability: CardAbilityId, target: ActionTarget) =
        state.hero(hero).hand.first { it.abilityId == ability }.let { stack ->
            val plan = HeroTurnPlan(hero, paidActions = listOf(PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, target), PlannedAction.pass(), PlannedAction.pass()))
            val other = HeroTurnPlan(hero.partner())
            stack to GameEngine.resolveTurn(state, if (hero == HeroId.RHEN) plan else other, if (hero == HeroId.ILSA) plan else other, "r", config = j1)
        }

    @Test fun partnerGuardCardsGuardThePartnerOnly() {
        for ((hero, ability) in listOf(HeroId.ILSA to CardAbilityId.GEADA_PROTETORA, HeroId.RHEN to CardAbilityId.BRADO_RUBRO)) {
            val state = combatWithCardInHand(hero, ability, listOf(EnemyKind.ECO_LOBO))
            val enemyId = state.enemies.first().instanceId
            val (stack, result) = playOnly(state, hero, ability, ActionTarget.EnemyTarget(enemyId))
            val spec = RulesetCatalogue.cardDefinition(ability, j1).spec(stack.rank)
            val gains = result.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().filter { it.sourcePt.startsWith(RulesetCatalogue.cardDefinition(ability, j1).namePt) }
            assertEquals(spec.allyGuardGain, gains.first { it.heroId == hero.partner() }.amount)
            assertEquals(if (spec.selfGuardGain > 0) spec.selfGuardGain else 0, gains.firstOrNull { it.heroId == hero }?.amount ?: 0)
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().any { it.sourceHeroId == hero })
        }
    }

    @Test fun lancaDeCristalRemovesGuardBeforeTheHit() {
        val base = combatWithCardInHand(HeroId.ILSA, CardAbilityId.LANCA_DE_CRISTAL, listOf(EnemyKind.SENTINELA_LASCA))
        val guarded = base.copy(enemies = base.enemies.map { it.copy(guard = 10) })
        val (stack, result) = playOnly(guarded, HeroId.ILSA, CardAbilityId.LANCA_DE_CRISTAL, ActionTarget.EnemyTarget(guarded.enemies.first().instanceId))
        val removed = result.events.filterIsInstance<CombatDomainEvent.GuardRemovedBeforeHit>().single()
        assertEquals(10, removed.removedGuard)
        val hit = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.ILSA }
        assertEquals(0, hit.absorbedByGuard)
        assertTrue(hit.hpLost >= RulesetCatalogue.cardDefinition(CardAbilityId.LANCA_DE_CRISTAL, j1).spec(stack.rank).baseDamage)
    }

    @Test fun nevascaAndLaminaHitTheOthersWithTheWave() {
        for ((hero, ability) in listOf(HeroId.ILSA to CardAbilityId.NEVASCA_FINA, HeroId.RHEN to CardAbilityId.LAMINA_ASCENDENTE)) {
            val state = combatWithCardInHand(hero, ability, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
            val (stack, result) = playOnly(state, hero, ability, ActionTarget.EnemyTarget(state.enemies[1].instanceId))
            val spec = RulesetCatalogue.cardDefinition(ability, j1).spec(stack.rank)
            val hits = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == hero && !it.isReaction }
            assertEquals(3, hits.map { it.targetEnemyId }.toSet().size)
            assertEquals(1, hits.count { it.targetEnemyId == state.enemies[1].instanceId })
            assertEquals(spec.secondaryEnemyDamage, hits.first { it.targetEnemyId != state.enemies[1].instanceId }.rawDamage)
        }
    }

    @Test fun combatWithCustomDecksFinishesWithTheBotAndIsDeterministic() {
        val selection = DeckSelection(mapOf(HeroId.RHEN to rhenCustom, HeroId.ILSA to ilsaCustom))
        val played = mutableSetOf<CardAbilityId>()
        fun fight(seed: Long, enemies: List<EnemyKind>, bridgeOwnersOk: MutableList<Boolean>): CombatState {
            var state = GameEngine.setupCombat("jc$seed", "a", seed, enemies, config = j1, deck = selection)
            var turns = 0
            while (state.phase == CombatPhase.PLANNING && turns < 60) {
                val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                val result = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = j1), BotPlanner.plan(public, HeroId.ILSA, config = j1),
                    "t${turns++}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = j1)
                result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().forEach { e -> e.abilityId?.let(played::add) }
                state = result.nextState
                // Physical card owners never change: every card of a hero's zones carries that hero as owner (Ponte included).
                val all = HeroId.entries.flatMap { h -> val hs = state.hero(h); hs.drawPile + hs.discardPile + hs.hand.flatMap { it.members } }
                bridgeOwnersOk += all.all { c -> c.id.startsWith(c.owner.name.lowercase() + "_") }
            }
            return state
        }
        val ok = mutableListOf<Boolean>()
        for (seed in 1L..8L) {
            val enemies = if (seed % 2 == 0L) listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO) else listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)
            val first = fight(seed, enemies, ok)
            val second = fight(seed, enemies, mutableListOf())
            assertTrue("seed $seed terminou", first.phase == CombatPhase.VICTORY || first.phase == CombatPhase.DEFEAT)
            assertEquals("seed $seed é determinística", first, second)
        }
        assertTrue(ok.isNotEmpty() && ok.all { it })
        assertTrue("o bot jogou cartas novas: $played", played.intersect(newCards.toSet()).isNotEmpty())
    }

    @Test fun bridgeCardsKeepTheirOwnerAcrossTheBridgeWithNewCards() {
        val selection = DeckSelection(mapOf(HeroId.RHEN to rhenCustom, HeroId.ILSA to ilsaCustom))
        var sends = 0
        for (seed in 1L..20L) {
            var state = GameEngine.setupCombat("br$seed", "a", seed, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = j1, deck = selection)
            var turns = 0
            while (state.phase == CombatPhase.PLANNING && turns < 30) {
                val pings = listOf(PingType.BRIDGE)
                val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN, pings = pings), planIlsa = HeroTurnPlan(HeroId.ILSA, pings = pings))
                val result = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = j1), BotPlanner.plan(public, HeroId.ILSA, config = j1),
                    "t${turns++}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = j1)
                sends += result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().size
                state = result.nextState
                for (h in HeroId.entries) {
                    val cards = state.hero(h).hand.flatMap { it.members } + state.hero(h).drawPile + state.hero(h).discardPile
                    // A Ponte of the other hero may sit in this hand, but its id and owner still name where it came from.
                    for (c in cards) assertEquals(c.id, c.owner.name.lowercase(), c.id.substringBefore('_'))
                }
            }
        }
        assertTrue("a Ponte atravessou ao menos uma vez ($sends)", sends > 0)
    }

    // ---- collection and Diamantes ---------------------------------------------------------------------------------------------

    @Test fun catalogueConstants() {
        assertEquals(listOf(5, 10, 25, 5, 10), listOf(VictoryRewardKind.COMMON, VictoryRewardKind.ELITE, VictoryRewardKind.BOSS, VictoryRewardKind.JOURNEY_COMPLETE, VictoryRewardKind.CARAVAN).map { CollectionCatalogue.rewardFor(it) })
        assertEquals(40, CollectionCatalogue.CARD_PRICE)
        assertNull(CollectionCatalogue.priceOf(CardAbilityId.IMPACTO_ALVORECER))
        assertNull(CollectionCatalogue.priceOf(CardAbilityId.PONTE_FLAMEJANTE))
        for (id in newCards + CardAbilityId.CORTE_SOLAR) assertEquals(40, CollectionCatalogue.priceOf(id))
        assertEquals(HeroId.RHEN, CollectionCatalogue.ownerOf(CardAbilityId.BRADO_RUBRO))
        assertEquals(HeroId.ILSA, CollectionCatalogue.ownerOf(CardAbilityId.GEADA_PROTETORA))
        assertNull(NoBonusOffers.offerAfterResult("v", VictoryRewardKind.COMMON))
    }

    @Test fun victoryRewardIsPaidOncePerAchievementKey() {
        val world = JourneyCatalogue.world1
        val c0 = PlayerCollection()
        assertEquals(0, c0.diamonds)
        val vila = JourneyRewardEvent("journey:j1:7:act1:vila", VictoryRewardKind.COMMON)
        val first = c0.grantDiscovery(vila, world)
        assertEquals(5, first.granted)
        assertEquals(5, first.collection.diamonds)
        assertEquals("ach:presente:vila:vila:FIGHT", first.achievement!!.key)
        val again = first.collection.grantDiscovery(vila, world)
        assertEquals(0, again.granted)
        assertEquals(first.collection, again.collection)
        // Even with another kind: the key decides, not the amount the event claims.
        assertEquals(0, again.collection.grantDiscovery(vila.copy(kind = VictoryRewardKind.BOSS), world).granted)
        // Another journey by the same route: the same key, nothing new.
        assertEquals(0, again.collection.grantDiscovery(JourneyRewardEvent("journey:j9:3:act1:vila", VictoryRewardKind.COMMON), world).granted)
        val boss = again.collection.grantDiscovery(JourneyRewardEvent("journey:j1:7:act5:kael", VictoryRewardKind.BOSS), world)
        assertEquals(30, boss.collection.diamonds)
        assertEquals(listOf("ach:presente:sino:kael:FIGHT", "ach:presente:vila:vila:FIGHT"), boss.collection.redeemedAchievementKeys.toList())
        // An id without a key never pays (and never creates a key).
        val none = boss.collection.grantDiscovery(JourneyRewardEvent("j1:ato5", VictoryRewardKind.BOSS), world)
        assertEquals(0, none.granted)
        assertEquals(boss.collection, none.collection)
    }

    @Test fun purchaseRules() {
        val rich = PlayerCollection(diamonds = 100)
        val bought = rich.purchase(CardAbilityId.NEVASCA_FINA, "p1")
        assertEquals(PurchaseStatus.PURCHASED, bought.status)
        assertEquals(40, bought.charged)
        assertEquals(60, bought.collection.diamonds)
        assertTrue(bought.collection.isUnlocked(CardAbilityId.NEVASCA_FINA))
        assertFalse(bought.collection.isUnlocked(CardAbilityId.LANCA_DE_CRISTAL))
        // Same purchase id again: no second charge.
        val replay = bought.collection.purchase(CardAbilityId.NEVASCA_FINA, "p1")
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, replay.status)
        assertEquals(bought.collection, replay.collection)
        // The same purchase id cannot buy another card either.
        assertEquals(bought.collection, bought.collection.purchase(CardAbilityId.LANCA_DE_CRISTAL, "p1").collection)
        // Already owned with a new id: nothing charged, id not consumed.
        val owned = bought.collection.purchase(CardAbilityId.NEVASCA_FINA, "p2")
        assertEquals(PurchaseStatus.ALREADY_OWNED, owned.status)
        assertEquals(60, owned.collection.diamonds)
        assertFalse("p2" in owned.collection.purchaseIds)
        // Not enough Diamantes: unchanged and never negative.
        val poor = PlayerCollection(diamonds = 39).purchase(CardAbilityId.BRADO_RUBRO, "p3")
        assertEquals(PurchaseStatus.INSUFFICIENT_DIAMONDS, poor.status)
        assertEquals(39, poor.collection.diamonds)
        assertFalse(poor.collection.isUnlocked(CardAbilityId.BRADO_RUBRO))
        // Exactly the price leaves zero.
        assertEquals(0, PlayerCollection(diamonds = 40).purchase(CardAbilityId.BRADO_RUBRO, "p4").collection.diamonds)
        // Base cards and Ponte are not for sale.
        assertEquals(PurchaseStatus.NOT_FOR_SALE, rich.purchase(CardAbilityId.IMPACTO_ALVORECER, "p5").status)
        assertEquals(PurchaseStatus.NOT_FOR_SALE, rich.purchase(CardAbilityId.PONTE_FLAMEJANTE, "p6").status)
        try { PlayerCollection(diamonds = -1); fail() } catch (expected: IllegalArgumentException) { }
    }

    @Test fun economyConstantsAndExplicitPurchasePrice() {
        assertEquals(20, CollectionCatalogue.FIRST_PURCHASE_PRICE)
        assertEquals(10, CollectionCatalogue.ACHIEVEMENT_BONUS)
        assertTrue(CollectionCatalogue.FIRST_PURCHASE_PRICE < CollectionCatalogue.CARD_PRICE)
        // The first purchase of a profile is the cheap one, the next ones cost the catalogue price; the shop passes it explicitly.
        val fresh = PlayerCollection(diamonds = 60)
        assertEquals(20, fresh.nextPriceFor(CardAbilityId.CORTE_SOLAR))
        assertNull(fresh.nextPriceFor(CardAbilityId.IMPACTO_ALVORECER))
        assertNull(fresh.nextPriceFor(CardAbilityId.PONTE_FLAMEJANTE))
        val first = fresh.purchase(CardAbilityId.CORTE_SOLAR, "f1", fresh.nextPriceFor(CardAbilityId.CORTE_SOLAR))
        assertEquals(PurchaseStatus.PURCHASED, first.status)
        assertEquals(20, first.charged)
        assertEquals(40, first.collection.diamonds)
        assertEquals(40, first.collection.nextPriceFor(CardAbilityId.NEVASCA_FINA))
        val second = first.collection.purchase(CardAbilityId.NEVASCA_FINA, "f2", first.collection.nextPriceFor(CardAbilityId.NEVASCA_FINA))
        assertEquals(40, second.charged)
        assertEquals(0, second.collection.diamonds)
        // Callers that do not pass a price keep the old behavior: always the catalogue price.
        val old = PlayerCollection(diamonds = 100).purchase(CardAbilityId.BRADO_RUBRO, "o1")
        assertEquals(40, old.charged)
        assertEquals(60, old.collection.diamonds)
        // A cheaper explicit price is still bounded by the balance, and the balance never goes negative.
        val short = PlayerCollection(diamonds = 19).purchase(CardAbilityId.CORTE_SOLAR, "s1", CollectionCatalogue.FIRST_PURCHASE_PRICE)
        assertEquals(PurchaseStatus.INSUFFICIENT_DIAMONDS, short.status)
        assertEquals(19, short.collection.diamonds)
        assertEquals(0, PlayerCollection(diamonds = 20).purchase(CardAbilityId.CORTE_SOLAR, "s2", 20).collection.diamonds)
        // Idempotent by purchase id also with an explicit price; a retried tap never charges twice.
        assertEquals(first.collection, first.collection.purchase(CardAbilityId.LANCA_DE_CRISTAL, "f1", 20).collection)
        // Not for sale whatever price is passed; a negative price is a programming error.
        assertEquals(PurchaseStatus.NOT_FOR_SALE, fresh.purchase(CardAbilityId.IMPACTO_ALVORECER, "n1", 0).status)
        assertEquals(PurchaseStatus.NOT_FOR_SALE, fresh.purchase(CardAbilityId.CORTE_SOLAR, "n2", null).status)
        try { fresh.purchase(CardAbilityId.CORTE_SOLAR, "n3", -5); fail() } catch (expected: IllegalArgumentException) { }
    }

    @Test fun unlockIsIdempotentAndIgnoresBaseAndPonte() {
        val c = PlayerCollection().unlock(CardAbilityId.CORTE_SOLAR)
        assertTrue(c.isUnlocked(CardAbilityId.CORTE_SOLAR))
        assertSame(c, c.unlock(CardAbilityId.CORTE_SOLAR))
        assertSame(c, c.unlock(CardAbilityId.PONTE_FLAMEJANTE))
        assertEquals(setOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.CORTE_SOLAR), c.unlockedFor(HeroId.RHEN))
        assertEquals(CollectionCatalogue.baseAbilities(HeroId.ILSA).toSet(), c.unlockedFor(HeroId.ILSA))
    }

    @Test fun lastDeckIsValidatedAndPreFillsTheDeckScreen() {
        val fresh = PlayerCollection()
        assertEquals(CollectionCatalogue.baseAbilities(HeroId.RHEN), fresh.deckFor(HeroId.RHEN))
        assertEquals(DeckSelection.default(), fresh.deckSelection())
        try { fresh.setLastDeck(HeroId.RHEN, rhenCustom); fail("não desbloqueadas") } catch (expected: IllegalArgumentException) { }
        val rich = PlayerCollection(unlocked = allUnlocked, diamonds = 0)
        val set = rich.setLastDeck(HeroId.RHEN, rhenCustom).setLastDeck(HeroId.ILSA, ilsaCustom)
        assertEquals(rhenCustom, set.deckFor(HeroId.RHEN))
        assertEquals(DeckSelection(mapOf(HeroId.RHEN to rhenCustom, HeroId.ILSA to ilsaCustom)), set.deckSelection())
        try { rich.setLastDeck(HeroId.ILSA, rhenCustom); fail("cartas do outro herói") } catch (expected: IllegalArgumentException) { }
        try { rich.setLastDeck(HeroId.RHEN, rhenCustom.take(2)); fail("tamanho") } catch (expected: IllegalArgumentException) { }
        // A stored deck that stopped being valid (hand-edited profile) falls back to the base three instead of crashing the screen.
        val tampered = PlayerCollection(lastDeck = mapOf(HeroId.RHEN to rhenCustom))
        assertEquals(CollectionCatalogue.baseAbilities(HeroId.RHEN), tampered.deckFor(HeroId.RHEN))
        // What the collection hands over always builds a combat.
        GameEngine.setupCombat("c", "a", 3L, listOf(EnemyKind.ECO_LOBO), config = j1, deck = set.deckSelection())
    }

    @Test fun collectionRoundTripsThroughJson() {
        val json = Json { encodeDefaults = true }
        val c = PlayerCollection(unlocked = allUnlocked, diamonds = 55, lastDeck = mapOf(HeroId.RHEN to rhenCustom),
            redeemedAchievementKeys = setOf("ach:a", "ach:b"), legacyRedeemedIds = setOf("c1:a1"), purchaseIds = setOf("p"))
        assertEquals(c, json.decodeFromString(PlayerCollection.serializer(), json.encodeToString(PlayerCollection.serializer(), c)))
        assertEquals(PlayerCollection(), json.decodeFromString(PlayerCollection.serializer(), "{}"))
    }

    // ---- synergy ----------------------------------------------------------------------------------------------------------------

    @Test fun everyCardCarriesSynergyData() {
        for (id in CardAbilityId.entries) {
            val def = RulesetCatalogue.cardDefinition(id, j2)
            assertTrue("$id sem tags", def.synergyTags.isNotEmpty())
            assertTrue("$id sem texto", !def.synergyPt.isNullOrBlank())
            assertTrue("$id: números no texto de sinergia", Regex("[0-9]").find(def.synergyPt!!) == null)
        }
        assertTrue(SynergyTag.SETS_SHATTER in RulesetCatalogue.cardDefinition(CardAbilityId.LANCA_DE_CRISTAL, j1).synergyTags)
        assertTrue(SynergyTag.GIVES_ALLY_GUARD in RulesetCatalogue.cardDefinition(CardAbilityId.BRADO_RUBRO, j1).synergyTags)
        assertTrue(SynergyTag.SETS_FREEZE in RulesetCatalogue.cardDefinition(CardAbilityId.NEVASCA_FINA, j1).synergyTags)
    }

    @Test fun synergyPairsForTheDeckScreen() {
        val base = SynergyRules.pairsFor(CollectionCatalogue.baseAbilities(HeroId.RHEN), CollectionCatalogue.baseAbilities(HeroId.ILSA))
        // Prisão sets Estilhaçar for Rhen's Attacks; Prisão freezes for Impacto/Investida; Elo fortalece Ataques; Véu cobre quem a Postura expõe.
        assertTrue(base.any { it.cardA == CardAbilityId.IMPACTO_ALVORECER && it.cardB == CardAbilityId.PRISAO_CRISTAL && "Estilhaçado" in it.textPt })
        assertTrue(base.any { it.cardA == CardAbilityId.INVESTIDA_RUBRA && it.cardB == CardAbilityId.PRISAO_CRISTAL && "congela" in it.textPt })
        assertTrue(base.any { it.cardA == CardAbilityId.IMPACTO_ALVORECER && it.cardB == CardAbilityId.ELO_INSPIRACAO })
        assertTrue(base.any { it.cardA == CardAbilityId.POSTURA_LEAO && it.cardB == CardAbilityId.VEU_ESPELHADO })
        assertTrue(base.none { it.cardA == CardAbilityId.PONTE_FLAMEJANTE || it.cardB == CardAbilityId.PONTE_FLAMEJANTE })
        val custom = SynergyRules.pairsFor(rhenCustom, ilsaCustom)
        assertTrue(custom.any { it.cardA == CardAbilityId.LAMINA_ASCENDENTE && it.cardB == CardAbilityId.LANCA_DE_CRISTAL })
        assertTrue(custom.any { it.cardA == CardAbilityId.LAMINA_ASCENDENTE && it.cardB == CardAbilityId.NEVASCA_FINA })
        assertTrue(custom.any { it.cardA == CardAbilityId.CORTE_SOLAR && it.cardB == CardAbilityId.GEADA_PROTETORA })
        assertTrue(custom.any { it.cardA == CardAbilityId.BRADO_RUBRO && it.cardB == CardAbilityId.NEVASCA_FINA })
        assertEquals(custom, SynergyRules.pairsFor(rhenCustom, ilsaCustom))
        assertEquals(emptyList<Any>(), SynergyRules.pairsFor(emptyList(), ilsaCustom))
    }

    @Test fun bridgeValidationAndCombatSetupWithPonteDeGeada() {
        val deckWithGeada = DeckSelection(
            abilities = mapOf(
                HeroId.RHEN to CollectionCatalogue.baseAbilities(HeroId.RHEN),
                HeroId.ILSA to CollectionCatalogue.baseAbilities(HeroId.ILSA)
            ),
            bridgeAbility = CardAbilityId.PONTE_DE_GEADA
        )
        val state = GameEngine.setupCombat(
            combatId = "c_geada",
            attemptId = "a1",
            seed = 42L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO),
            config = j2,
            deck = deckWithGeada
        )
        for (h in HeroId.entries) {
            val hs = state.hero(h)
            val allCards = hs.hand.flatMap { it.members } + hs.drawPile + hs.discardPile + hs.exilePile.map { it.physicalCard }
            val bridgeCount = allCards.count { it.abilityId == CardAbilityId.PONTE_DE_GEADA }
            assertEquals("3 cópias de Ponte de Geada no deck de $h", 3, bridgeCount)
            assertEquals("0 cópias de Ponte Flamejante no deck de $h", 0, allCards.count { it.abilityId == CardAbilityId.PONTE_FLAMEJANTE })
        }
    }

    /**
     * 0.6.0 (paridade de sidegrade, entregas/evidencias-0.6.0/sidegrade-presente.md): a Ponte de Geada falhou no critério (2) e saiu da
     * loja. Ninguém a compra (nada é cobrado), mas um perfil que já a tinha desbloqueado continua com ela e a escolhe como Ponte da dupla.
     */
    @Test fun bridgeOutOfTheShopIsNotSoldButStaysWithWhoOwnsIt() {
        val col = PlayerCollection(diamonds = 50)
        assertFalse(col.isUnlocked(CardAbilityId.PONTE_DE_GEADA))
        assertNull(col.nextPriceFor(CardAbilityId.PONTE_DE_GEADA))
        val outcome = col.purchase(CardAbilityId.PONTE_DE_GEADA, "p_bridge", CollectionCatalogue.FIRST_PURCHASE_PRICE)
        assertEquals(PurchaseStatus.NOT_FOR_SALE, outcome.status)
        assertEquals(0, outcome.charged)
        assertEquals(50, outcome.collection.diamonds)
        assertFalse(outcome.collection.isUnlocked(CardAbilityId.PONTE_DE_GEADA))
        // Desbloqueio de antes da saída da loja: fica.
        val owned = col.unlock(CardAbilityId.PONTE_DE_GEADA)
        assertTrue(owned.isUnlocked(CardAbilityId.PONTE_DE_GEADA))
        val withBridge = owned.setLastBridge(CardAbilityId.PONTE_DE_GEADA)
        assertEquals(CardAbilityId.PONTE_DE_GEADA, withBridge.deckSelection(j2).bridgeAbility)
    }

    /** A carta nova que passou na paridade (Bigorna Firme) segue à venda com o preço normal e a primeira compra com desconto. */
    @Test fun presentCardThatPassedTheParityIsSoldAtTheNormalPrice() {
        val col = PlayerCollection(diamonds = 50)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, col.nextPriceFor(CardAbilityId.BIGORNA_FIRME))
        val outcome = col.purchase(CardAbilityId.BIGORNA_FIRME, "p_bigorna", col.nextPriceFor(CardAbilityId.BIGORNA_FIRME))
        assertEquals(PurchaseStatus.PURCHASED, outcome.status)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, outcome.charged)
        assertEquals(CollectionCatalogue.CARD_PRICE, outcome.collection.nextPriceFor(CardAbilityId.CORTE_SOLAR))
        assertEquals(CollectionCatalogue.CARD_PRICE, CollectionCatalogue.priceOf(CardAbilityId.BIGORNA_FIRME))
    }
}
