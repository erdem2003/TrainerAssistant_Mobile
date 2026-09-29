package com.bitirmeprojesi.trainerasistantmobile

import android.app.Application
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import com.bitirmeprojesi.trainerasistantmobile.ui.report.WeeklyReportAlarm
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
        // Haftalık rapor alarmı; aynı PendingIntent'le tekrar kurmak üzerine yazar.
        WeeklyReportAlarm.schedule(this)
    }
}
