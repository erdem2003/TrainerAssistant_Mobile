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
 * YERLEŞİM KURALI (sahip kararı 2026-09-29: her sayfada banner): EKRAN BAŞINA
 * TEK banner, her zaman içeriğin ALTINDA, içerikle örtüşmeden — ana sekmelerde
 * `MainShell` (alt navigasyonun üstü), diğer tüm sayfalarda `AppNavigation`.
 * İstisnalar: kamera oturumu (design-system §1), sohbet ve klavye açıkken
 * (yazma alanına bitişik reklam yanlışlıkla tıklamaya yol açar). Akış/liste
 * içine serpiştirilmiyor (akıştaki YEREL reklam hariç: "Reklam" etiketli kart,
 * `NativeAdCard`). Geçiş reklamı: antrenman özeti kapanırken, alt sayfadan ana
 * ekrana dönüşte ve sekme geçişlerinde — sıklık sınırıyla ([onPageTransition]).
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
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    /** Nabız+ açık mı — `RewardsRepository` günceller; Compose okuyabilsin diye state. */
    var plusActive by mutableStateOf(false)

    // Compose DURUMU (snapshot durumu thread-safe; @Volatile gerekmez): onay/SDK başlatma ekran çizildikten SONRA bitebiliyor; düz
    // alan olsaydı erken çizilen banner "reklam yok" dalında kalıp hiç yüklenmezdi.
    var canRequestAds: Boolean by mutableStateOf(false)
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
        if (interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(
            context.applicationContext, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad; interstitialLoading = false; Log.i(TAG, "geçiş reklamı hazır")
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false; Log.i(TAG, "geçiş reklamı yok: ${error.message}")
                }
            },
        )
    }

    // ★ SIKLIK SINIRI (sahip kararı 2026-09-29: geçiş reklamı sayısı artırıldı) ★
    // AdMob "beklenmedik/sık geçiş reklamı"nı politika ihlali sayıyor; sınırsız
    // gösterim hesabın kısıtlanmasına yol açar. Bu yüzden: iki reklam arası en az
    // MIN_GAP_MS, açılıştan sonra ilk FIRST_AD_DELAY_MS reklam yok, sayfa
    // geçişlerinde her TRANSITIONS_PER_AD geçişte bir. Kamera/kurulum ekranına
    // girerken ASLA (kullanıcı antrenmana başlıyor) — çağıran taraf seçiyor.
    // Sahip isteği (2026-09-30): daha sık. Bunun altı "aşırı geçiş reklamı" riski.
    private const val MIN_GAP_MS = 60_000L
    private const val FIRST_AD_DELAY_MS = 30_000L
    private const val TRANSITIONS_PER_AD = 2
    private val processStart = android.os.SystemClock.elapsedRealtime()
    private var lastShownAt = 0L
    private var transitions = 0
    private var interstitialLoading = false

    private fun capAllows(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        return now - processStart >= FIRST_AD_DELAY_MS && (lastShownAt == 0L || now - lastShownAt >= MIN_GAP_MS)
    }

    /** Antrenman özeti kapanırken (doğal mola). Sıklık sınırına tabi. */
    fun maybeShowInterstitial(activity: Activity?) {
        if (plusActive || activity == null || !capAllows()) return
        val ad = interstitial ?: run { preloadInterstitial(activity); return }
        interstitial = null
        lastShownAt = android.os.SystemClock.elapsedRealtime()
        transitions = 0
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = preloadInterstitial(activity)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = preloadInterstitial(activity)
        }
        ad.show(activity)
    }

    /**
     * Sayfa geçişi (alt sayfadan dönüş, sekme değişimi). Her [TRANSITIONS_PER_AD]
     * geçişte bir, sıklık sınırı izin veriyorsa geçiş reklamı.
     */
    fun onPageTransition(activity: Activity?) {
        if (plusActive || activity == null) return
        transitions++
        if (transitions >= TRANSITIONS_PER_AD) maybeShowInterstitial(activity)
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
                // Yüklenemeyen banner sessizce boş kalıyordu; sebep (birim/hesap
                // uyuşmazlığı, doluluk yok…) logda görünsün.
                adListener = object : com.google.android.gms.ads.AdListener() {
                    override fun onAdLoaded() {
                        Log.i("Ads", "banner yüklendi")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w("Ads", "banner yüklenemedi: kod=${error.code} ${error.message}")
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}
