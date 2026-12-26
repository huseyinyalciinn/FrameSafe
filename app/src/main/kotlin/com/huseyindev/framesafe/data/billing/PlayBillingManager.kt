package com.huseyindev.framesafe.data.billing

import android.app.Activity
import android.content.Context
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
import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.domain.pro.ProPlanCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

sealed interface BillingLaunchOutcome {
    data object LaunchedGooglePlaySheet : BillingLaunchOutcome
    data class EarlyAccessPreviewReady(val plan: ProPlanCatalog) : BillingLaunchOutcome
    data object BillingUnavailable : BillingLaunchOutcome
    data object UserCanceled : BillingLaunchOutcome
}

/**
 * Official Google Play Billing v8 manager with zero-error graceful fallback:
 * - When Play Console SKUs are active, launches the native Google Play payment sheet directly.
 * - During Closed Test (`allowClosedTestPreview = true`) when SKUs are not yet published,
 *   returns `EarlyAccessPreviewReady` instead of an error screen.
 * - In Production (`allowClosedTestPreview = false`), returns `BillingUnavailable` so unpaid
 *   offline preview unlocks can never bypass Google Play Billing.
 */
class PlayBillingManager(
    context: Context,
    private val allowClosedTestPreview: Boolean = BuildConfig.ALLOW_CLOSED_TEST_PREVIEW
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val productDetailsBySku = ConcurrentHashMap<String, ProductDetails>()

    private val _livePricesBySku = MutableStateFlow<Map<String, String>>(emptyMap())
    val livePricesBySku: StateFlow<Map<String, String>> = _livePricesBySku.asStateFlow()

    private val _isPlayStoreReady = MutableStateFlow(false)
    val isPlayStoreReady: StateFlow<Boolean> = _isPlayStoreReady.asStateFlow()

    @Volatile
    private var onPlanUnlockedCallback: ((plan: ProPlanCatalog, purchaseToken: String, fromGooglePlay: Boolean) -> Unit)? = null

    private val billingClient: BillingClient? = runCatching {
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .enableAutoServiceReconnection()
            .build()
    }.getOrNull()

    fun setOnPlanUnlockedListener(
        listener: (plan: ProPlanCatalog, purchaseToken: String, fromGooglePlay: Boolean) -> Unit
    ) {
        onPlanUnlockedCallback = listener
    }

    fun connectAndRefresh() {
        val client = billingClient ?: return
        if (client.isReady) {
            queryAllProducts(client)
            queryExistingPurchases(client)
            return
        }
        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _isPlayStoreReady.value = true
                        queryAllProducts(client)
                        queryExistingPurchases(client)
                    } else {
                        _isPlayStoreReady.value = false
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isPlayStoreReady.value = false
                }
            })
        }
    }

    fun restorePurchases(onCompleted: ((foundCount: Int, billingReady: Boolean) -> Unit)? = null) {
        val client = billingClient
        if (client == null) {
            onCompleted?.invoke(0, false)
            return
        }
        if (client.isReady) {
            queryExistingPurchases(client, onCompleted)
        } else {
            connectAndRefresh()
            onCompleted?.invoke(0, false)
        }
    }

    fun launchPurchase(
        activity: Activity,
        plan: ProPlanCatalog,
        obfuscatedAccountId: String? = null
    ): BillingLaunchOutcome {
        val client = billingClient
        val details = productDetailsBySku[plan.skuId]
        if (client == null || !client.isReady || details == null) {
            return if (allowClosedTestPreview) {
                BillingLaunchOutcome.EarlyAccessPreviewReady(plan)
            } else {
                BillingLaunchOutcome.BillingUnavailable
            }
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (plan.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                ?: return if (allowClosedTestPreview) {
                    BillingLaunchOutcome.EarlyAccessPreviewReady(plan)
                } else {
                    BillingLaunchOutcome.BillingUnavailable
                }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParamsBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
        if (!obfuscatedAccountId.isNullOrBlank()) {
            flowParamsBuilder.setObfuscatedAccountId(obfuscatedAccountId)
        }
        val flowParams = flowParamsBuilder.build()

        val result = runCatching { client.launchBillingFlow(activity, flowParams) }.getOrNull()
        return when (result?.responseCode) {
            BillingClient.BillingResponseCode.OK -> BillingLaunchOutcome.LaunchedGooglePlaySheet
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(client)
                BillingLaunchOutcome.LaunchedGooglePlaySheet
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> BillingLaunchOutcome.UserCanceled
            else -> BillingLaunchOutcome.BillingUnavailable
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && !purchases.isNullOrEmpty()) {
            purchases.forEach { handlePurchase(it, notifyUi = true) }
        }
    }

    private fun queryAllProducts(client: BillingClient) {
        val subsProducts = ProPlanCatalog.entries
            .filter { it.productType == BillingClient.ProductType.SUBS }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.skuId)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }
        val inAppProducts = ProPlanCatalog.entries
            .filter { it.productType == BillingClient.ProductType.INAPP }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.skuId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }

        if (subsProducts.isNotEmpty()) {
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(subsProducts)
                .build()
            client.queryProductDetailsAsync(params) { result, detailsResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    recordProductDetails(detailsResult.productDetailsList)
                }
            }
        }
        if (inAppProducts.isNotEmpty()) {
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(inAppProducts)
                .build()
            client.queryProductDetailsAsync(params) { result, detailsResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    recordProductDetails(detailsResult.productDetailsList)
                }
            }
        }
    }

    private fun recordProductDetails(list: List<ProductDetails>) {
        if (list.isEmpty()) return
        val updatedPrices = _livePricesBySku.value.toMutableMap()
        for (details in list) {
            productDetailsBySku[details.productId] = details
            val formattedPrice = details.oneTimePurchaseOfferDetails?.formattedPrice
                ?: details.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
            if (!formattedPrice.isNullOrBlank()) {
                updatedPrices[details.productId] = formattedPrice
            }
        }
        _livePricesBySku.value = updatedPrices
    }

    private fun queryExistingPurchases(
        client: BillingClient,
        onCompleted: ((foundCount: Int, billingReady: Boolean) -> Unit)? = null
    ) {
        var found = 0
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        client.queryPurchasesAsync(subsParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                found += purchases.size
                purchases.forEach { handlePurchase(it, notifyUi = false) }
            }
            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            client.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    found += inAppPurchases.size
                    inAppPurchases.forEach { handlePurchase(it, notifyUi = false) }
                }
                onCompleted?.invoke(found, true)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase, notifyUi: Boolean) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val matchedPlan = purchase.products.firstNotNullOfOrNull { ProPlanCatalog.fromSkuId(it) } ?: return
        val client = billingClient
        if (!purchase.isAcknowledged && client != null && client.isReady) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            client.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onPlanUnlockedCallback?.invoke(matchedPlan, purchase.purchaseToken, notifyUi)
                }
            }
        } else if (purchase.isAcknowledged) {
            onPlanUnlockedCallback?.invoke(matchedPlan, purchase.purchaseToken, notifyUi)
        }
    }
}
