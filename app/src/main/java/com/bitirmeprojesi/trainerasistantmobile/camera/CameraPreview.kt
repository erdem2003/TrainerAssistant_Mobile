package com.bitirmeprojesi.trainerasistantmobile.camera

import com.bitirmeprojesi.trainerasistantmobile.data.local.GuestWorkout
import android.hardware.display.DisplayManager
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.UploadStatusBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutSummarySheet
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutUploadViewModel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStats
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStatsSnapshot
import com.bitirmeprojesi.trainerasistant.core.pose.BodySide
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.session.ExerciseProfile
import com.bitirmeprojesi.trainerasistant.core.session.WorkoutSession
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.ml.ExerciseModel
import com.bitirmeprojesi.trainerasistantmobile.ml.TflitePhaseClassifier
import com.bitirmeprojesi.trainerasistantmobile.recording.SessionRecorder
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceCoach
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import java.util.UUID
import kotlinx.coroutines.launch
import com.bitirmeprojesi.trainerasistant.core.feedback.FeedbackConfig
import com.bitirmeprojesi.trainerasistant.core.feedback.FeedbackEngine
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceSettingsStore
import com.bitirmeprojesi.trainerasistant.core.pose.elbowConfidence
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseAnalyzer
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseOverlay
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private const val TAG = "CameraPreview"

/** Gostergenin kac ms'de bir tazelenecegi. Her frame'de guncellemek gereksiz recomposition uretir. */
private const val STATS_REFRESH_MS = 500L

/** Set ozeti ekranda ne kadar kalir. Nefeslenme suresi kadar: okumaya yeter,
 *  bir sonraki sete engel olmaz. */
private const val SET_SUMMARY_MS = 6_000L

/**
 * On kamera mi kullanilacak.
 *
 * Tek bir yerde tanimli olmasi onemli: kamera secimi ve iskeletin aynalanmasi
 * bu degerden turuyor. Ayri ayri yazilsalardi biri degistirilip digeri unutulabilir
 * ve iskelet ters tarafta cizilirdi.
 */
private const val USE_FRONT_CAMERA = false

/**
 * Canli kamera goruntusu + frame analiz hatti.
 *
 * Bu composable'in cagrilabilmesi icin kamera izni ALINMIS olmalidir
 * ([CameraPermissionGate] icinde kullanilir).
 *
 * SORUMLULUK SINIRI: burada analiz KARARI verilmez. Frame'ler
 * [com.bitirmeprojesi.trainerasistant.core.session.WorkoutSession]'a verilir, donen
 * durum cizilir. Kurulum dogrulamasi, kalibrasyon ve rep sayimi :core'da oldugu icin
 * ayni akis emulator olmadan, kayitli pose sekanslariyla test edilebiliyor.
 */
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    /** Hangi egzersiz — `workout-service` katalogundaki kimlik. */
    exerciseId: String = WorkoutRecord.PUSH_UP,
    onBack: () -> Unit = {},
    /** Bu antrenmanla gunun programi tamamlandi — kutlama ekranina gecilir. */
    onPlanCompleted: (totalReps: Int) -> Unit = {},
    /** ADR 0014, Faz S7 — canlı ortak antrenman. `WorkoutScreen`'den geliyor,
     * ikisi de doluysa arkadaşın canlı sayacı gösterilir ve kendi sayı
     * değişimi (rep tamamlandıkça, KARE BAŞINA DEĞİL) yayınlanır. */
    liveSessionId: String? = null,
    livePeerUserId: String? = null,
    /** Misafir modu: hesap yok. Hiçbir sunucu çağrısı yapılmaz; kayıt
     * `GuestWorkout`'ta bekler, özet "hesap aç, kaydet" sunar. */
    onGuestSignUp: (() -> Unit)? = null,
    uploadViewModel: WorkoutUploadViewModel = hiltViewModel(),
    coWorkoutViewModel: com.bitirmeprojesi.trainerasistantmobile.ui.coworkout.CoWorkoutViewModel = hiltViewModel(),
) {
    // Programin antrenman ONCESI durumu okunuyor. Kutlamanin "az once
    // tamamlandi" anlamina gelmesi icin gerekli — gerekcesi ViewModel'de.
    // Kilo da burada okunuyor: kalori tahmininin girdisi.
    val guest = onGuestSignUp != null
    LaunchedEffect(Unit) {
        if (guest) return@LaunchedEffect
        uploadViewModel.capturePlanState()
        uploadViewModel.loadWeight()
    }

    // Biten antrenman — ozet sayfasi bunun uzerine aciliyor. Yukleme
    // durumundan AYRI tutuluyor: ozet, kayit sunucuya gitse de gitmese de
    // gosterilmeli. Kullanicinin yaptigi is, kaydin akibetinden bagimsiz.
    var finishedRecord by remember { mutableStateOf<WorkoutRecord?>(null) }

    // Kutlama tetiklendiginde bir kez tuketiliyor; aksi halde geri donuldugunde
    // ayni ekran tekrar acilirdi.
    //
    // ★ ÖZET AÇIKKEN ATLANMAZ ★ Tamamlanma, kayıt sunucuya ulaşınca geliyor —
    // çoğu zaman kullanıcı özeti okurken. O an kutlamaya geçmek özeti elinden
    // alıyordu; artık bekletiliyor ve özet kapanınca gidiliyor (bkz. onDismiss).
    val completion = uploadViewModel.planCompletion
    var pendingCompletionReps by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(completion, finishedRecord) {
        completion?.let {
            uploadViewModel.consumePlanCompletion()
            if (finishedRecord != null) pendingCompletionReps = it.totalReps else onPlanCompleted(it.totalReps)
        }
    }
    // GELISTIRICI KATMANLARI VARSAYILAN OLARAK KAPALI.
    // FPS, p50/p95 ve aci degerleri antrenman yapan kullaniciya hicbir sey
    // ifade etmiyor. Silinmediler — ust bardaki sureye UZUN BASILINCA aciliyor
    // (bkz. WorkoutTopBar).
    var devMode by remember { mutableStateOf(false) }

    // Figma `Oturum / Bitir onayı` (37:341): kapat ya da "Bitir" önce sorar.
    var confirmFinish by remember { mutableStateOf(false) }
    var sessionStartMillis by remember { mutableStateOf<Long?>(null) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var stats by remember { mutableStateOf(FrameStatsSnapshot.EMPTY) }
    var readout by remember { mutableStateOf(AnalysisReadout()) }

    // Olcum nesnesi (:core modulunde, saf Kotlin).
    val frameStats = remember { FrameStats() }

    // Analiz thread'inden yazilir, UI thread'inden okunur -> atomik.
    // Gosterge metnini her frame'de guncellemiyoruz; 500 ms'de bir okuyacagiz.
    val latestReadout = remember { AtomicReference(AnalysisReadout()) }

    // Analiz zincirinin TAMAMI burada. Smoothing, feature cikarimi, kurulum
    // dogrulamasi, kalibrasyon ve rep sayimi :core'da tek bir orkestratorde;
    // bu composable yalnizca frame veriyor ve sonucu ciziyor.
    //
    // Durum tutar ve SADECE analiz thread'inden cagrilir — senkronizasyon gerekmez.
    // Egzersizin motora verdigi her sey tek nesnede: kurulum kapisi, FSM esikleri,
    // feature cikarimi, form yorumu (ADR 0011). Bilinmeyen kimlikte push-up'a
    // duşuluyor — ekrani bos birakmaktansa bilinen bir egzersizle acmak dogru.
    val profile = remember(exerciseId) {
        ExerciseProfile.of(exerciseId) ?: ExerciseProfile.PUSH_UP
    }

    // Egitilmis faz siniflandirici. Yuklenemezse `null` doner ve WorkoutSession
    // KURAL TABANLI yola duser (kalibrasyon + faz sinyali esigi) — model bir
    // gelistirme varligi, eksikligi uygulamayi cokertmemeli.
    val classifier = remember(exerciseId) {
        ExerciseModel.of(exerciseId)?.let { TflitePhaseClassifier.load(context, it) }
    }
    val session = remember(profile, classifier) {
        WorkoutSession(profile, classifier = classifier)
    }

    // Yorumlayici yerel bellek tutuyor; ekran kapaninca birakilmali.
    DisposableEffect(classifier) {
        onDispose { classifier?.close() }
    }

    // Setup Validator isik kontrolu icin FPS istiyor. snapshot() her frame'de
    // cagrilirsa 60 elemanlik bir siralama frame butcesine girer; FPS yavas degisen
    // bir sayi oldugu icin asagidaki 500 ms'lik dongude tazelenip buradan okunuyor.
    val latestFps = remember { AtomicReference(0.0) }

    // Gercek bir seti .poserec olarak kaydeder — form esiklerini olcmek icin
    // tek kisinin cok tekrarli kaydi gerekiyor (bkz. SessionRecorder KDoc).
    val recorder = remember { SessionRecorder(context) }

    // Sesli kocluk: :core NE soylenecegine karar veriyor, VoiceCoach sese ceviriyor.
    // Kullanici sinav cekerken yere bakiyor — ekrandaki uyariyi goremez.
    //
    // YOGUNLUK (FeedbackIntensity) Ayarlar'dan okunuyor: bu oturumun BASINDA bir
    // kez, `VoiceCoach`'un kendi ayarlarini okudugu yerle AYNI kaynaktan
    // (bkz. VoiceSettingsStore) — degisiklik bir sonraki oturumda uygulanir.
    val feedbackEngine = remember {
        FeedbackEngine(FeedbackConfig(intensity = VoiceSettingsStore(context).intensity))
    }
    val voiceCoach = remember(profile) {
        VoiceCoach(context, profile.setupConfig.inPositionFeature, profile.exerciseId)
    }
    var voiceEnabled by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(voiceCoach.speechRate) }

    // Room kaldirildi (ADR 0009 — online-only). "Antrenmani bitir" artik
    // kaydi `workout-service`'e YAZIYOR; akibetini UploadStatusBanner gosteriyor.
    val scope = rememberCoroutineScope()

    // Kapanan set BIR KARE boyunca dolu geliyor; ekranda birkac saniye kalmasi
    // icin ayri bir state'te tutuluyor.
    var lastSet by remember { mutableStateOf<CompletedSet?>(null) }
    // D1: bu oturumda kalibrasyon SUNUCUYA yazildi mi. Kalibrasyon her oturumda
    // bir kez tamamlanir (SessionPhase COUNTING'e gectikten sonra bir daha
    // olusmaz); bayrak olmasa her kare ayni degeri tekrar POST ederdi.
    var calibrationPersisted by remember { mutableStateOf(false) }

    // ★ KLIPLER SETLE BIRLIKTE DONDURULUYOR ★
    // `session.startNewSet()` klipleri temizliyor (yeni sette tekrar numaralari
    // 1'den basliyor ve carpisirdi). Ozet karti ise kapanan seti gosteriyor,
    // yani temizlikten SONRA. Bu yuzden klipler kartla ayni anda kopyalaniyor.
    var lastSetClips by remember { mutableStateOf<List<RepClip>>(emptyList()) }
    var lastSetCleanClip by remember { mutableStateOf<RepClip?>(null) }
    var compareClip by remember { mutableStateOf<RepClip?>(null) }

    /** Acik oynatma penceresi; `null` ise pencere kapali. */
    var replayClip by remember { mutableStateOf<RepClip?>(null) }

    DisposableEffect(voiceCoach) {
        onDispose { voiceCoach.close() }
    }
    var recordingFrames by remember { mutableIntStateOf(0) }
    var savedPath by remember { mutableStateOf<String?>(null) }

    // Iskelet cizimi icin: bu state HER frame'de guncelleniyor.
    // Ama asagida PoseOverlay'e lambda olarak veriliyor, boylece okuma cizim
    // asamasina erteleniyor ve composable agaci yeniden olusmuyor.
    val poseState = remember { mutableStateOf(PoseFrame.EMPTY) }

    val poseAnalyzer = remember {
        PoseAnalyzer(
            onPose = { raw ->
                // HAM kare kaydediliyor, smoothed olan degil: kayit boru hattinin
                // GIRDISI olmali ki oynatirken smoothing de degistirilebilsin.
                recorder.record(raw)

                val sessionState = session.update(raw, latestFps.get())

                latestReadout.set(
                    AnalysisReadout(
                        session = sessionState,
                        leftConfidence = sessionState.pose.elbowConfidence(BodySide.LEFT),
                        rightConfidence = sessionState.pose.elbowConfidence(BodySide.RIGHT)
                    )
                )
                // Sesli kocluk analiz thread'inden tetikleniyor: karar zaten burada
                // uretiliyor ve TTS cagrisi asenkron, blokllamiyor.
                feedbackEngine.update(sessionState, raw.timestampNanos)?.let { cue ->
                    voiceCoach.speak(cue)
                }

                sessionState.completedSet?.let {
                    lastSet = it
                    lastSetClips = sessionState.repClips
                    lastSetCleanClip = sessionState.cleanClip
                    // OTOMATIK kapanis burada yakalaniyor (elle kapanis dugme
                    // callback'lerinde kendi cagrisini yapiyor, bkz. asagida).
                    // Onceden hic cagrilmiyordu: `lastRepCount`/`lastCueRep`
                    // setler arasi sifirlanmadigi icin sesli sayim yeni sette
                    // yanlis tetiklenebiliyordu.
                    feedbackEngine.startNewSet()
                }

                // D1 — kalibrasyon SADECE gözlemleniyor, FSM'e dokunulmuyor.
                // `WorkoutSession` bu değeri zaten her oturumda kendi rep sayımı
                // için hesaplıyor; burada yalnızca sonucu kaydediyoruz (saklama,
                // canlı eşiğe bağlama değil — bkz. `calibration` skill'i).
                if (!calibrationPersisted) {
                    sessionState.calibration?.let { cal ->
                        calibrationPersisted = true
                        if (!guest) uploadViewModel.persistCalibration(exerciseId, cal)
                    }
                }

                // Iskelet SMOOTHED pozdan ciziliyor: kullanicinin gordugu iskelet,
                // analizin gercekten kullandigi veri olmali.
                poseState.value = sessionState.pose
            },
            onFrameProcessed = { timestampNanos, durationNanos ->
                frameStats.record(timestampNanos, durationNanos)
            }
        )
    }

    // Analiz icin AYRI bir thread. Main thread'de calisirsa arayuz donar (ANR).
    // Tek thread'lik: analiz zincirinin sirali calismasi garanti olsun.
    // Frame'ler sirasiz islenirse state machine sessizce bozulur.
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    // PreviewView'i remember icinde olusturuyoruz: her yeniden cizimde (recomposition)
    // yeni bir View uretmek pahali ve kamerayi bosu bosuna yeniden baglatir.
    val previewView = remember {
        PreviewView(context).apply {
            // FIT_CENTER: goruntunun TAMAMI gorunur, kirpilmaz (kenarlarda siyah bant olabilir).
            //
            // FILL_CENTER daha "dolu" gorunurdu ama iki sebeple FIT_CENTER sectik:
            //  1) Kullanici kurulum yaparken tum vucudunun kadraja girdigini gormeli.
            //  2) ADIM 6'da iskeleti bu goruntunun uzerine cizecegiz. Kirpilmis goruntude
            //     koordinat esleme kirpma miktarini da hesaba katmayi gerektirir; FIT_CENTER'da
            //     basit bir olcekleme + kaydirma yeterli.
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }

    // ★ EKRAN DÖNÜNCE OTURUM SIFIRLANMASIN ★ MainActivity `configChanges` ile
    // döndürmede YENİDEN OLUŞTURULMUYOR (manifest) — yoksa `remember`'daki
    // WorkoutSession ve tekrar sayacı sıfırlanıyordu. Bedeli: kamera use case'leri
    // de yeniden kurulmuyor, bu yüzden hedef rotasyon elle güncelleniyor; güncellenmezse
    // ML Kit kareyi yan görür (`rotationDegrees` eski yöne göre) ve iskelet kaybolur.
    // DisplayListener, konfigürasyon değişikliği ÜRETMEYEN 180° dönüşleri de yakalıyor.
    var boundPreview by remember { mutableStateOf<Preview?>(null) }
    var boundAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }
    // Rotasyon olay ANINDA okunursa henüz eski değer dönebiliyor (cihazda ölçüldü:
    // yatayda tek olay geldi ve 0 okundu, kare rotasyonu 90'da kaldı). Bu yüzden
    // okuma `post` ile bir sonraki çerçeveye erteleniyor ve konfigürasyon değişince
    // (dik ↔ yatay) ayrıca tetikleniyor; 180° dönüşler DisplayListener'dan geliyor.
    val configuration = LocalConfiguration.current
    fun applyRotation() {
        previewView.post {
            val rotation = previewView.display?.rotation ?: return@post
            if (boundAnalysis?.targetRotation == rotation) return@post
            Log.i(TAG, "ekran rotasyonu=$rotation")
            boundPreview?.targetRotation = rotation
            boundAnalysis?.targetRotation = rotation
        }
    }
    LaunchedEffect(configuration, boundPreview, boundAnalysis) { applyRotation() }
    DisposableEffect(boundPreview, boundAnalysis) {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) = applyRotation()
        }
        displayManager.registerDisplayListener(listener, null)
        onDispose { displayManager.unregisterDisplayListener(listener) }
    }

    // Kamerayi bagla. LaunchedEffect anahtarlari degismedikce tekrar calismaz —
    // yani her recomposition'da kamera yeniden acilmaz.
    LaunchedEffect(previewView, lifecycleOwner) {
        if (lifecycleOwner == null) {
            errorMessage = "Lifecycle bulunamadi"
            return@LaunchedEffect
        }
        try {
            val provider = context.awaitCameraProvider()
            cameraProvider = provider

            // 1) Preview use case: kamera goruntusunu PreviewView'e akitir.
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            // 2) ImageAnalysis use case: her frame'i koda teslim eder.
            val imageAnalysis = ImageAnalysis.Builder()
                // KEEP_ONLY_LATEST: analiz mesgulken gelen frame'ler ATILIR, kuyruga girmez.
                // Sesli kocluk yapiyoruz — gec gelen bilgi yanlis bilgidir. Kaybolan frame kabul edilebilir, geciken frame edilemez.
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                // ML Kit YUV bekliyor (ADIM 5). Varsayilan zaten bu, acikca yaziyoruz.
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()

            // Olcum ve imageProxy.close() sorumlulugu artik PoseAnalyzer'in icinde.
            // Sebep: ML Kit asenkron calisiyor, close() tespit bitince cagrilmali.
            imageAnalysis.setAnalyzer(analysisExecutor, poseAnalyzer)

            // Onceki baglantilari temizle. Bu satir olmazsa ekran donusu gibi
            // durumlarda "use case already bound" hatasi alinir ve ekran siyah kalir.
            provider.unbindAll()

            provider.bindToLifecycle(
                lifecycleOwner,
                if (USE_FRONT_CAMERA) CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
            boundPreview = preview
            boundAnalysis = imageAnalysis
            errorMessage = null
        } catch (e: Exception) {
            Log.e(TAG, "Kamera baglanamadi", e)
            errorMessage = "Kamera baslatilamadi: ${e.message}"
        }
    }

    // Gostergeyi periyodik tazele. Her frame'de state guncellemek saniyede 30 kez
    // recomposition demek — olcmek istedigimiz seyi olcumun kendisi bozardi.
    LaunchedEffect(Unit) {
        while (true) {
            delay(STATS_REFRESH_MS)
            stats = frameStats.snapshot()
            readout = latestReadout.get()
            // Analiz thread'i isik kontrolu icin buradan okuyor.
            latestFps.set(stats.fps)
            // Kayit sayaci ayni dongude tazeleniyor: her karede state guncellemek
            // saniyede 30 recomposition demek olurdu.
            recordingFrames = recorder.frameCount
        }
    }

    // Composable ekrandan kalkarsa kamerayi, detector'u ve thread'i birak.
    DisposableEffect(Unit) {
        onDispose {
            cameraProvider?.unbindAll()
            poseAnalyzer.close()
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Oturum suresi ILK TEKRARDA basliyor, ekran acilinca degil: kullanici
        // kurulumla ugrasirken gecen sure antrenman suresi degil.
        LaunchedEffect(readout.session.repCount > 0) {
            if (readout.session.repCount > 0 && sessionStartMillis == null) {
                sessionStartMillis = System.currentTimeMillis()
            }
        }
        LaunchedEffect(sessionStartMillis) {
            val start = sessionStartMillis ?: return@LaunchedEffect
            while (true) {
                elapsedSeconds = (System.currentTimeMillis() - start) / 1000
                delay(1000)
            }
        }

        // ADR 0014, Faz S7 — ekrana girildiğinde oturuma katılındığı bildirilir
        // ve ayrılırken sonlandırılır. `onDispose` KULLANILIYOR (LaunchedEffect
        // içindeki DisposableEffect değil): geri tuşu ya da antrenmanı bitirme
        // gibi her çıkış yolunda tetiklenmesi gerekiyor, yalnızca normal
        // navigasyonda değil.
        DisposableEffect(liveSessionId, livePeerUserId) {
            if (liveSessionId != null && livePeerUserId != null) {
                coWorkoutViewModel.join(liveSessionId, livePeerUserId)
            }
            onDispose {
                if (liveSessionId != null && livePeerUserId != null) {
                    coWorkoutViewModel.end(liveSessionId, livePeerUserId)
                }
            }
        }

        // Tekrar sayısı TEKRAR TAMAMLANDIKÇA değişiyor (kare başına değil) —
        // bu yüzden ek bir hız sınırlaması gerekmeden plan dosyasının "saniyede
        // en fazla 1" hedefini doğal olarak karşılıyor.
        LaunchedEffect(readout.session.repCount, liveSessionId, livePeerUserId) {
            val sid = liveSessionId ?: return@LaunchedEffect
            val peer = livePeerUserId ?: return@LaunchedEffect
            coWorkoutViewModel.sendProgress(sid, peer, readout.session.repCount)
        }

        // Iskelet: preview'in UZERINDE ayri, seffaf bir katman.
        // Kamera goruntusune dokunulmuyor.
        PoseOverlay(
            frame = { poseState.value },
            mirrorX = USE_FRONT_CAMERA,
            modifier = Modifier.fillMaxSize()
        )

        if (devMode) {
            PerformanceOverlay(
                snapshot = stats,
                readout = readout,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 96.dp, start = 12.dp)
            )
        }

        // Oturum arayuzu: hangi asamada ne gosterilecegine SessionHud karar veriyor.
        SessionHud(
            exerciseId = exerciseId,
            state = readout.session,
            setupConfig = profile.setupConfig,
            devMode = devMode,
        )

        // Ust bar: geri, oturum suresi, ses. Ses dugmesi eskiden ekranin
        // sagindaydi; tasarimda ust barda ve orada daha az yer kapliyor.
        val sessionState = readout.session
        WorkoutTopBar(
            exerciseTitle = com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel(exerciseId),
            status = when {
                sessionState.phase != com.bitirmeprojesi.trainerasistant.core.session.SessionPhase.COUNTING -> "Hazırlanıyor"
                sessionState.rest != null -> "Set ${(sessionState.setIndex - 1).coerceAtLeast(1)} tamam"
                else -> "Set ${sessionState.setIndex}"
            },
            voiceEnabled = voiceEnabled,
            devMode = devMode,
            onClose = {
                if (sessionState.sessionReps > 0 || sessionState.repCount > 0) confirmFinish = true else onBack()
            },
            onToggleVoice = {
                voiceEnabled = !voiceEnabled
                voiceCoach.enabled = voiceEnabled
            },
            onToggleDevMode = { devMode = !devMode },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 52.dp),
        )

        // Konusma hizi yalnizca gelistirici modunda: sikca degistirilen bir
        // ayar degil ve ust barda yer kaplamasi gereksiz.
        if (devMode) {
            VoiceToggle(
                enabled = voiceEnabled,
                speechRate = speechRate,
                onToggle = {
                    voiceEnabled = !voiceEnabled
                    voiceCoach.enabled = voiceEnabled
                },
                onCycleRate = { speechRate = voiceCoach.cycleSpeechRate() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(16.dp),
            )
        }

        // Set ozeti: set kapaninca birkac saniye gorunur.
        lastSet?.let { set ->
            SetSummaryCard(
                set = set,
                weightKg = uploadViewModel.weightKg,
                exerciseId = exerciseId,
                replayableReps = lastSetClips.map { it.repIndex }.toSet(),
                onReplayRep = { index ->
                    replayClip = lastSetClips.firstOrNull { it.repIndex == index }
                },
                canCompare = lastSetClips.isNotEmpty() && lastSetCleanClip != null,
                onCompare = { compareClip = lastSetClips.firstOrNull() },
                // Tasarimda alttan acilan bir kart: ortada durmasi kamerayi
                // kapatiyordu, kullanici kendini goremiyordu.
                // Alt bolge katmanli: dugmeler 56dp'de, ipuclari 168dp'de,
                // bu kart 240dp'de. Ust uste binmemeleri icin bantlar ayri.
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 240.dp),
            )
            // ★ OYNATMA ACIKKEN KART KAPANMIYOR ★
            // Kart 6 saniyede kendini kapatiyor; tekrar izlemek daha uzun suruyor
            // ve kapanan kart ikinci bir tekrari secmeyi imkansiz kilardi.
            // `replayClip` anahtara girdigi icin pencere acilinca sayac iptal
            // oluyor, kapaninca bastan basliyor.
            LaunchedEffect(set, replayClip, compareClip) {
                if (replayClip != null || compareClip != null) return@LaunchedEffect
                delay(SET_SUMMARY_MS)
                lastSet = null
            }
        }

        replayClip?.let { clip ->
            RepReplayDialog(
                clip = clip,
                // Canli goruntudeki ayna ile AYNI: farkli olsaydi kullanici
                // kendini ters yone bakiyor gorurdu.
                mirrorX = USE_FRONT_CAMERA,
                onDismiss = { replayClip = null },
                exerciseTitle = com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel(exerciseId),
            )
        }

        compareClip?.let { errorClip ->
            lastSetCleanClip?.let { cleanClip ->
                ComparisonDialog(
                    errorClip = errorClip,
                    cleanClip = cleanClip,
                    mirrorX = USE_FRONT_CAMERA,
                    onDismiss = { compareClip = null },
                    exerciseId = exerciseId,
                )
            }
        }

        // Antrenman ozeti — set kartinin aksine KENDILIGINDEN KAPANMIYOR.
        // Set karti anlik bir geri bildirim ve kullanici sonraki sete
        // gecmeli; bu ise degerlendirme ekrani ve okunmasi zaman aliyor.
        finishedRecord?.let { record ->
            WorkoutSummarySheet(
                record = record,
                weightKg = uploadViewModel.weightKg,
                onDismiss = {
                    finishedRecord = null
                    // ADR 0019: geçiş reklamı yalnızca özet kapanırken, süreç başına en fazla bir kez.
                    // Misafire reklam yok: ilk izlenim hesap açmaya dönüşsün.
                    if (!guest) com.bitirmeprojesi.trainerasistantmobile.ads.Ads.maybeShowInterstitial(context as? android.app.Activity)
                    // Antrenman bitti: sıfırlanmış kamerada bırakılmaz. Program
                    // tamamlandıysa kutlama, değilse ana ekrana dönülür.
                    val reps = pendingCompletionReps
                    pendingCompletionReps = null
                    if (reps != null) onPlanCompleted(reps) else onBack()
                },
                // Yalnızca HATALI tekrarlar saklanıyor (RepClip'in kendi
                // gerekçesi) — bu doğal olarak "paylaşmaya değer" olanları
                // filtreliyor, ayrı bir seçim mantığına gerek yok.
                errorClips = lastSetClips,
                sharingToFeed = uploadViewModel.sharingToFeed,
                sharedToFeed = uploadViewModel.sharedToFeed,
                shareToFeedError = uploadViewModel.shareToFeedError,
                onShareToFeed = { note, clip -> uploadViewModel.shareToFeed(record.id, note, clip) },
                onDismissShareToFeedError = uploadViewModel::dismissShareToFeedError,
                onSignUp = onGuestSignUp?.let { signUp -> { finishedRecord = null; signUp() } },
                personalRecord = (uploadViewModel.state as? WorkoutUploadViewModel.UploadState.Saved)?.personalRecord == true,
            )
        }

        UploadStatusBanner(
            state = uploadViewModel.state,
            onRetry = uploadViewModel::retry,
            onDismiss = uploadViewModel::dismiss,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 22.dp)
                .padding(bottom = 240.dp),
        )

        // ADR 0014, Faz S7 çıkış kriteri: "iki telefon aynı anda çekiyor,
        // ikisi de diğerinin sayacının canlı arttığını görüyor" — bu rozet o
        // kriterin karşılığı. Yalnızca canlı oturumdayken görünür.
        if (liveSessionId != null) {
            com.bitirmeprojesi.trainerasistantmobile.ui.coworkout.PeerRepBadge(
                peerReps = coWorkoutViewModel.peerReps,
                peerJoined = coWorkoutViewModel.peerJoined,
                // Figma 37:291: tekrar şeridinin altında, sol hizalı.
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 330.dp, start = 20.dp),
            )
        }

        val finishWorkout: () -> Unit = {
                val record = session.finishWorkout(UUID.randomUUID().toString())
                if (record != null) {
                    finishedRecord = record
                    // Oturum HEMEN sifirlaniyor, yanit beklenmeden: kullanici
                    // yeni sete baslayabilmeli. Kaydin akibetini ViewModel
                    // izliyor ve basarisiz olursa elinde tutuyor.
                    if (guest) GuestWorkout.pending = record else uploadViewModel.upload(record)
                    session.reset()
                    feedbackEngine.reset()
                    sessionStartMillis = null
                    elapsedSeconds = 0L
                }
            }

        if (confirmFinish) {
            // `sessionReps` açık setin tekrarlarını da içeriyor; bitirmek açık seti de kapatıp kaydediyor.
            com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimConfirmDialog(
                title = "Antrenmanı bitir?",
                body = if (guest) "Toplam ${sessionState.sessionReps} tekrar · özetini göreceksin."
                else "Toplam ${sessionState.sessionReps} tekrar kaydedilir ve oturum kapanır.",
                confirmLabel = if (guest) "Bitir" else "Bitir ve kaydet",
                dismissLabel = "Devam et",
                onConfirm = { confirmFinish = false; finishWorkout() },
                onDismiss = { confirmFinish = false },
            )
        }

        WorkoutControls(
            sessionReps = readout.session.sessionReps,
            setIndex = readout.session.setIndex,
            // Acik sette kac tekrar var: "Set bitir" ile "Yeni set"in hangisinin
            // etkin olacagini bu belirliyor.
            currentSetReps = readout.session.repCount,
            onFinishSet = {
                // Ayni cekirdek cagrisi: acik seti kapatir. Kapanan set ozet
                // karti olarak gosteriliyor.
                //
                // Klipler ONCE okunuyor: `startNewSet()` onlari temizliyor ve
                // sonra okunsa ozet kartinda hicbir tekrar oynatilabilir gorunmezdi.
                val clips = readout.session.repClips
                val cleanClip = readout.session.cleanClip
                session.startNewSet()?.let {
                    lastSet = it
                    lastSetClips = clips
                    lastSetCleanClip = cleanClip
                }
                feedbackEngine.startNewSet()
            },
            onNewSet = {
                val clips = readout.session.repClips
                val cleanClip = readout.session.cleanClip
                session.startNewSet()?.let {
                    lastSet = it
                    lastSetClips = clips
                    lastSetCleanClip = cleanClip
                }
                feedbackEngine.startNewSet()
            },
            onFinish = { confirmFinish = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        )

        // Kayit araci da gelistirici modunda: veri seti toplamak icin var,
        // antrenman yapan kullanicinin isi degil.
        if (devMode) {
            RecordingControl(
                isRecording = recorder.isRecording,
                frameCount = recordingFrames,
                savedPath = savedPath,
                onToggle = {
                    if (recorder.isRecording) {
                        savedPath = recorder.stop()?.name
                    } else {
                        savedPath = null
                        recorder.start()
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            )
        }

        errorMessage?.let { message ->
            Text(
                text = message,
                color = androidx.compose.ui.graphics.Color.White,
                fontFamily = com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        }
    }
}

/**
 * ProcessCameraProvider asenkron gelir (ListenableFuture).
 * suspendCoroutine ile coroutine dunyasina cevriliyor, boylece LaunchedEffect
 * icinde callback ic ice gecmeden yazilabiliyor.
 */
private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}
