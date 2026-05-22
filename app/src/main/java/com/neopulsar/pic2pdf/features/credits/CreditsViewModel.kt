package com.neopulsar.pic2pdf.features.credits

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.ads.RewardedAdManager
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CreditsScreenState(
    val currentCredits: Int = 0,
    val resetCountdown: String = ""
)

class CreditsViewModel(
    private val creditRepository: CreditRepository,
    private val rewardedAdManager: RewardedAdManager
) : ViewModel() {

    private val _state = MutableStateFlow(CreditsScreenState())
    val state = _state.asStateFlow()

    init {
        creditRepository.creditBalance
            .onEach { balance ->
                _state.update { it.copy(currentCredits = balance) }
            }
            .launchIn(viewModelScope)

        rewardedAdManager.loadAd()
        startResetCountdown()
    }

    private fun startResetCountdown() {
        viewModelScope.launch {
            while (true) {
                val now = Calendar.getInstance()
                val midnight = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val secondsLeft = ((midnight.timeInMillis - now.timeInMillis) / 1000).coerceAtLeast(0)
                val h = secondsLeft / 3600
                val m = (secondsLeft % 3600) / 60
                val s = secondsLeft % 60
                _state.update { it.copy(resetCountdown = String.format("%02d:%02d:%02d", h, m, s)) }
                delay(1000)
            }
        }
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