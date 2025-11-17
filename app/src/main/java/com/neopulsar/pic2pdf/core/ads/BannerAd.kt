package com.neopulsar.pic2pdf.core.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

// TODO: Before publishing, replace this with your real Banner Ad Unit ID from AdMob.
private const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

/**
 * A reusable Composable for displaying a standard banner ad.
 *
 * @param showAd Controls whether the ad should be displayed. This will be tied
 *               to the user's "Pro" status.
 */
@Composable
fun BannerAd(
    modifier: Modifier = Modifier,
    showAd: Boolean = true
) {
    if (showAd) {
        AndroidView(
            modifier = modifier.fillMaxWidth(),
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = BANNER_AD_UNIT_ID
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}