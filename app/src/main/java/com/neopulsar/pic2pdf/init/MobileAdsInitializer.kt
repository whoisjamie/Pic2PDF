package com.neopulsar.pic2pdf.init

import android.content.Context
import androidx.startup.Initializer
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MobileAdsInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        // Initialize on IO thread to avoid blocking the main thread during startup.
        // AdMob is ready before the first ad is requested (which happens after navigation).
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(context) {}
        }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
