package br.com.ressonancia.prototype.billing

import br.com.ressonancia.core.wave2.BillingAvailability
import br.com.ressonancia.core.wave2.BillingProductCatalogue
import br.com.ressonancia.core.wave2.BillingProductSpec

sealed class BillingFlowResult {
    data class Verified(val productId: String, val grantId: String, val messagePt: String) : BillingFlowResult()
    data class PendingMerchantSetup(val product: BillingProductSpec, val messagePt: String) : BillingFlowResult()
    data class Failed(val messagePt: String) : BillingFlowResult()
}

/**
 * Fronteira de cobrança real (Onda 2):
 * permite plugar o `BillingClient` da Google Play (`billing-ktx`) assim que a conta na Play Console
 * mudar de "Não comerciante" para "Comerciante" e `PRIVACIDADE.html` for publicada.
 */
interface BillingGateway {
    val availability: BillingAvailability
    fun listProducts(): List<BillingProductSpec>
    fun launchPurchase(productId: String): BillingFlowResult
    fun restorePurchases(): List<BillingFlowResult>
}

/**
 * Implementação segura e honesta para builds sem credencial comercial ativa:
 * exibe os produtos, preços sugeridos e regras ECA Digital, sem jamais simular cobrança falsa.
 */
class LocalReadinessBillingGateway : BillingGateway {
    override val availability: BillingAvailability = BillingAvailability.MERCHANT_PENDING

    override fun listProducts(): List<BillingProductSpec> = BillingProductCatalogue.products

    override fun launchPurchase(productId: String): BillingFlowResult {
        val product = BillingProductCatalogue.productOf(productId)
            ?: return BillingFlowResult.Failed("Produto não encontrado no catálogo comercial.")
        return BillingFlowResult.PendingMerchantSetup(
            product = product,
            messagePt = "${product.titlePt} está pronto para integração com a Google Play. " +
                "Ativação de cobrança aguarda mudança da conta na Play Console para Comerciante e publicação da Política de Privacidade."
        )
    }

    override fun restorePurchases(): List<BillingFlowResult> = emptyList()
}
