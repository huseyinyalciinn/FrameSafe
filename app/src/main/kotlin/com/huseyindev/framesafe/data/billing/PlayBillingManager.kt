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
import com.huseyindev.framesafe.domain.pro.ProgressiveEliteCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class LivePlanOffer(
    val recurringFormattedPrice: String,
    val freeTrialDays: Int? = null,
    val offerToken: String? = null
)

sealed interface BillingLaunchOutcome {
    data object LaunchedGooglePlaySheet : BillingLaunchOutcome
    data class EarlyAccessPreviewReady(val plan: ProPlanCatalog) : BillingLaunchOutcome
    data object BillingUnavailable : BillingLaunchOutcome
    data object UserCanceled : BillingLaunchOutcome
    data object AlreadyOwned : BillingLaunchOutcome
}

class PlayBillingManager(
    context: Context,
    private val allowClosedTestPreview: Boolean = BuildConfig.ALLOW_CLOSED_TEST_PREVIEW
) : PurchasesUpdatedListener {

    private data class OwnedPlan(
        val plan: ProPlanCatalog,
        val purchase: Purchase
    )

    private val appContext = context.applicationContext
    private val productDetailsBySku = ConcurrentHashMap<String, ProductDetails>()
    private val activeSubsTokenBySku: ConcurrentHashMap<String, String> = ConcurrentHashMap()
    private val catalogLock = Any()
    private val subscriptionLock = Any()
    private val catalogRevision = AtomicLong(0L)
    private val purchaseRevision = AtomicLong(0L)

    private val _liveOffersBySku = MutableStateFlow<Map<String, LivePlanOffer>>(emptyMap())
    val liveOffersBySku: StateFlow<Map<String, LivePlanOffer>> = _liveOffersBySku.asStateFlow()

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
            _isPlayStoreReady.value = true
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
        }.onFailure {
            _isPlayStoreReady.value = false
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
        val (details, selectedOfferToken) = synchronized(catalogLock) {
            productDetailsBySku[plan.skuId] to liveOffersBySku.value[plan.skuId]?.offerToken
        }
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
            val offerToken = selectedOfferToken?.takeIf { it.isNotBlank() }
                ?: details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                    ?.takeIf { it.isNotBlank() }
                ?: return if (allowClosedTestPreview) {
                    BillingLaunchOutcome.EarlyAccessPreviewReady(plan)
                } else {
                    BillingLaunchOutcome.BillingUnavailable
                }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParamsBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))

        if (plan.productType == BillingClient.ProductType.SUBS) {
            val oldToken = synchronized(subscriptionLock) {
                activeSubsTokenBySku.entries
                    .filter { (skuId, token) ->
                        skuId != plan.skuId && token.isNotBlank() &&
                            ProPlanCatalog.fromSkuId(skuId)?.isSubscription == true
                    }
                    .sortedBy { it.key }
                    .firstOrNull()?.value
            }
            if (oldToken != null) {
                val updateParams = BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                    .setOldPurchaseToken(oldToken)
                    .setSubscriptionReplacementMode(
                        BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.WITH_TIME_PRORATION
                    )
                    .build()
                flowParamsBuilder.setSubscriptionUpdateParams(updateParams)
            }
        }

        if (!obfuscatedAccountId.isNullOrBlank()) {
            flowParamsBuilder.setObfuscatedAccountId(obfuscatedAccountId)
        }
        val result = runCatching {
            client.launchBillingFlow(activity, flowParamsBuilder.build())
        }.getOrNull()
        return when (result?.responseCode) {
            BillingClient.BillingResponseCode.OK -> BillingLaunchOutcome.LaunchedGooglePlaySheet
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(client)
                BillingLaunchOutcome.AlreadyOwned
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> BillingLaunchOutcome.UserCanceled
            else -> BillingLaunchOutcome.BillingUnavailable
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        val client = billingClient ?: return
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val purchased = purchases.orEmpty().filter {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (purchased.isNotEmpty()) {
                    queryExistingPurchases(client, recentPurchases = purchased)
                    queryAllProducts(client)
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(client)
            }
        }
    }

    private fun queryAllProducts(client: BillingClient) {
        val revision = catalogRevision.incrementAndGet()
        for (productType in listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP)) {
            val products = ProPlanCatalog.entries
                .filter { it.productType == productType }
                .map { plan ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(plan.skuId)
                        .setProductType(productType)
                        .build()
                }
            if (products.isEmpty()) continue
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(products)
                .build()
            client.queryProductDetailsAsync(params) { result, detailsResult ->
                val details = if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    detailsResult.productDetailsList
                } else {
                    emptyList()
                }
                recordProductDetails(productType, details, revision)
            }
        }
    }

    private fun recordProductDetails(
        productType: String,
        list: List<ProductDetails>,
        revision: Long
    ) {
        val requestedSkus = ProPlanCatalog.entries
            .filter { it.productType == productType }
            .map { it.skuId }
            .toSet()
        val validDetails = mutableMapOf<String, ProductDetails>()
        val offers = mutableMapOf<String, LivePlanOffer>()

        for (details in list) {
            if (details.productId !in requestedSkus || details.productType != productType) continue
            val offer = when (productType) {
                BillingClient.ProductType.SUBS -> selectSubscriptionOffer(details)
                BillingClient.ProductType.INAPP -> {
                    details.oneTimePurchaseOfferDetails
                        ?.takeIf { it.priceAmountMicros > 0L && it.formattedPrice.isNotBlank() }
                        ?.let { LivePlanOffer(recurringFormattedPrice = it.formattedPrice) }
                }
                else -> null
            } ?: continue
            validDetails[details.productId] = details
            offers[details.productId] = offer
        }

        val prices = offers.mapValues { it.value.recurringFormattedPrice }
        synchronized(catalogLock) {
            if (revision != catalogRevision.get()) return
            requestedSkus.forEach { productDetailsBySku.remove(it) }
            productDetailsBySku.putAll(validDetails)
            _liveOffersBySku.update { current -> (current - requestedSkus) + offers }
            _livePricesBySku.update { current -> (current - requestedSkus) + prices }
        }
    }

    private fun selectSubscriptionOffer(details: ProductDetails): LivePlanOffer? {
        var baseOffer: LivePlanOffer? = null
        for (offer in details.subscriptionOfferDetails.orEmpty()) {
            if (offer.offerToken.isBlank()) continue
            val phases = offer.pricingPhases.pricingPhaseList
            val recurring = phases.lastOrNull()?.takeIf {
                it.priceAmountMicros > 0L &&
                    it.recurrenceMode != ProductDetails.RecurrenceMode.NON_RECURRING &&
                    it.formattedPrice.isNotBlank()
            } ?: continue
            val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
            val selected = LivePlanOffer(
                recurringFormattedPrice = recurring.formattedPrice,
                freeTrialDays = ProgressiveEliteCatalog.parseIso8601PeriodDays(trial?.billingPeriod),
                offerToken = offer.offerToken
            )
            if (trial != null) return selected
            if (offer.offerId == null && baseOffer == null) {
                baseOffer = selected
            }
        }
        return baseOffer
    }

    private fun queryExistingPurchases(
        client: BillingClient,
        onCompleted: ((foundCount: Int, billingReady: Boolean) -> Unit)? = null,
        recentPurchases: List<Purchase> = emptyList()
    ) {
        val revision = purchaseRevision.incrementAndGet()
        val recentTokens = recentPurchases.map { it.purchaseToken }.toSet()
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        client.queryPurchasesAsync(subsParams) { subsResult, subsPurchases ->
            val subsReady = subsResult.responseCode == BillingClient.BillingResponseCode.OK
            val subscriptions = if (subsReady) {
                matchPurchasedPlans(subsPurchases, BillingClient.ProductType.SUBS)
            } else {
                emptyList()
            }

            // Only a successful SUBS query may replace the active subscription token map.
            if (subsReady) {
                synchronized(subscriptionLock) {
                    if (revision == purchaseRevision.get()) {
                        activeSubsTokenBySku.clear()
                        subscriptions.sortedBy { it.purchase.purchaseTime }.forEach { owned ->
                            activeSubsTokenBySku[owned.plan.skuId] = owned.purchase.purchaseToken
                        }
                    }
                }
            }

            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            client.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                val inAppReady = inAppResult.responseCode == BillingClient.BillingResponseCode.OK
                val oneTimePurchases = if (inAppReady) {
                    matchPurchasedPlans(inAppPurchases, BillingClient.ProductType.INAPP)
                } else {
                    emptyList()
                }
                val recent = matchPurchasedPlans(recentPurchases)
                val owned = (subscriptions + oneTimePurchases + recent)
                    .distinctBy { it.plan.skuId to it.purchase.purchaseToken }
                val foundCount = owned.map { it.purchase.purchaseToken }.distinct().size

                acknowledgeAndReportHighest(client, owned) { confirmed ->
                    if (revision == purchaseRevision.get()) {
                        val highestTier = ProgressiveEliteCatalog.highestTierOf(
                            confirmed.map { it.plan.targetTier }
                        )
                        val winner = confirmed
                            .filter { it.plan.targetTier == highestTier }
                            .maxWithOrNull(
                                compareBy<OwnedPlan> { it.purchase.purchaseToken in recentTokens }
                                    .thenBy { it.purchase.purchaseTime }
                            )
                        if (winner != null) {
                            onPlanUnlockedCallback?.invoke(
                                winner.plan,
                                winner.purchase.purchaseToken,
                                winner.purchase.purchaseToken in recentTokens
                            )
                        }
                    }
                    onCompleted?.invoke(foundCount, subsReady && inAppReady)
                }
            }
        }
    }

    private fun matchPurchasedPlans(
        purchases: List<Purchase>,
        productType: String? = null
    ): List<OwnedPlan> {
        return purchases.flatMap { purchase ->
            if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED ||
                purchase.purchaseToken.isBlank()
            ) {
                emptyList()
            } else {
                purchase.products.mapNotNull { skuId ->
                    val plan = ProPlanCatalog.fromSkuId(skuId) ?: return@mapNotNull null
                    if (productType != null && plan.productType != productType) {
                        return@mapNotNull null
                    }
                    OwnedPlan(plan, purchase)
                }
            }
        }
    }

    private fun acknowledgeAndReportHighest(
        client: BillingClient,
        owned: List<OwnedPlan>,
        onConfirmed: (List<OwnedPlan>) -> Unit
    ) {
        val byToken = owned.groupBy { it.purchase.purchaseToken }
        if (byToken.isEmpty()) {
            onConfirmed(emptyList())
            return
        }

        val lock = Any()
        val confirmed = mutableListOf<OwnedPlan>()
        var remaining = byToken.size

        fun finish(plans: List<OwnedPlan>, accepted: Boolean) {
            val completed = synchronized(lock) {
                if (accepted) confirmed.addAll(plans)
                remaining -= 1
                if (remaining == 0) confirmed.toList() else null
            }
            if (completed != null) onConfirmed(completed)
        }

        for ((token, plans) in byToken) {
            if (plans.any { it.purchase.isAcknowledged }) {
                finish(plans, true)
            } else if (client.isReady) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()
                client.acknowledgePurchase(ackParams) { ackResult ->
                    finish(plans, ackResult.responseCode == BillingClient.BillingResponseCode.OK)
                }
            } else {
                finish(plans, false)
            }
        }
    }
}
