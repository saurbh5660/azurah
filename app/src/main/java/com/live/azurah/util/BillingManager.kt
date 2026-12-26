package com.live.azurah.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.live.azurah.listener.BillingUpdatesListener

class BillingManager(context: Context, private val listener: BillingUpdatesListener) {

    val billingClient = BillingClient.newBuilder(context)
        .setListener { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                listener.onPurchasesUpdated(purchases)
            }
        }
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    // BillingClient is ready
                    Log.d("BillingDebug", "Billing connected")
                    queryAvailableProducts()
                } else {
                    Log.e("BillingDebug", "Billing setup failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d("sdsdvsdvds", "disconecteddddd")
                // Try to reconnect later
            }
        })
    }


    private fun queryAvailableProducts() {
        val params = QueryProductDetailsParams.newBuilder()
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId("bible_monthly")
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId("bible_yearly")
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId("bible_annual")
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        params.setProductList(productList)

        billingClient.queryProductDetailsAsync(params.build()) { billingResult, productDetailsResult ->
            val productDetailsList = productDetailsResult.productDetailsList
            Log.d("BillingDebug", "queryProductDetails result=${billingResult.responseCode} msg=${billingResult.debugMessage} count=${productDetailsList.size}")
            productDetailsList.forEach { pd ->
                Log.d("BillingDebug", "Product: id=${pd.productId}, title=${pd.title}, offers=${pd.subscriptionOfferDetails?.size ?: 0}")
                pd.subscriptionOfferDetails?.forEachIndexed { idx, offer ->
                    val phases = offer.pricingPhases.pricingPhaseList.joinToString(" | ") { ph ->
                        "${ph.formattedPrice} (${ph.priceAmountMicros} ${ph.priceCurrencyCode}, period=${ph.billingPeriod}, rec=${ph.recurrenceMode})"
                    }
                    Log.d("BillingDebug", "  Offer[$idx]: basePlan=${offer.basePlanId}, offerId=${offer.offerId}, token=${offer.offerToken.take(12)}..., phases=[$phases]")
                }
            }
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                listener.onProductDetailsFetched(productDetailsList)
            }
        }
    }

    fun launchBillingFlow(
        activity: Activity,
        productDetails: ProductDetails,
        selectedOfferToken: String? = null
    ) {
        val offerToken = selectedOfferToken
            ?: productDetails.subscriptionOfferDetails
                ?.firstOrNull()
                ?.offerToken

        if (offerToken == null) {
            Log.e("BillingManager", "Offer token is missing for subscription product")
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        billingClient.launchBillingFlow(activity, billingFlowParams)
    }

    fun queryExistingPurchases(onResult: (List<Purchase>) -> Unit) {
        if (!billingClient.isReady) {
            onResult(emptyList())
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchasesList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                onResult(purchasesList)
            } else {
                onResult(emptyList())
            }
        }
    }
}
