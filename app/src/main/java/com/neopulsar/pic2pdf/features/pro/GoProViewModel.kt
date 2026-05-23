package com.neopulsar.pic2pdf.features.pro

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class GoProViewModel(
    private val billingClientWrapper: BillingClientWrapper
) : ViewModel() {

    val proProductDetails = billingClientWrapper.proProductDetails

    val isRealProUser: StateFlow<Boolean> = billingClientWrapper.isRealProUser

    val isProUser: StateFlow<Boolean> = billingClientWrapper.isProUser

    val isTrialAvailable: StateFlow<Boolean> = billingClientWrapper.isTrialAvailable

    fun onPurchaseClicked(activity: Activity) {
        proProductDetails.value?.let { productDetails ->
            billingClientWrapper.launchPurchaseFlow(activity, productDetails)
        }
    }

    fun onStartTrial() {
        billingClientWrapper.startTrial()
    }
}
