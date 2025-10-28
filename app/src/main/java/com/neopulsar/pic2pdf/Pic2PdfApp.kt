package com.neopulsar.pic2pdf

import android.app.Application
import androidx.work.Configuration

class Pic2PdfApp : Application(), Configuration.Provider {


    override val workManagerConfiguration: Configuration by lazy {
        Configuration.Builder()
            .build()
    }
}
