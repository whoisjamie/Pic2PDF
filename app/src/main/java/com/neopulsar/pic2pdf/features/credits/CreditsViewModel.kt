package com.neopulsar.pic2pdf.features.credits

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.ads.RewardedAdManager
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CreditsScreenState(
    val currentCredits: Int = 0,
    // We could add history, timers, etc., here later
)

class CreditsViewModel(
    private val creditRepository: CreditRepository,
    private val rewardedAdManager: RewardedAdManager
) : ViewModel() {

    private val _state = MutableStateFlow(CreditsScreenState())
    val state = _state.asStateFlow()

    init {
        // Observe the credit balance from the repository
        creditRepository.creditBalance
            .onEach { balance ->
                _state.update { it.copy(currentCredits = balance) }
            }
            .launchIn(viewModelScope)

        // Pre-load a rewarded ad as soon as the ViewModel is created
        rewardedAdManager.loadAd()
    }

    /**
     * Called when the user clicks the "Watch Ad" button.
     */
    fun onWatchAdClicked(activity: Activity) {
        rewardedAdManager.showAd(activity) {
            // This is the onRewardGranted lambda. It's called by the ad manager
            // when the user has successfully watched the ad.
            grantReward()
        }
    }

    /**
     * Adds 2 credits to the user's balance.
     */
    private fun grantReward() {
        viewModelScope.launch {
            creditRepository.addCredits(2)
        }
    }
}