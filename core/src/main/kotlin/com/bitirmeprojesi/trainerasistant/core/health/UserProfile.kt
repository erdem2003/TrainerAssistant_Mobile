package com.bitirmeprojesi.trainerasistant.core.health

/**
 * Kullanici profili — `user-service`'in veri sozlesmesi (ADR 0005).
 *
 * BURADA, `core` MODULUNDE DURUYOR (ADR 0008: saf JVM cekirdek) cunku:
 *   - [HealthMetrics] bu tipi tuketiyor ve o da burada
 *   - Android'e bagimli hicbir sey icermiyor, birim testi kolay
 *   - Tek tanim: `app` katmaninda ikinci bir "UserProfile" olsaydi ikisi zamanla
 *     ayrisir ve hangisinin dogru oldugu belirsizlesirdi
 *
 * ALANLARIN COGU `null` OLABILIR cunku kullanici hicbirini girmek ZORUNDA degil.
 * Uygulama profil olmadan da tam calisiyor; kilo yalnizca turetilmis metrikleri
 * acar. Zorunlu profil ekrani, ilk acilista kullaniciyi kaybetmenin en hizli
 * yoludur.
 *
 * OLCULER HER ZAMAN METRIK. [unitSystem] yalnizca GOSTERIMI etkiliyor; sayiyi
 * kullanicinin sectigi birimde tutmak, her tuketiciye donusum yukler ve biri
 * mutlaka unutur.
 */
data class UserProfile(
    val sex: Sex? = null,
    /**
     * Yas — dogum tarihi DEGIL.
     *
     * ★ BILINEN BEDEL ★ Bu sayi zamanla bayatlar: 25 yazan kullanici bir yil
     * sonra hala 25 gorunur. Dogum tarihi bu sorunu tanimi geregi yasamazdi.
     * Tercih bilincli: onboarding'de yas sormak tek bir cetvel hareketi, dogum
     * tarihi ise takvim secici gerektiriyordu.
     */
    val age: Int? = null,
    val weightKg: Float? = null,
    val heightCm: Float? = null,
    val goal: FitnessGoal? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    /** Gunluk tekrar hedefi. */
    val dailyGoalReps: Int = DEFAULT_DAILY_GOAL,
    /** Epoch ms. `null` ise onboarding akisi henuz tamamlanmadi. */
    val onboardingCompletedAt: Long? = null,
) {
    val onboardingCompleted: Boolean get() = onboardingCompletedAt != null

    companion object {
        /**
         * Varsayilan gunluk hedef.
         *
         * 20: yeni baslayan biri icin ulasilabilir, deneyimli biri icin dusuk ama
         * hedefi kullanici zaten degistirecek. Ulasilamayan bir varsayilan, ilk
         * gunden basarisizlik hissi verir.
         *
         * Sunucudaki karsiligi: user-service `profiles.daily_goal_reps` DEFAULT 20.
         * Iki yerde duruyor cunku Kotlin ile Python arasinda paylasilan sabit
         * mekanizmasi yok — degisirse ikisi birden degismeli.
         */
        const val DEFAULT_DAILY_GOAL = 20
    }
}

/**
 * Biyolojik cinsiyet.
 *
 * [UNSPECIFIED] ile `null` FARKLI: `null` "henuz sorulmadi", UNSPECIFIED
 * "soruldu, paylasmak istemedi". Ikisini ayirmak, onboarding'i tekrar gosterip
 * gostermeme kararini dogru vermeyi saglar.
 */
enum class Sex { FEMALE, MALE, UNSPECIFIED }

/** Figma onboarding Step3'teki dort secenek. */
enum class FitnessGoal {
    /** Strength Training for Muscle Gain */
    MUSCLE_GAIN,

    /** High-Intensity Interval Training for Fat Loss */
    FAT_LOSS_HIIT,

    /** Cardiovascular Exercise for Fat Loss */
    FAT_LOSS_CARDIO,

    /** Functional Training for Overall Fitness */
    FUNCTIONAL,
}

/** Gosterim birimi. Depolama HER ZAMAN metrik. */
enum class UnitSystem { METRIC, IMPERIAL }

/**
 * Birim donusumleri — yalnizca GOSTERIM icin.
 *
 * Katsayilar tam degerler: 1 lb = 0.45359237 kg (uluslararasi avoirdupois pound,
 * tanim geregi kesin), 1 inch = 2.54 cm (tanim geregi kesin). Yuvarlatilmis
 * katsayi kullanmak, kullanici birim degistirip geri dondugunde sayinin
 * kaymasina yol acardi.
 */
object UnitConversion {
    private const val KG_PER_LB = 0.45359237f
    private const val CM_PER_INCH = 2.54f

    fun kgToLb(kg: Float): Float = kg / KG_PER_LB
    fun lbToKg(lb: Float): Float = lb * KG_PER_LB
    fun cmToInch(cm: Float): Float = cm / CM_PER_INCH
    fun inchToCm(inch: Float): Float = inch * CM_PER_INCH
}
