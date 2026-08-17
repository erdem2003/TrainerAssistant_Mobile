package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * `health-service` su takibi sozlesmesi (ADR 0010).
 *
 * MIKTAR MILILITRE VE TAMSAYI. Litre (ondalikli) da olabilirdi ama kullanici
 * bardak/sise olcusunde dusunuyor ve 250/500/750 gibi degerler ml'de tam sayi;
 * litrede 0.25 gibi ondalik olurdu ve kayan nokta yuvarlama hatasi girerdi.
 */

/** `POST /v1/water` — gunun toplamina EKLER. */
data class WaterAddRequest(
    @SerializedName("amount_ml") val amountMl: Int,
)

/** `PUT /v1/water` — gunun toplamini DOGRUDAN ayarlar (duzeltme). */
data class WaterSetRequest(
    @SerializedName("amount_ml") val amountMl: Int,
)

data class WaterDayDto(
    @SerializedName("date") val date: String,
    @SerializedName("amount_ml") val amountMl: Int,
)

data class WaterRangeDto(
    @SerializedName("days") val days: List<WaterDayDto>,
)

// --- Uyku -------------------------------------------------------------------

/**
 * `PUT /v1/sleep` — gecenin suresini AYARLAR.
 *
 * SU'DAKI GIBI BIR "ekle" UCU YOK: uyku birikimli degil, tek bir olcum.
 * Ekleme ucu olsaydi ayni geceyi iki kez kaydetmek 14 saat uretirdi.
 *
 * DAKIKA, saat degil: 7,5 saat ondalikli olurdu ve kayan nokta yuvarlama
 * hatasi girerdi. Gosterimde "7 sa 30 dk"ya cevriliyor.
 */
data class SleepSetRequest(
    @SerializedName("minutes") val minutes: Int,
)

data class SleepDayDto(
    @SerializedName("date") val date: String,
    /** `null` = kayit YOK ("girmedim"), 0 = "hic uyumadim". Ayrim korunuyor. */
    @SerializedName("minutes") val minutes: Int?,
)

data class SleepRangeDto(
    @SerializedName("days") val days: List<SleepDayDto>,
)
