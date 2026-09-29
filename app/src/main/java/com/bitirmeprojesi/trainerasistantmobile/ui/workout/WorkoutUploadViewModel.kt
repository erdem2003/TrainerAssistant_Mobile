package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.pose.PersonalCalibration
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/**
 * Antrenmani sunucuya yazar.
 *
 * BASARISIZ KAYIT ATILMIYOR, ELDE TUTULUYOR. ADR 0009 ile yerel veritabani
 * kaldirildi; ag yoksa kaydi diske yazacak bir yer de yok. Ama kullanici
 * antrenmanini bitirmisken "gonderilemedi, veri gitti" demek kabul edilemez.
 *
 * Bu yuzden basarisiz kayit BELLEKTE tutuluyor ve kullaniciya tekrar deneme
 * sunuluyor. Uygulama tamamen kapatilirsa kayit yine kaybolur — bu bilinen ve
 * kabul edilmis sinir. Kalici kuyruk icin yerel depolama gerekir ve o, ADR
 * 0009'un yeniden tartisilmasi demek.
 */
@HiltViewModel
class WorkoutUploadViewModel @Inject constructor(
    private val repository: WorkoutRepository,
    private val planRepository: PlanRepository,
    private val userRepository: UserRepository,
    private val featureRepository: FeatureRepository,
    private val socialRepository: SocialRepository,
) : ViewModel() {

    // --- Sosyal paylaşım (ADR 0014 Faz S4, ADR 0015 Faz S11) --------------------
    //
    // `WorkoutSummarySheet`'in AYNI antrenman özetinde sunduğu ikinci "paylaş" —
    // `ShareCardDialog`'un (cihazda PNG) yaptığı şeyden FARKLI: bu, `social-
    // service`'e gerçek bir gönderi açıyor. `lastSetClips` yalnızca canlı
    // oturumdayken (bu ViewModel'in ömrü boyunca) bellekte olduğu için klip
    // seçeneği SADECE bu ekrandan sunulabiliyor — geçmiş antrenmanlarda
    // (`WorkoutDetailScreen`) klip verisi zaten yok (bkz. o ekranın KDoc'u).

    var sharingToFeed by mutableStateOf(false)
        private set
    var sharedToFeed by mutableStateOf(false)
        private set
    var shareToFeedError by mutableStateOf<String?>(null)
        private set

    fun shareToFeed(workoutId: String, note: String, clip: RepClip?) {
        if (sharingToFeed || sharedToFeed) return
        sharingToFeed = true
        shareToFeedError = null

        viewModelScope.launch {
            val postId = UUID.randomUUID().toString()
            when (val postResult = socialRepository.createPost(postId, workoutId, note)) {
                is ApiResult.Success -> {
                    if (clip != null) {
                        // Klip yüklemesi BAŞARISIZ olsa bile gönderi zaten
                        // paylaşıldı — kullanıcının antrenman kartını
                        // paylaşma isteği klip olmadan da yerine gelmiş sayılır.
                        socialRepository.uploadClip(postId, clip)
                    }
                    sharedToFeed = true
                }
                is ApiResult.Failure ->
                    shareToFeedError = if (postResult.code == "UNPROCESSABLE") {
                        "Paylaşmak için önce Sosyal sekmesinden kullanıcı adı almalısın."
                    } else {
                        "Paylaşılamadı, tekrar dene."
                    }
                is ApiResult.NetworkError ->
                    shareToFeedError = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
            }
            sharingToFeed = false
        }
    }

    fun dismissShareToFeedError() {
        shareToFeedError = null
    }

    sealed interface UploadState {
        data object Idle : UploadState
        data object Sending : UploadState
        data class Saved(val totalSets: Int, val totalReps: Int, val personalRecord: Boolean = false) : UploadState
        /** [canRetry] false ise tekrar denemek duzeltmez (ornegin gecersiz veri). */
        data class Failed(val message: String, val canRetry: Boolean) : UploadState
    }

    var state by mutableStateOf<UploadState>(UploadState.Idle)
        private set

    /**
     * Bu antrenmanla gunun programi TAMAMLANDIYSA dolu olur.
     *
     * `null` = kutlanacak bir sey yok. Ekran bunu gozleyip Success sayfasina
     * geciyor; tetikleme mantiginin composable'da degil burada olmasi, ekran
     * dondurulup yeniden olusturuldugunda kutlamanin tekrar tetiklenmesini
     * engelliyor (ViewModel yasiyor, composable olmuyor).
     */
    var planCompletion by mutableStateOf<PlanCompletion?>(null)
        private set

    /** Kutlama verisi — Success ekranindaki ozet satiri icin. */
    data class PlanCompletion(val totalReps: Int)

    /**
     * ★ ANTRENMAN ONCESI PROGRAM DURUMU ★
     *
     * Ekran acilirken okunuyor ve yukleme sonrasi durumla karsilastiriliyor.
     * `null` = henuz okunamadi.
     *
     * NEDEN ONCESI-SONRASI KARSILASTIRMASI GEREKIYOR:
     * Yalnizca "yuklemeden sonra program tamam mi" diye bakilsaydi, hedefini
     * zaten doldurmus bir kullanici o gun yaptigi HER ekstra antrenmanda kutlama
     * ekrani gorurdu. Kutlama, tamamlanma ANINA ait.
     */
    private var planCompletedBefore: Boolean? = null

    /**
     * Profil kilosu — kalori tahmininin girdisi.
     *
     * `null` KALABILIR ve bu normal: kullanici kilosunu girmek zorunda degil
     * (`UserProfile` alanlarinin cogu opsiyonel). O durumda kalori HIC
     * gosterilmiyor; varsayilan bir kilo atamak hayali bir sayi uretirdi.
     */
    var weightKg by mutableStateOf<Float?>(null)
        private set

    /** Gonderilemeyen kayit. Tekrar denemek icin saklaniyor. */
    private var pending: WorkoutRecord? = null

    /**
     * Antrenman ekrani acilirken cagrilir.
     *
     * HATASI YUTULUYOR: program durumu okunamazsa `planCompletedBefore` `null`
     * kalir ve kutlama HIC tetiklenmez. Yanlis zamanda kutlama gostermekten
     * iyidir — kullanici bir kutlamayi kacirdigini bilmez ama hak etmedigi bir
     * kutlamayi fark eder.
     */
    fun capturePlanState() {
        if (planCompletedBefore != null) return
        viewModelScope.launch {
            val result = planRepository.day(LocalDate.now())
            if (result is ApiResult.Success) {
                planCompletedBefore = result.data.completed
            }
        }
    }

    /**
     * Kaloriyi hesaplayabilmek icin profili okur.
     *
     * HATASI YUTULUYOR: kilo gelmezse kalori gosterilmez, ama antrenman
     * ekraninin geri kalani calismaya devam eder. Kamera ekraninda ag hatasi
     * gostermek, kullanicinin o an yapamayacagi bir sey icin dikkatini calmak
     * olurdu.
     */
    fun loadWeight() {
        if (weightKg != null) return
        viewModelScope.launch {
            (userRepository.getProfile() as? ApiResult.Success)?.let {
                weightKg = it.data.weightKg
            }
        }
    }

    /** Success ekranina gecildikten sonra; ayni kutlama iki kez acilmasin. */
    fun consumePlanCompletion() {
        planCompletion = null
    }

    private fun checkPlanCompletion() {
        val before = planCompletedBefore ?: return
        if (before) return

        viewModelScope.launch {
            val result = planRepository.day(LocalDate.now())
            if (result is ApiResult.Success && result.data.completed) {
                planCompletedBefore = true
                planCompletion = PlanCompletion(
                    totalReps = result.data.items.sumOf { it.doneReps },
                )
            }
        }
    }

    fun upload(record: WorkoutRecord) {
        pending = record
        send(record)
    }

    fun retry() {
        pending?.let(::send)
    }

    /** Kullanici hatayi kapatti; kaydi birakiyoruz. */
    fun dismiss() {
        pending = null
        state = UploadState.Idle
    }

    private fun send(record: WorkoutRecord) {
        if (state is UploadState.Sending) return
        state = UploadState.Sending

        viewModelScope.launch {
            state = when (val result = repository.upload(record)) {
                is ApiResult.Success -> {
                    pending = null
                    // Kayit sunucuda; artik programin tamamlandigi sorulabilir.
                    // Once kaydin yazilmasi SART: daha once sorsak sunucu bu
                    // antrenmanin tekrarlarini henuz saymamis olurdu.
                    checkPlanCompletion()
                    UploadState.Saved(result.data.totalSets, result.data.totalReps, result.data.personalRecord)
                }

                is ApiResult.NetworkError -> UploadState.Failed(
                    "Sunucuya ulaşılamadı. Antrenmanın kaybolmadı, tekrar deneyebilirsin.",
                    canRetry = true,
                )

                is ApiResult.Failure -> when (result.code) {
                    // Ayni id farkli icerikle zaten kayitli. Tekrar gondermek
                    // ayni hatayi verir — kullaniciyi bosuna ugrastirma.
                    "CONFLICT" -> {
                        pending = null
                        UploadState.Failed("Bu antrenman zaten kaydedilmiş.", canRetry = false)
                    }

                    "UNPROCESSABLE", "VALIDATION_ERROR" -> {
                        pending = null
                        UploadState.Failed("Antrenman verisi geçersiz.", canRetry = false)
                    }

                    else -> UploadState.Failed(
                        "Kaydedilemedi. Tekrar deneyebilirsin.",
                        canRetry = true,
                    )
                }
            }
        }
    }

    /**
     * D1 — oturumun kendi ürettiği kalibrasyonu saklamak için gönderir.
     *
     * ★ BU FONKSİYON EŞİĞİ DEĞİŞTİRMEZ ★
     * `PersonalCalibration` zaten `WorkoutSession`'ın kendi rep sayımı için
     * hesapladığı bir değer — burada yalnızca GÖZLEMLENİYOR ve sunucuya
     * yazılıyor. Sonucu görmezden gelmek bilinçli: bu arka plan telemetrisi,
     * antrenman akışını hiçbir şekilde bloklamamalı veya kesintiye
     * uğratmamalı — sessizce başarısız olması, kullanıcının antrenmanını
     * göstermemekten daha iyidir.
     */
    fun persistCalibration(exerciseId: String, calibration: PersonalCalibration) {
        viewModelScope.launch {
            val values = buildMap {
                put("elbow_angle_top", calibration.elbowAngleTop)
                put("elbow_angle_bottom", calibration.elbowAngleBottom)
                calibration.neutralHipOffset?.let { put("neutral_hip_offset", it) }
            }
            featureRepository.setCalibration(exerciseId, calibration.repCount, values)
        }
    }
}
