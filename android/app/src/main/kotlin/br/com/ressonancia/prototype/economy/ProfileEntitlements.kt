package br.com.ressonancia.prototype.economy

import br.com.ressonancia.core.collection.CollectionEntitlements
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.EntitlementStore
import br.com.ressonancia.core.collection.JourneyEntitlements
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyState
import br.com.ressonancia.core.shop.CardGrant

/**
 * Etapa 6 (B6.5): a posse que as telas do app leem, sempre por um [EntitlementStore] do core, nunca montada à mão.
 * - [ofCollection]: a posse do perfil ([CollectionEntitlements]: `BASE`, `DIAMONDS` e o piloto de Voltéria). É a única que a Coleção aberta
 *   pelo início, a checagem "já possuída" da compra e o "Na coleção · 3 cópias" leem; nunca vê empréstimo.
 * - [ofJourney]: a posse dentro de uma jornada ([JourneyEntitlements]: a do perfil mais o que a jornada emprestou, como `LOAN`). Só as telas
 *   daquela jornada a usam: deck antes da luta, selo "Emprestada", seletor de Ponte e o rótulo do mercador.
 */
object ProfileEntitlements {
    fun ofCollection(
        collection: PlayerCollection,
        playtestRulesEnabled: Boolean = false,
        config: br.com.ressonancia.core.content.RulesetConfig? = null
    ): CollectionEntitlements =
        CollectionEntitlements.withConfig(collection, config, playtestRulesEnabled)

    /** A posse dentro de [journey]; sem jornada, a do perfil. Empréstimos temporários de teste (B11) nunca entram na coleção nem no save. */
    fun ofJourney(
        collection: PlayerCollection,
        journey: JourneyState?,
        playtestRulesEnabled: Boolean = false,
        testLoanedCards: Set<CardAbilityId> = emptySet(),
        config: br.com.ressonancia.core.content.RulesetConfig? = null
    ): EntitlementStore {
        val base = ofCollection(collection, playtestRulesEnabled, config)
        return if (journey == null) base else JourneyEntitlements(base, journey, testLoanedCards)
    }

    /** True quando [cardId] está emprestada por esta jornada ou como empréstimo de teste e não é do perfil (a posse durável vence). */
    fun isLoaned(store: EntitlementStore, cardId: CardAbilityId): Boolean =
        store.sourceOf(CardGrant(cardId)).let { it == EntitlementSource.LOAN || it == EntitlementSource.TEST_LOAN }

    fun isTestLoaned(store: EntitlementStore, cardId: CardAbilityId): Boolean =
        store.sourceOf(CardGrant(cardId)) == EntitlementSource.TEST_LOAN
}

/**
 * O que a tela de deck recebe (B6.5 c), lido de um [EntitlementStore]: [unlocked] é a posse do perfil por herói (o mesmo
 * `PlayerCollection.unlockedFor` de antes, e o que o app informa em `JourneyState.owned`), [loaned] as cartas de herói emprestadas e não
 * possuídas, [loanedBridges] as Pontes emprestadas à dupla e não possuídas. Mesmo resultado de antes na tela: o conjunto disponível, o selo
 * "Emprestada" (emprestada e não possuída) e as Pontes do seletor não mudam (os testes de deck e os goldens provam).
 */
data class DeckOwnership(
    val unlocked: Map<HeroId, Set<CardAbilityId>>,
    val loaned: Map<HeroId, Set<CardAbilityId>> = emptyMap(),
    val loanedBridges: Set<CardAbilityId> = emptySet()
)

/**
 * [DeckOwnership] de [store]. Com [JourneyEntitlements], a posse de verdade vem da base dele (a coleção), nunca de `JourneyState.owned`;
 * o empréstimo é o que o store responde como `LOAN`. Com a posse do perfil, não há empréstimo.
 */
fun deckOwnershipOf(store: EntitlementStore): DeckOwnership {
    val base = (store as? JourneyEntitlements)?.base ?: store
    val unlocked = HeroId.entries.associateWith { base.ownedCards(it) }
    val lent = HeroId.entries.associateWith { hero -> store.ownedCards(hero).filter { ProfileEntitlements.isLoaned(store, it) }.toSet() }
    fun isBridge(id: CardAbilityId) = RulesetCatalogue.cardDefinitionOrNull(id)?.cardType == CardType.BRIDGE
    return DeckOwnership(
        unlocked = unlocked,
        loaned = lent.mapValues { (_, cards) -> cards.filterNot(::isBridge).toSet() }.filterValues { it.isNotEmpty() },
        loanedBridges = lent.values.flatten().filter(::isBridge).toSet()
    )
}
