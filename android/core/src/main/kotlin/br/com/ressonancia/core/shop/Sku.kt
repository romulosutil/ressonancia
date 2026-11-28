package br.com.ressonancia.core.shop

import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.model.CardAbilityId
import kotlinx.serialization.Serializable

/**
 * Id estável de um [Sku] (B6.1): `card:{code}`, `pack:{eraId}:{hero}` ou `world:{eraId}`, montado só por [ShopCatalogue]. O `{code}` é o
 * mesmo [CardAbilityId.code] que o livro-razão já escreve em `"carta:{code}"`; `{hero}` é o [br.com.ressonancia.core.model.HeroId] em
 * minúsculas. Serializado como texto puro no [br.com.ressonancia.core.collection.PurchaseRecord].
 */
@Serializable
@JvmInline
value class SkuId(val value: String) {
    override fun toString(): String = value
}

/** O que um [Sku] vende (arquitetura §4). Nesta versão só [CARD], [THEME_PACK] e [WORLD] têm `Sku`; os outros são F. */
enum class SkuKind {
    CARD,
    THEME_PACK,
    WORLD,
    /** F: personagem (Diamante nunca compra personagem). */
    CHARACTER,
    /** F: cosmético e variante visual. */
    COSMETIC,
    /** F: assinatura do Narrador. */
    NARRATOR_SUBSCRIPTION
}

/**
 * O preço de um [Sku], numa moeda só (modelo 0.3 §1.4): ou [Diamonds] (carta avulsa), ou [RealMoney] (pacote e mundo; F, sem cobrança
 * nesta versão).
 */
sealed interface SkuPrice {
    /** Preço de catálogo em Diamantes ([br.com.ressonancia.core.content.CollectionCatalogue.CARD_PRICE]); o cobrado vem de [Sku.chargeFor]. */
    data class Diamonds(val amount: Int) : SkuPrice

    /** Moeda real. [priceCents] null = preço T, ainda não aprovado pelo autor. */
    data class RealMoney(val priceCents: Int?) : SkuPrice
}

/**
 * O que um [Sku] dá (B6.1). Só existem estas duas variantes: nada sorteado, variável ou "uma carta entre N" (sem aleatoriedade paga,
 * modelo 0.3 §1.4; cartas-mundos §5.4).
 */
sealed interface Grant

/** As 3 cópias de [cardId]. Uma Ponte vale para os dois heróis, como [PlayerCollection.unlock]. */
data class CardGrant(val cardId: CardAbilityId) : Grant

/** O acesso à era [eraId] ([br.com.ressonancia.core.content.EraCatalogue]). */
data class WorldGrant(val eraId: String) : Grant

/**
 * Uma coisa vendável do catálogo (B6.1). Só [ShopCatalogue] constrói um `Sku` (construtor e `copy` internos): nenhum código fora do core
 * monta um `Sku` vendável nem liga [onSale] (B6.7). [eraId] é a era do conteúdo (null = nenhuma); [contentsPt] lista tudo o que [grants]
 * dá (conteúdo listado, cartas-mundos §6.1).
 */
@ConsistentCopyVisibility
data class Sku internal constructor(
    val id: SkuId,
    val kind: SkuKind,
    val grants: List<Grant>,
    val price: SkuPrice,
    val eraId: String?,
    val contentsPt: String,
    val onSale: Boolean
) {
    /** A carta de um `Sku` [SkuKind.CARD] (o único grant dele); null para pacote e mundo. */
    val cardId: CardAbilityId?
        get() = if (kind == SkuKind.CARD) (grants.singleOrNull() as? CardGrant)?.cardId else null

    /**
     * O que [collection] pagaria agora por este `Sku`, ou null quando ele não se compra com Diamantes ([onSale] falso, [SkuPrice.RealMoney],
     * pacote ou mundo). O valor vem de [PlayerCollection.nextPriceFor], o mesmo da loja de hoje (a primeira compra do perfil sai a
     * [br.com.ressonancia.core.content.CollectionCatalogue.FIRST_PURCHASE_PRICE]).
     */
    fun chargeFor(collection: PlayerCollection): Int? {
        if (!onSale || price !is SkuPrice.Diamonds) return null
        val card = cardId ?: return null
        return collection.nextPriceFor(card)
    }
}
