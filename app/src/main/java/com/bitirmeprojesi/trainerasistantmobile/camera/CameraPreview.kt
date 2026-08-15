package com.bitirmeprojesi.trainerasistantmobile.camera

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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.bitirmeprojesi.trainerasistantmobile.R
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStats
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStatsSnapshot
import com.bitirmeprojesi.trainerasistant.core.pose.BodySide
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.SetupConfig
import com.bitirmeprojesi.trainerasistant.core.session.WorkoutSession
import com.bitirmeprojesi.trainerasistantmobile.ml.TflitePhaseClassifier
import com.bitirmeprojesi.trainerasistantmobile.recording.SessionRecorder
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceCoach
import com.bitirmeprojesi.trainerasistantmobile.data.WorkoutRepository
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import java.util.UUID
import kotlinx.coroutines.launch
import com.bitirmeprojesi.trainerasistant.core.feedback.FeedbackEngine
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
fun CameraPreview(modifier: Modifier = Modifier) {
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
    val setupConfig = remember { SetupConfig.PUSH_UP }

    // Egitilmis faz siniflandirici. Yuklenemezse `null` doner ve WorkoutSession
    // KURAL TABANLI yola duser (kalibrasyon + dirsek acisi esigi) — model bir
    // gelistirme varligi, eksikligi uygulamayi cokertmemeli.
    val classifier = remember { TflitePhaseClassifier.load(context) }
    val session = remember { WorkoutSession(setupConfig, classifier = classifier) }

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
    val feedbackEngine = remember { FeedbackEngine() }
    val voiceCoach = remember { VoiceCoach(context) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(voiceCoach.speechRate) }

    // Antrenman kaydi. Repository UI'in Room'u dogrudan gormemesi icin var:
    // Phase 10'da uzak senkron eklenince degisecek yer orasi olacak, burasi degil.
    val repository = remember { WorkoutRepository(context) }
    val scope = rememberCoroutineScope()

    // Kapanan set BIR KARE boyunca dolu geliyor; ekranda birkac saniye kalmasi
    // icin ayri bir state'te tutuluyor.
    var lastSet by remember { mutableStateOf<CompletedSet?>(null) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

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

                sessionState.completedSet?.let { lastSet = it }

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

        // Iskelet: preview'in UZERINDE ayri, seffaf bir katman.
        // Kamera goruntusune dokunulmuyor.
        PoseOverlay(
            frame = { poseState.value },
            mirrorX = USE_FRONT_CAMERA,
            modifier = Modifier.fillMaxSize()
        )

        PerformanceOverlay(
            snapshot = stats,
            readout = readout,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        )

        // Oturum arayuzu: hangi asamada ne gosterilecegine SessionHud karar veriyor.
        SessionHud(
            state = readout.session,
            setupConfig = setupConfig,
        )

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

        // Set ozeti: set kapaninca birkac saniye gorunur.
        lastSet?.let { set ->
            SetSummaryCard(
                set = set,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            )
            LaunchedEffect(set) {
                delay(SET_SUMMARY_MS)
                lastSet = null
            }
        }

        WorkoutControls(
            sessionReps = readout.session.sessionReps,
            setIndex = readout.session.setIndex,
            savedMessage = savedMessage,
            onNewSet = {
                session.startNewSet()?.let { lastSet = it }
            },
            onFinish = {
                val record = session.finishWorkout(UUID.randomUUID().toString())
                if (record == null) {
                    savedMessage = null
                } else {
                    scope.launch {
                        repository.save(record)
                        savedMessage = context.getString(
                            R.string.workout_saved, record.totalSets, record.totalReps,
                        )
                    }
                    session.reset()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )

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

        errorMessage?.let { message ->
            Text(
                text = message,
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
