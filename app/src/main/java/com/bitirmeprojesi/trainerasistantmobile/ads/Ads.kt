package com.bitirmeprojesi.trainerasistantmobile.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import com.bitirmeprojesi.trainerasistantmobile.BuildConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob (ADR 0019).
 *
 * YERLEŞİM KURALI (design-system §1): antrenman kamerası, sosyal akış ve sohbette
 * reklam YOK. Banner yalnızca İlerleme ve Geçmiş ekranlarının altında; geçiş
 * reklamı antrenman özeti kapanırken, süreç başına EN FAZLA bir kez.
 *
 * ONAY ÖNCE: AB/Birleşik Krallık kullanıcıları için UMP formu gösterilmeden
 * reklam isteği atılmaz (`canRequestAds`). Form gerekmiyorsa hemen geçer.
 */
object Ads {
    private const val TAG = "Ads"
    private val started = AtomicBoolean(false)
    private val interstitialShown = AtomicBoolean(false)
    private var interstitial: InterstitialAd? = null

    @Volatile
    var canRequestAds: Boolean = false
        private set

    /** `MainActivity.onCreate`'ten bir kez. */
    fun start(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "onay formu: ${error.message}")
                    if (consent.canRequestAds()) initialize(activity)
                }
            },
            { error -> Log.w(TAG, "onay bilgisi alınamadı: ${error.message}") },
        )
        // Önceki oturumdan onay varsa formu beklemeden başla.
        if (consent.canRequestAds()) initialize(activity)
    }

    private fun initialize(context: Context) {
        if (canRequestAds) return
        canRequestAds = true
        val testDevices = BuildConfig.ADMOB_TEST_DEVICE_IDS.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        MobileAds.setRequestConfiguration(RequestConfiguration.Builder().setTestDeviceIds(testDevices).build())
        MobileAds.initialize(context) { preloadInterstitial(context) }
    }

    private fun preloadInterstitial(context: Context) {
        if (interstitialShown.get() || interstitial != null) return
        InterstitialAd.load(
            context, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad; Log.i(TAG, "geçiş reklamı hazır") }
                override fun onAdFailedToLoad(error: LoadAdError) { Log.i(TAG, "geçiş reklamı yok: ${error.message}") }
            },
        )
    }

    /** Antrenman özeti kapanırken. Hazır değilse ya da zaten gösterildiyse hiçbir şey yapmaz. */
    fun maybeShowInterstitial(activity: Activity?) {
        val ad = interstitial ?: return
        if (activity == null || !interstitialShown.compareAndSet(false, true)) return
        interstitial = null
        ad.show(activity)
    }
}

/** Uyarlanabilir banner — genişliğe göre yükseklik AdMob'dan. Onay yoksa hiç çizilmez. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!Ads.canRequestAds) return
    val widthDp = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}
