package com.bitirmeprojesi.trainerasistantmobile.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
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
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.AdError
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue

/**
 * AdMob (ADR 0019).
 *
 * YERLEŞİM KURALI (design-system §1): antrenman kamerası/kurulumu, giriş-kayıt,
 * misafir modu ve sohbet ekranında reklam YOK. Banner (sahip kararı 2026-09-29:
 * sayısı artırıldı) EKRAN BAŞINA TEK ve her zaman içeriğin ALTINDA, içerikle
 * örtüşmeden: ana sekmeler (`MainShell`, alt navigasyonun üstü) ve alt sayfalar
 * ([WithBanner]). Akış/liste içine serpiştirilmiyor. Geçiş reklamı antrenman
 * özeti kapanırken, süreç başına EN FAZLA bir kez.
 *
 * ONAY ÖNCE: AB/Birleşik Krallık kullanıcıları için UMP formu gösterilmeden
 * reklam isteği atılmaz (`canRequestAds`). Form gerekmiyorsa hemen geçer.
 *
 * ÖDÜLLÜ VİDEO ("Nabız+", ödeme yok): yalnız kullanıcı butona basınca gösterilir,
 * ödül butonda önceden yazılı (AdMob politikası). Ödülü sunucu verir (SSV):
 * `userId`/`customData` imzalı SSV isteğine taşınır, istemci ödül YAZMAZ.
 * Nabız+ açıkken ([plusActive]) banner ve geçiş reklamı hiç gösterilmez.
 */
object Ads {
    private const val TAG = "Ads"
    private val started = AtomicBoolean(false)
    private val interstitialShown = AtomicBoolean(false)
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    /** Nabız+ açık mı — `RewardsRepository` günceller; Compose okuyabilsin diye state. */
    var plusActive by mutableStateOf(false)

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
            { error ->
                // ★ ONAY BİLGİSİ ALINAMADI ≠ REKLAM YOK ★ AdMob'da onay mesajı
                // (GDPR) henüz yapılandırılmamışsa ya da ağ hatasında bu dala düşülür.
                // Eskiden burada durulduğu için YENİ kuran hiçbir kullanıcı reklam
                // görmüyordu. SDK yine başlatılıyor: onay gereken bölgelerde onay
                // yokken Google yalnızca kişiselleştirilmemiş "sınırlı reklam" sunar.
                // Kalıcı çözüm AdMob > Gizlilik ve mesajlar'da GDPR mesajı açmak.
                Log.w(TAG, "onay bilgisi alınamadı: ${error.message}")
                initialize(activity)
            },
        )
        // Önceki oturumdan onay varsa formu beklemeden başla.
        if (consent.canRequestAds()) initialize(activity)
    }

    private fun initialize(context: Context) {
        if (canRequestAds) return
        canRequestAds = true
        val testDevices = BuildConfig.ADMOB_TEST_DEVICE_IDS.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        MobileAds.setRequestConfiguration(RequestConfiguration.Builder().setTestDeviceIds(testDevices).build())
        MobileAds.initialize(context) {
            preloadInterstitial(context)
            preloadRewarded(context)
        }
    }

    private fun preloadRewarded(context: Context) {
        if (rewarded != null) return
        RewardedAd.load(
            context.applicationContext, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; Log.i(TAG, "ödüllü video hazır") }
                override fun onAdFailedToLoad(error: LoadAdError) { Log.i(TAG, "ödüllü video yok: ${error.message}") }
            },
        )
    }

    /** Buton "video hazırlanıyor" mu göstersin — önyükleme bitmediyse false. */
    val rewardedReady: Boolean get() = rewarded != null

    /**
     * Ödüllü videoyu gösterir; video kapanınca döner. Dönüş: izleme ödüle hak
     * kazandırdıysa `true` (ödülün kendisi SSV ile sunucuya gider).
     */
    suspend fun showRewarded(activity: Activity, rewardKey: String, userId: String): Boolean {
        val ad = rewarded ?: run { preloadRewarded(activity); return false }
        rewarded = null
        ad.setServerSideVerificationOptions(
            ServerSideVerificationOptions.Builder().setUserId(userId).setCustomData(rewardKey).build(),
        )
        return suspendCancellableCoroutine { cont ->
            var earned = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(activity)
                    if (cont.isActive) cont.resume(earned)
                }
                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadRewarded(activity)
                    if (cont.isActive) cont.resume(false)
                }
            }
            ad.show(activity) { earned = true }
        }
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
        if (plusActive) return
        val ad = interstitial ?: return
        if (activity == null || !interstitialShown.compareAndSet(false, true)) return
        interstitial = null
        ad.show(activity)
    }
}

/** Uyarlanabilir banner — genişliğe göre yükseklik AdMob'dan. Onay yoksa hiç çizilmez. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!Ads.canRequestAds || Ads.plusActive) return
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

/**
 * Alt sayfa + altında tek banner. İçerik kalan yüksekliği alır; banner içeriğin
 * üstüne binmez (AdMob: reklam içerikle örtüşmemeli).
 */
@Composable
fun WithBanner(content: @Composable (Modifier) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        content(Modifier.weight(1f))
        BannerAd(Modifier.navigationBarsPadding())
    }
}
