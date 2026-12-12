package com.kookyphantom.wedgearc.billing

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

typealias ProductDetailsMap = Map<String, ProductDetails>

enum class ProPlan(
    val productId: String,
    val productType: String,
    val title: String,
    val subtitle: String,
    val fallbackPrice: String,
    val badge: String? = null,
) {
    YEARLY(
        productId = "wedgearc_pro_yearly",
        productType = BillingClient.ProductType.SUBS,
        title = "Yearly Pro",
        subtitle = "7-day free trial, then billed annually",
        fallbackPrice = "$24.99 / yr",
        badge = "Best Value",
    ),
    MONTHLY(
        productId = "wedgearc_pro_monthly",
        productType = BillingClient.ProductType.SUBS,
        title = "Monthly Pro",
        subtitle = "Flexible month-to-month focus",
        fallbackPrice = "$3.99 / mo",
    ),
    LIFETIME(
        productId = "wedgearc_pro_lifetime",
        productType = BillingClient.ProductType.INAPP,
        title = "Lifetime Unlock",
        subtitle = "Pay once, own WedgeArc Pro forever",
        fallbackPrice = "$49.99 once",
    ),
}

class WedgeArcBillingManager private constructor(context: Context) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val entitlementManager = ProEntitlementManager.getInstance(appContext)

    private val _productDetailsMap = MutableStateFlow<ProductDetailsMap>(emptyMap())
    val productDetailsMap: StateFlow<ProductDetailsMap> = _productDetailsMap.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .build()

    init {
        connectAndSync()
    }

    fun connectAndSync(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            queryAllProducts()
            queryActivePurchases(notifyUser = false)
            onConnected?.invoke()
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryAllProducts()
                    queryActivePurchases(notifyUser = false)
                    onConnected?.invoke()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Reconnects lazily on next user action.
            }
        })
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun formattedPriceFor(plan: ProPlan): String {
        val details = _productDetailsMap.value[plan.productId] ?: return plan.fallbackPrice
        return if (plan.productType == BillingClient.ProductType.SUBS) {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.lastOrNull()
                ?.formattedPrice ?: plan.fallbackPrice
        } else {
            details.oneTimePurchaseOfferDetails?.formattedPrice ?: plan.fallbackPrice
        }
    }

    fun launchPurchase(activity: Activity, plan: ProPlan) {
        if (!billingClient.isReady) {
            _statusMessage.value = "Connecting to Google Play..."
            connectAndSync {
                launchPurchaseInternal(activity, plan)
            }
            return
        }
        launchPurchaseInternal(activity, plan)
    }

    private fun launchPurchaseInternal(activity: Activity, plan: ProPlan) {
        val details = _productDetailsMap.value[plan.productId]
        if (details == null) {
            _statusMessage.value = "Play Store catalog not configured yet. Use Debug Pro Preview below to test."
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (plan.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _statusMessage.value = "Checking Google Play purchases..."
            connectAndSync {
                queryActivePurchases(notifyUser = true)
            }
            return
        }
        queryActivePurchases(notifyUser = true)
    }

    private fun queryAllProducts() {
        queryProductsByType(
            productIds = listOf(ProPlan.YEARLY.productId, ProPlan.MONTHLY.productId),
            productType = BillingClient.ProductType.SUBS,
        )
        queryProductsByType(
            productIds = listOf(ProPlan.LIFETIME.productId),
            productType = BillingClient.ProductType.INAPP,
        )
    }

    private fun queryProductsByType(productIds: List<String>, productType: String) {
        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, productDetailsResult ->
            val detailsList = productDetailsResult.productDetailsList
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val updated = _productDetailsMap.value.toMutableMap()
                detailsList.forEach { updated[it.productId] = it }
                _productDetailsMap.value = updated
            }
        }
    }

    private fun queryActivePurchases(notifyUser: Boolean) {
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inappParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { subResult, subPurchases ->
            billingClient.queryPurchasesAsync(inappParams) { inappResult, inappPurchases ->
                if (subResult.responseCode == BillingClient.BillingResponseCode.OK ||
                    inappResult.responseCode == BillingClient.BillingResponseCode.OK
                ) {
                    val allPurchases = subPurchases + inappPurchases
                    val hasActivePro = allPurchases.any {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                    }
                    allPurchases.filter {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged
                    }.forEach(::acknowledge)

                    entitlementManager.setVerifiedPro(hasActivePro)
                    if (notifyUser) {
                        _statusMessage.value = if (hasActivePro) {
                            "WedgeArc Pro restored!"
                        } else {
                            "No previous Pro purchases found on this account."
                        }
                    }
                }
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        if (!purchase.isAcknowledged) {
                            acknowledge(purchase)
                        }
                        entitlementManager.setVerifiedPro(true)
                        _statusMessage.value = "Welcome to WedgeArc Pro!"
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _statusMessage.value = null
            }
            else -> {
                _statusMessage.value = "Purchase could not be completed (${result.debugMessage})."
            }
        }
    }

    private fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { _ -> }
    }

    companion object {
        @Volatile
        private var instance: WedgeArcBillingManager? = null

        fun getInstance(context: Context): WedgeArcBillingManager {
            return instance ?: synchronized(this) {
                instance ?: WedgeArcBillingManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
