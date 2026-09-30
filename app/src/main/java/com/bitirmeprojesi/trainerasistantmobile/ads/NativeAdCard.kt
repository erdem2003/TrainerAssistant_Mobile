package com.bitirmeprojesi.trainerasistantmobile.ads

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.bitirmeprojesi.trainerasistantmobile.BuildConfig
import com.bitirmeprojesi.trainerasistantmobile.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Yerel (native) reklam kartı — sosyal akışta gönderiler arasında.
 *
 * AdMob politikası: "Reklam" etiketi açıkça görünür (`ad_native_card.xml`),
 * kart içerikten ayırt edilebilir, AdChoices simgesini SDK kendisi ekler.
 * Yüklenemezse (doluluk yok, birim tanımsız) HİÇ yer kaplamaz.
 *
 * Birim kimliği boşsa (release'de henüz AdMob'da "Yerel gelişmiş" birim
 * açılmadıysa) istek atılmaz.
 */
@Composable
fun NativeAdCard(modifier: Modifier = Modifier) {
    if (!Ads.canRequestAds || Ads.plusActive || BuildConfig.ADMOB_NATIVE_ID.isBlank()) return
    val context = LocalContext.current
    var ad by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(Unit) {
        var disposed = false
        AdLoader.Builder(context, BuildConfig.ADMOB_NATIVE_ID)
            .forNativeAd { loaded ->
                if (disposed) loaded.destroy() else ad = loaded
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w("Ads", "yerel reklam yüklenemedi: kod=${error.code} ${error.message}")
                }
            })
            .build()
            .loadAd(AdRequest.Builder().build())
        onDispose {
            disposed = true
            ad?.destroy()
        }
    }

    val native = ad ?: return
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx -> LayoutInflater.from(ctx).inflate(R.layout.ad_native_card, null) as NativeAdView },
        update = { view -> bind(view, native) },
    )
}

/** Listeye tek yerel reklam satırı. `key` liste içinde benzersiz olmalı. */
fun androidx.compose.foundation.lazy.LazyListScope.nativeAdItem(key: String) {
    item(key = "native-ad-$key") { NativeAdCard() }
}

private fun bind(view: NativeAdView, ad: NativeAd) {
    val headline = view.findViewById<TextView>(R.id.ad_headline)
    val body = view.findViewById<TextView>(R.id.ad_body)
    val advertiser = view.findViewById<TextView>(R.id.ad_advertiser)
    val icon = view.findViewById<ImageView>(R.id.ad_icon)
    val media = view.findViewById<MediaView>(R.id.ad_media)
    val cta = view.findViewById<Button>(R.id.ad_cta)

    headline.text = ad.headline
    view.headlineView = headline

    body.text = ad.body.orEmpty()
    body.visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
    view.bodyView = body

    advertiser.text = ad.advertiser.orEmpty()
    advertiser.visibility = if (ad.advertiser.isNullOrBlank()) View.GONE else View.VISIBLE
    view.advertiserView = advertiser

    val iconImage = ad.icon?.drawable
    icon.setImageDrawable(iconImage)
    icon.visibility = if (iconImage == null) View.GONE else View.VISIBLE
    view.iconView = icon

    media.visibility = if (ad.mediaContent == null) View.GONE else View.VISIBLE
    ad.mediaContent?.let { media.mediaContent = it }
    view.mediaView = media

    cta.text = ad.callToAction.orEmpty()
    cta.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
    view.callToActionView = cta

    view.setNativeAd(ad)
}
