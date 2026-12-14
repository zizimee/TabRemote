package com.tabremote.hid

import android.app.Activity
import android.content.Context
import android.widget.Toast
import com.android.billingclient.api.*

class BillingManager(
    private val context: Context,
    private val onProStatusChanged: (Boolean) -> Unit
) : PurchasesUpdatedListener {

    private val prefs = context.getSharedPreferences("pro_billing_prefs", Context.MODE_PRIVATE)

    companion object {
        const val PRODUCT_LIFETIME = "tabremote_pro_lifetime"
        const val PRODUCT_YEARLY = "tabremote_pro_yearly"
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases()
        .build()

    init {
        if (prefs.getBoolean("is_pro_cached", false)) {
            onProStatusChanged(true)
        }
        startConnection()
    }

    private fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryActivePurchases()
                }
            }
            override fun onBillingServiceDisconnected() {
                // 다음 액션 시 재연결 시도
            }
        })
    }

    fun queryActivePurchases() {
        if (!billingClient.isReady) return

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { _, inappList ->
            val hasLifetime = inappList.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            if (hasLifetime) {
                unlockPro(inappList.first())
                return@queryPurchasesAsync
            }

            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
            ) { _, subsList ->
                val hasSub = subsList.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                if (hasSub) {
                    unlockPro(subsList.first())
                }
            }
        }
    }

    fun launchPurchaseFlow(activity: Activity, useSubscription: Boolean = false) {
        if (!billingClient.isReady) {
            Toast.makeText(context, "Google Play 결제 모듈 연결 중입니다. 잠시 후 다시 시도해 주세요.", Toast.LENGTH_SHORT).show()
            startConnection()
            return
        }

        val productId = if (useSubscription) PRODUCT_YEARLY else PRODUCT_LIFETIME
        val productType = if (useSubscription) BillingClient.ProductType.SUBS else BillingClient.ProductType.INAPP

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(productType)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder().setProductList(productList).build()
        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && productDetailsList.isNotEmpty()) {
                val productDetails = productDetailsList[0]
                val builder = BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)

                if (useSubscription) {
                    val offerToken = productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken
                    if (offerToken != null) builder.setOfferToken(offerToken)
                }

                val flowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(builder.build()))
                    .build()

                billingClient.launchBillingFlow(activity, flowParams)
            } else {
                activity.runOnUiThread {
                    Toast.makeText(context, "스토어 상품 정보를 불러올 수 없습니다. (Console 상품 등록 필요)", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            startConnection()
        }
        queryActivePurchases()
        Toast.makeText(context, "구매 내역을 확인하고 있습니다...", Toast.LENGTH_SHORT).show()
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    unlockPro(purchase)
                }
            }
        }
    }

    private fun unlockPro(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) {}
        }
        prefs.edit().putBoolean("is_pro_cached", true).apply()
        onProStatusChanged(true)
    }
}
