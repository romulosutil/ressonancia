package br.com.ressonancia.core.collection

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyState
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.core.shop.Grant
import br.com.ressonancia.core.shop.WorldGrant

/**
 * A posse dentro de uma jornada (B6.5): a de [base] (a coleção) mais o que [journey] emprestou ([JourneyState.loaned] e
 * [JourneyState.loanedBridges]) como [EntitlementSource.LOAN], além do empréstimo temporário de teste ([testLoanedCards],
 * [EntitlementSource.TEST_LOAN], nunca persistido). Só as telas daquela jornada a usam: deck antes da luta, selo
 * "Emprestada", seletor de Ponte e o rótulo do mercador. A posse de verdade vem sempre de [base], nunca de [JourneyState.owned] (uma
 * cópia do que o app informou). A checagem "já possuída" da compra nunca lê daqui: o empréstimo não esconde o botão de compra (B6.5 b).
 */
class JourneyEntitlements(
    val base: EntitlementStore,
    val journey: JourneyState,
    val testLoanedCards: Set<CardAbilityId> = emptySet()
) : EntitlementStore {

    override fun sourceOf(grant: Grant): EntitlementSource? = base.sourceOf(grant) ?: when (grant) {
        is CardGrant -> when {
            isLoaned(grant.cardId) -> EntitlementSource.LOAN
            isTestLoaned(grant.cardId) -> EntitlementSource.TEST_LOAN
            else -> null
        }
        is WorldGrant -> null
    }

    override fun entitlementOf(grant: Grant): Entitlement? =
        base.entitlementOf(grant) ?: sourceOf(grant)?.let { Entitlement(grant, it) }

    /**
     * O que [hero] pode levar ao deck desta jornada: a posse de [base] mais as cartas emprestadas a ele (jornada ou teste) e as Pontes
     * emprestadas à dupla (o mesmo conjunto que o deck antes da luta, `JourneyDirector.availableAbilities`, valida).
     */
    override fun ownedCards(hero: HeroId): Set<CardAbilityId> =
        base.ownedCards(hero) + journey.loanedFor(hero) + journey.loanedBridges +
            testLoanedCards.filter { card ->
                val owner = CollectionCatalogue.ownerOf(card)
                owner == null || owner == hero
            }

    private fun isLoaned(cardId: CardAbilityId): Boolean = journey.loaned.values.any { cardId in it } || cardId in journey.loanedBridges

    fun isTestLoaned(cardId: CardAbilityId): Boolean = cardId in testLoanedCards
}
