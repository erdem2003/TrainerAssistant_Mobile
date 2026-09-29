package com.bitirmeprojesi.trainerasistantmobile

import android.app.Application
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt'in bagimlilik grafigi buradan basliyor.
 *
 * `AndroidManifest.xml` icinde `android:name=".TrainerApp"` olarak tanimli
 * olmak zorunda; yoksa Hilt hicbir enjeksiyon yapamaz ve hata calisma
 * zamaninda cikar.
 */
@HiltAndroidApp
class TrainerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Kanal, ilk push gelmeden var olmalı: arka planda sistem bildirimi bu kanala koyuyor.
        PushNavigation.createChannels(this)
    }
}
