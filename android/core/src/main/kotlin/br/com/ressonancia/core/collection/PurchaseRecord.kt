package br.com.ressonancia.core.collection

import br.com.ressonancia.core.shop.SkuId
import kotlinx.serialization.Serializable

/**
 * Uma compra feita pelo `Sku` (B6.4): o [purchaseId] (o mesmo de [PlayerCollection.purchaseIds]), o [skuId] e o que foi cobrado
 * ([charged], positivo; a linha `shop:{purchaseId}` do livro-razão tem o mesmo valor com o sinal trocado). É acréscimo: a posse continua
 * em [PlayerCollection.unlocked], e um registro sem a carta em `unlocked` (registro órfão) não dá direito nenhum.
 */
@Serializable
data class PurchaseRecord(val purchaseId: String, val skuId: SkuId, val charged: Int)
