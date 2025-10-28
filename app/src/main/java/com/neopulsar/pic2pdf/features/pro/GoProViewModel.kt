package com.neopulsar.pic2pdf.features.pro

import android.app.Activity
import androidx.lifecycle.ViewModel
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import kotlinx.coroutines.flow.StateFlow

class GoProViewModel(
    private val billingClientWrapper: BillingClientWrapper
) : ViewModel() {

    // Expose the product details flow directly to the UI.
    val proProductDetails = billingClientWrapper.proProductDetails

    // Expose the user's pro status flow directly to the UI.
    val isProUser: StateFlow<Boolean> = billingClientWrapper.isProUser

    /**
     * This function is called from the UI's "Buy" button.
     * It delegates the action to the billing wrapper.
     */
    fun onPurchaseClicked(activity: Activity) {
        proProductDetails.value?.let { productDetails ->
            billingClientWrapper.launchPurchaseFlow(activity, productDetails)
        }
    }
}