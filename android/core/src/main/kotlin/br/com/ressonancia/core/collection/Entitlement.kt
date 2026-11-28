package br.com.ressonancia.core.collection

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.shop.Grant

/** De onde vem um direito (B6.3). [STORE] e [SUBSCRIPTION] são F: declaradas, nenhum caminho do código as cria nesta versão. */
enum class EntitlementSource {
    /** Carta inicial do herói, a Ponte base, a era base. */
    BASE,
    /** Carta comprada com Diamantes (está em [PlayerCollection.unlocked]). */
    DIAMONDS,
    /** Emprestada até o fim de uma jornada; só [JourneyEntitlements] devolve, nunca a coleção. */
    LOAN,
    /** 0.7.0 (B11): empréstimo temporário só de teste; nunca vira posse nem grava no save/livro-razão. */
    TEST_LOAN,
    /** Era liberada pelas regras de hoje enquanto o mundo dela não está à venda; derivada, nunca gravada. Só para [br.com.ressonancia.core.shop.WorldGrant]. */
    PILOT,
    /** F: compra em loja com moeda real. */
    STORE,
    /** F: assinatura. */
    SUBSCRIPTION
}

/** Um direito: o [grant], a [source] e, para uma compra, o [purchaseId] dela (`legacy:{code}` quando a compra não tem registro). */
data class Entitlement(val grant: Grant, val source: EntitlementSource, val purchaseId: String? = null)

/**
 * A posse, só de leitura (B6.3, revisão GD 03/11): ninguém grava um direito por aqui. O único caminho que cria posse é a compra
 * ([PlayerCollection.purchase] pelo [br.com.ressonancia.core.shop.SkuId]), que debita, desbloqueia e grava o registro no mesmo valor; todo
 * direito é derivado do estado salvo ([CollectionEntitlements], [JourneyEntitlements]).
 */
interface EntitlementStore {
    /** A fonte de [grant], ou null quando ele não é possuído. Carta: [EntitlementSource.BASE] > [EntitlementSource.DIAMONDS] > [EntitlementSource.LOAN]. */
    fun sourceOf(grant: Grant): EntitlementSource?

    /** O direito de [grant] com a fonte e o id da compra, ou null quando ele não é possuído. */
    fun entitlementOf(grant: Grant): Entitlement? = sourceOf(grant)?.let { Entitlement(grant, it) }

    fun owns(grant: Grant): Boolean = sourceOf(grant) != null

    /** As cartas que [hero] pode levar ao deck por esta posse (a base incluída; a Ponte base fica implícita, como no deck). */
    fun ownedCards(hero: HeroId): Set<CardAbilityId>
}
