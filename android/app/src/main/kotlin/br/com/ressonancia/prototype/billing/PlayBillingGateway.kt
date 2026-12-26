package br.com.ressonancia.prototype.billing

import android.app.Activity
import android.content.Context
import br.com.ressonancia.core.wave2.BillingAvailability
import br.com.ressonancia.core.wave2.BillingProductCatalogue
import br.com.ressonancia.core.wave2.BillingProductSpec
import br.com.ressonancia.core.wave2.BillingProductType
import br.com.ressonancia.core.wave2.PurchaseVerificationRequest
import br.com.ressonancia.core.wave2.ReceiptVerificationStatus
import br.com.ressonancia.prototype.online.Wave2Repository
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Integração real com Google Play Billing (`billing-ktx:7.1.1`).
 *
 * Comportamento honesto e resiliente:
 * - Quando o app é instalado fora da Play Store ou os SKUs ainda não estão publicados (conta "Não comerciante"),
 *   retorna [BillingFlowResult.PendingMerchantSetup] sem travar nem simular cobrança falsa.
 * - Quando o `ProductDetails` existe na Google Play, abre o fluxo oficial `launchBillingFlow` e valida o
 *   recibo via [Wave2Repository.verifyPurchaseWithServer] antes de confirmar (`acknowledgePurchase`) e liberar o direito.
 */
class PlayBillingGateway(
    context: Context,
    private val wave2Repository: Wave2Repository,
    private val onPurchaseVerified: (BillingFlowResult.Verified) -> Unit,
    private val onBillingStatusMessage: (String) -> Unit = {}
) : BillingGateway, PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val productDetailsCache = ConcurrentHashMap<String, ProductDetails>()
    private var activityRef: WeakReference<Activity>? = null

    @Volatile
    private var isConnected = false

    @Volatile
    private var currentAvailability: BillingAvailability = BillingAvailability.MERCHANT_PENDING

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    override val availability: BillingAvailability
        get() = currentAvailability

    fun attachActivity(activity: Activity) {
        activityRef = WeakReference(activity)
        connectIfNeeded()
    }

    fun detachActivity(activity: Activity) {
        if (activityRef?.get() === activity) activityRef = null
    }

    fun release() {
        activityRef = null
        if (billingClient.isReady) {
            runCatching { billingClient.endConnection() }
        }
        isConnected = false
    }

    private fun connectIfNeeded() {
        if (isConnected || billingClient.isReady) {
            queryAllProducts()
            return
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        isConnected = true
                        queryAllProducts()
                    } else {
                        isConnected = false
                        currentAvailability = BillingAvailability.NETWORK_UNAVAILABLE
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnected = false
                    currentAvailability = BillingAvailability.NETWORK_UNAVAILABLE
                }
            })
        }.onFailure {
            isConnected = false
            currentAvailability = BillingAvailability.MERCHANT_PENDING
        }
    }

    private fun queryAllProducts() {
        queryByType(BillingProductType.INAPP, BillingClient.ProductType.INAPP)
        queryByType(BillingProductType.SUBS, BillingClient.ProductType.SUBS)
    }

    private fun queryByType(type: BillingProductType, playType: String) {
        val specs = BillingProductCatalogue.products.filter { it.type == type }
        if (specs.isEmpty()) return
        val productList = specs.map { spec ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(spec.productId)
                .setProductType(playType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()
        billingClient.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && details.isNotEmpty()) {
                for (item in details) {
                    productDetailsCache[item.productId] = item
                }
                currentAvailability = BillingAvailability.READY
            } else if (productDetailsCache.isEmpty()) {
                currentAvailability = BillingAvailability.MERCHANT_PENDING
            }
        }
    }

    override fun listProducts(): List<BillingProductSpec> = BillingProductCatalogue.products

    override fun launchPurchase(productId: String): BillingFlowResult {
        val spec = BillingProductCatalogue.productOf(productId)
            ?: return BillingFlowResult.Failed("Produto não encontrado no catálogo comercial.")
        val details = productDetailsCache[productId]
        val activity = activityRef?.get()
        if (!billingClient.isReady || details == null || activity == null) {
            connectIfNeeded()
            return BillingFlowResult.PendingMerchantSetup(
                product = spec,
                messagePt = "${spec.titlePt} está integrado ao Google Play Billing, mas ainda não há oferta publicada " +
                    "na Play Console (aguardando ativação de conta Comerciante e publicação dos SKUs)."
            )
        }
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .apply {
                if (spec.type == BillingProductType.SUBS) {
                    val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                    if (offerToken != null) setOfferToken(offerToken)
                }
            }
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        val launchResult = billingClient.launchBillingFlow(activity, flowParams)
        return if (launchResult.responseCode == BillingClient.BillingResponseCode.OK) {
            BillingFlowResult.PendingMerchantSetup(
                product = spec,
                messagePt = "Janela da Google Play aberta. Aguardando confirmação do pagamento..."
            )
        } else {
            BillingFlowResult.Failed("Não foi possível iniciar a compra na Google Play (${launchResult.debugMessage}).")
        }
    }

    override fun restorePurchases(): List<BillingFlowResult> {
        if (!billingClient.isReady) {
            connectIfNeeded()
            return emptyList()
        }
        queryActivePurchases(BillingClient.ProductType.INAPP)
        queryActivePurchases(BillingClient.ProductType.SUBS)
        return emptyList()
    }

    private fun queryActivePurchases(productType: String) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(productType)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach(::handlePurchase)
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach(::handlePurchase)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                onBillingStatusMessage("Compra cancelada.")
            }
            else -> {
                onBillingStatusMessage("Google Play retornou: ${billingResult.debugMessage.ifBlank { "código ${billingResult.responseCode}" }}")
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val productId = purchase.products.firstOrNull() ?: return
        scope.launch {
            val verification = wave2Repository.verifyPurchaseWithServer(
                PurchaseVerificationRequest(
                    productId = productId,
                    purchaseToken = purchase.purchaseToken,
                    orderId = purchase.orderId,
                    packageName = appContext.packageName
                )
            )
            when (verification.status) {
                ReceiptVerificationStatus.VERIFIED,
                ReceiptVerificationStatus.ALREADY_CONSUMED -> {
                    acknowledgeIfNeeded(purchase)
                    val grantId = "play:${verification.serverOrderId ?: purchase.orderId ?: purchase.purchaseToken.take(24)}"
                    onPurchaseVerified(
                        BillingFlowResult.Verified(
                            productId = productId,
                            grantId = grantId,
                            messagePt = verification.messagePt
                        )
                    )
                }
                ReceiptVerificationStatus.BILLING_NOT_CONFIGURED -> {
                    onBillingStatusMessage(verification.messagePt)
                }
                ReceiptVerificationStatus.INVALID_RECEIPT -> {
                    onBillingStatusMessage(verification.messagePt)
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { }
    }
}
