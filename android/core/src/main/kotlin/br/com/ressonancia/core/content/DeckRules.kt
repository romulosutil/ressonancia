package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.HeroId
import kotlinx.serialization.Serializable

/**
 * Cards each hero brings to a fight (0.3.0): the 3 Pontes Flamejantes (mandatory, not listed here) plus exactly
 * [DeckRules.ABILITIES_PER_DECK] own abilities x 3 physical copies = 12 cards. A hero missing from [abilities] uses the base three.
 * Pure data: setupCombat only turns it into physical cards; the fight never stores it.
 */
@Serializable
data class DeckSelection(
    val abilities: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    val bridgeAbility: CardAbilityId = CardAbilityId.PONTE_FLAMEJANTE
) {
    fun forHero(heroId: HeroId): List<CardAbilityId> = abilities[heroId] ?: CollectionCatalogue.baseAbilities(heroId)

    fun forHero(heroId: HeroId, config: RulesetConfig): List<CardAbilityId> =
        abilities[heroId] ?: CollectionCatalogue.baseAbilities(heroId, config)

    fun with(heroId: HeroId, chosen: List<CardAbilityId>): DeckSelection =
        copy(abilities = abilities + (heroId to chosen))

    fun withBridge(bridge: CardAbilityId): DeckSelection =
        copy(bridgeAbility = bridge)

    companion object {
        /** The base three of each hero (Impacto/Postura/Investida, Prisão/Elo/Véu): what a new profile plays with. */
        fun default(): DeckSelection = DeckSelection(
            abilities = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it) },
            bridgeAbility = CardAbilityId.PONTE_FLAMEJANTE
        )

        /** Default deck for [config] (usa o kit novo quando [RulesetConfig.baseKitJ4] = true). */
        fun defaultFor(config: RulesetConfig): DeckSelection = DeckSelection(
            abilities = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it, config) },
            bridgeAbility = RulesetCatalogue.defaultBridgeAbility
        )
    }
}

object DeckRules {
    const val ABILITIES_PER_DECK = 3

    /**
     * Reasons [abilities] is not a valid deck for [heroId] under [config] (empty = valid): exactly 3, distinct, the hero's own
     * (never a Ponte card), available in the ruleset and, when [unlocked] is given, unlocked in the collection.
     */
    fun validate(
        heroId: HeroId,
        abilities: List<CardAbilityId>,
        config: RulesetConfig,
        unlocked: Set<CardAbilityId>? = null
    ): List<String> {
        val errors = mutableListOf<String>()
        val who = heroId.displayName
        if (abilities.size != ABILITIES_PER_DECK) errors += "$who: o deck precisa de exatamente $ABILITIES_PER_DECK habilidades (recebeu ${abilities.size})."
        if (abilities.distinct().size != abilities.size) errors += "$who: habilidades repetidas no deck."
        val cards = RulesetCatalogue.cardsFor(config)
        val base = CollectionCatalogue.baseAbilities(heroId, config)
        val heroPool = CollectionCatalogue.ownedAbilities(heroId, config)
        for (a in abilities.distinct()) {
            val def = RulesetCatalogue.cardDefinitionOrNull(a)
            when {
                def?.cardType == CardType.BRIDGE ->
                    errors += "$who: a carta da Ponte entra separadamente (3 cópias); não conta entre as habilidades pessoais."
                a !in heroPool -> errors += "$who: ${a.code} não pertence a $who."
                a !in cards || (a !in base && a !in config.journeyAbilities) ->
                    errors += "$who: ${a.code} não existe nas regras ${config.rulesetVersion}."
                unlocked != null && a !in unlocked && a !in base -> errors += "$who: ${a.code} ainda não foi desbloqueada."
            }
        }
        return errors
    }

    /**
     * The abilities of [heroId] that [config] lets a deck carry (catalogue order, base first): the same rule [validate] applies, so a card
     * bought for a later ruleset (Bigorna Firme in J.2) never shows up as a choice in a J.1 save or room.
     */
    fun abilitiesFor(heroId: HeroId, config: RulesetConfig): List<CardAbilityId> {
        val cards = RulesetCatalogue.cardsFor(config)
        val base = CollectionCatalogue.baseAbilities(heroId, config)
        return CollectionCatalogue.ownedAbilities(heroId, config).filter { it in cards && (it in base || it in config.journeyAbilities) }
    }

    /** Validation of both heroes and the shared bridge of [selection] (a hero it does not list uses the base three). */
    fun validate(
        selection: DeckSelection,
        config: RulesetConfig,
        unlocked: Map<HeroId, Set<CardAbilityId>>? = null
    ): List<String> {
        val errors = HeroId.entries.flatMap { hero ->
            validate(hero, selection.forHero(hero, config), config, unlocked?.let { it[hero] ?: emptySet() })
        }.toMutableList()
        errors += validateBridge(selection.bridgeAbility, config, unlocked)
        return errors
    }

    /**
     * Reasons [bridge] cannot be the Ponte da dupla under [config] (empty = valid): a [CardType.BRIDGE] card listed by
     * [RulesetCatalogue.cardsFor] and, when [unlocked] is given, unlocked by either hero (the base Ponte is always available). A Ponte of
     * one pair ([CardDefinition.bridgePair], the Alvorada Dupla) is refused unless [pair] is exactly that pair (B5.8; today every pair is
     * Rhen and Ilsa, the default).
     */
    fun validateBridge(
        bridge: CardAbilityId,
        config: RulesetConfig,
        unlocked: Map<HeroId, Set<CardAbilityId>>? = null,
        pair: Set<HeroId> = HeroId.entries.toSet()
    ): List<String> {
        val errors = mutableListOf<String>()
        val bridgeDef = RulesetCatalogue.cardDefinitionOrNull(bridge)
        if (bridgeDef == null || bridgeDef.cardType != CardType.BRIDGE) {
            errors += "A habilidade da Ponte deve ser do tipo Ponte."
        }
        val requiredPair = bridgeDef?.bridgePair
        if (requiredPair != null && requiredPair != pair) {
            errors += "A carta de Ponte ${bridge.code} só vale para a dupla ${requiredPair.sortedBy { it.ordinal }.joinToString(" e ") { it.displayName }}."
        }
        if (bridge !in RulesetCatalogue.cardsFor(config)) {
            errors += "A carta de Ponte ${bridge.code} não existe nas regras ${config.rulesetVersion}."
        }
        // Only a collectible Ponte is unlocked by a purchase; the base Ponte is always available.
        if (unlocked != null && bridge in CollectionCatalogue.collectibleBridgeAbilities) {
            val bridgeUnlocked = unlocked.values.any { bridge in it }
            if (!bridgeUnlocked) {
                errors += "A carta de Ponte ${bridge.code} ainda não foi desbloqueada."
            }
        }
        return errors
    }

    /** The Pontes of [config] (in catalogue order) that [unlocked] lets the pair pick; the base Ponte always comes first. */
    fun availableBridges(config: RulesetConfig, unlocked: Map<HeroId, Set<CardAbilityId>>?): List<CardAbilityId> =
        RulesetCatalogue.cardsFor(config).keys.filter { validateBridge(it, config, unlocked).isEmpty() }
            .sortedBy { if (it == RulesetCatalogue.defaultBridgeAbility) 0 else 1 }

    fun require(selection: DeckSelection, config: RulesetConfig, unlocked: Map<HeroId, Set<CardAbilityId>>? = null) {
        val errors = validate(selection, config, unlocked)
        require(errors.isEmpty()) { "Deck inválido: " + errors.joinToString(" ") }
    }
}
