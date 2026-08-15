package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.ml.ClassifierOutput
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClass
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClassifier
import com.bitirmeprojesi.trainerasistant.core.ml.PoseFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.CalibrationCollector
import com.bitirmeprojesi.trainerasistant.core.pose.FormAnalyzer
import com.bitirmeprojesi.trainerasistant.core.pose.FormConfig
import com.bitirmeprojesi.trainerasistant.core.pose.FormFinding
import com.bitirmeprojesi.trainerasistant.core.pose.CalibrationProgress
import com.bitirmeprojesi.trainerasistant.core.pose.PersonalCalibration
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.PoseSmoother
import com.bitirmeprojesi.trainerasistant.core.pose.PushUpFeatureExtractor
import com.bitirmeprojesi.trainerasistant.core.pose.PushUpFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.RepFsm
import com.bitirmeprojesi.trainerasistant.core.pose.RepFsmConfig
import com.bitirmeprojesi.trainerasistant.core.pose.RepState
import com.bitirmeprojesi.trainerasistant.core.pose.RepSummary
import com.bitirmeprojesi.trainerasistant.core.pose.SetupConfig
import com.bitirmeprojesi.trainerasistant.core.pose.SetupResult
import com.bitirmeprojesi.trainerasistant.core.pose.SetupValidator
import com.bitirmeprojesi.trainerasistant.core.pose.normalizationBasis
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistant.core.workout.SetConfig
import com.bitirmeprojesi.trainerasistant.core.workout.SetTracker
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord

/**
 * Antrenman oturumu — boru hattinin tamamini tek bir yerden yurutur.
 *
 * NEDEN BU SINIF VAR:
 * ADIM 10-15 arasinda bes bagimsiz parca uretildi (smoother, feature extractor,
 * setup validator, kalibrasyon, rep FSM). Bunlari birbirine baglama isi `CameraPreview`
 * icinde dagilmisti. Sirayi ve gecis kurallarini Android'e ozel bir composable'in
 * icinde tutmak iki sorun uretir:
 *  1. Kural degisikligi UI kodunu degistirmeyi gerektirir
 *  2. Akis emulator olmadan test EDILEMEZ
 *
 * Orkestrasyon `:core`'da oldugu icin butun oturum akisi saf JVM testiyle,
 * kayitli pose sekanslari uzerinde kosulabilir (bkz. `PoseRecording`).
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den (analiz thread'i)
 * cagrilmalidir — icindeki her parca ayni kisiti tasiyor.
 */
class WorkoutSession(
    setupConfig: SetupConfig = SetupConfig.PUSH_UP,
    private val fsmConfig: RepFsmConfig = RepFsmConfig.PUSH_UP,
    /**
     * Faz sinifi landirici. `null` ise KURAL TABANLI yol kosulur (kalibrasyon +
     * dirsek acisi esigi).
     *
     * MODEL VARSA KALIBRASYON ATLANIR. Sebep dongusellik degil, gereksizlik:
     * kalibrasyonun isi kisinin hareket araligini olcup esigi ona gore koymakti.
     * Ag zaten kisiden bagimsiz ogrenildi — 101 kayitla egitildi ve gorulmemis
     * kisilerde global esikten %20 daha iyi cikti (bkz. trainer_ann/OZET.md §6.1).
     * Kullanicidan 3 kontrollu tekrar istemek, cevabi zaten bilinen bir soruyu
     * sormaktir.
     */
    private val classifier: PhaseClassifier? = null,
    formConfig: FormConfig = FormConfig.PUSH_UP,
    setConfig: SetConfig = SetConfig(),
) {
    private val smoother = PoseSmoother()
    private val featureExtractor = PushUpFeatureExtractor()
    private val setupValidator = SetupValidator(setupConfig)
    private val calibrationCollector = CalibrationCollector()
    private val repFsm = RepFsm(fsmConfig)
    private val formAnalyzer = FormAnalyzer(formConfig)
    private val setTracker = SetTracker(setConfig)

    private var phase = SessionPhase.SETUP
    private var calibration: PersonalCalibration? = null
    private var lastRep: RepSummary? = null

    /** Son tamamlanan tekrarin form bulgulari — UI ve ADIM 18 bunu okuyacak. */
    private var lastFindings: List<FormFinding> = emptyList()

    /**
     * Bu karede bir set kapandiysa o set. YALNIZCA BIR KARE boyunca dolu kalir.
     *
     * Kalici olsaydi UI, set ozetini gostermeyi ne zaman birakacagini bilemezdi;
     * "yeni bir olay oldu" bilgisi bir kez tuketilmeli.
     */
    private var justCompletedSet: CompletedSet? = null

    /** Bu frame'in model ciktisi — UI "UP / DOWN / NOT PUSHUP" yazisini bundan uretir. */
    private var lastOutput: ClassifierOutput? = null

    /**
     * Sayima gecildiginde kullanici hareketin ORTASINDA olabilir.
     *
     * Kalibrasyon 3. tekrarin CIKISININ ortasinda tamamlanir — tam o anda FSM'i
     * beslemeye baslarsak, yarim kalan cikisi bastan bir tekrar sanar ve sahte
     * bir sayim uretir. Once kullanicinin gercekten tepede oldugunu gormemiz gerekir.
     */
    private var awaitingTop = false

    /**
     * Bu frame'in smoothed hali — iskelet cizimi icin disari veriliyor.
     *
     * Ham poz DEGIL: kullanicinin ekranda gordugu iskelet, analizin gercekten
     * kullandigi veri olmali. Ham pozu cizip smoothed veriyle karar vermek,
     * bir hata arandiginda yanlis yere baktirir.
     */
    private var lastSmoothedPose = PoseFrame.EMPTY

    /**
     * @param rawFrame ML Kit adapter'inin urettigi HAM frame (smoothing burada yapilir).
     * @param fps Olculen kamera FPS'i — isik kontrolu icin.
     */
    fun update(rawFrame: PoseFrame, fps: Double): SessionState {
        // Sira baglayici (ADR 0004): smoothing -> normalizasyon -> feature.
        val pose = smoother.smooth(rawFrame)
        lastSmoothedPose = pose
        val features = featureExtractor.extract(pose)
        lastOutput = classify(pose, features)

        // Stabilite yalnizca KURULUM asamasinda aranir. Sayim basladiktan sonra
        // kullanicinin hareket etmesi beklenen davranistir; kalca inip cikarken
        // olculen drift esigi asar ve kontrol acik kalirsa her tekrarda sayim durur.
        val setup = setupValidator.validate(
            frame = pose,
            fps = fps,
            enforceStability = phase != SessionPhase.COUNTING,
        )

        // Kurulum bozuksa hicbir asamada ilerlemiyoruz. Bozuk kurulumda kalibre etmek
        // hatayi kalici hale getirir; bozuk kurulumda saymak yanlis sayar.
        // Rep FSM'e `null` gidiyor, yani HOLD'a geciyor: devam eden tekrar korunur
        // ama ilerlemez.
        if (!setup.isReady) {
            val summary = if (phase == SessionPhase.COUNTING) {
                repFsm.update(null, pose.timestampNanos)
            } else {
                null
            }
            summary?.let { lastRep = it }
            return state(setup, features, phaseSignal = null)
        }

        return when (phase) {
            SessionPhase.SETUP -> {
                if (classifier != null) {
                    // Model var: kalibrasyona gerek yok, dogrudan sayima.
                    phase = SessionPhase.COUNTING
                    awaitingTop = true
                    runCounting(setup, features, pose)
                } else {
                    // Kurulum hazir: kalibrasyona gec. Bu frame'i kalibrasyona da
                    // veriyoruz, bir kare kaybetmenin anlami yok.
                    phase = SessionPhase.CALIBRATING
                    runCalibration(setup, features, pose)
                }
            }

            SessionPhase.CALIBRATING -> runCalibration(setup, features, pose)

            SessionPhase.COUNTING -> runCounting(setup, features, pose)
        }
    }

    /**
     * Bu karenin model ciktisi.
     *
     * Taraf secimi `featureExtractor`'dan GERI KULLANILIYOR, yeniden hesaplanmiyor:
     * iki ayri secici iki farkli tarafa karar verebilir ve o zaman feature vektoru
     * ile kural motoru farkli vucut yarilarina bakar. Offline etiketleyici
     * (`SequenceLabeler`) de ayni tek-secici desenini kullaniyor.
     */
    private fun classify(pose: PoseFrame, features: PushUpFeatures): ClassifierOutput? {
        val model = classifier ?: return null
        val basis = pose.normalizationBasis() ?: return null
        val choice = features.side ?: return null
        val vector = PoseFeatures.extract(pose, basis, choice) ?: return null
        return model.classify(vector)
    }

    /**
     * Yeni bir sete gecerken: sayac sifirlanir, kalibrasyon ve form referansi KORUNUR.
     *
     * @return Kapanan set, ya da acik set bos ise `null`.
     */
    fun startNewSet(): CompletedSet? {
        val closed = setTracker.finishSet()
        repFsm.reset()
        featureExtractor.reset()
        smoother.reset()
        setupValidator.reset()
        lastRep = null
        lastOutput = null
        lastFindings = emptyList()
        // Yeni SET, ayni kisi: form referansi KORUNUR. Kisinin hareket araligi
        // setler arasinda degismez; sifirlamak her sette ilk tekrari kor birakirdi.
        // Model varsa kalibrasyon hic olmadi, yine de dogrudan sayima donuluyor.
        phase = if (classifier != null || calibration != null) {
            SessionPhase.COUNTING
        } else {
            SessionPhase.SETUP
        }
        // Yeni sete baslarken kullanici tepede olmayabilir.
        awaitingTop = phase == SessionPhase.COUNTING
        return closed
    }

    /**
     * Oturumu bitirir ve kaydi uretir.
     *
     * @return Kayit, ya da hicbir tekrar yapilmadiysa `null` — bos oturum yazilmaz.
     */
    fun finishWorkout(id: String): WorkoutRecord? = setTracker.toRecord(id)

    /** Her seyi sifirlar — kalibrasyon dahil. Yeni kullanici ya da yeni egzersiz. */
    fun reset() {
        smoother.reset()
        featureExtractor.reset()
        setupValidator.reset()
        calibrationCollector.reset()
        repFsm.reset()
        calibration = null
        lastRep = null
        lastOutput = null
        lastFindings = emptyList()
        justCompletedSet = null
        formAnalyzer.reset()
        setTracker.reset()
        awaitingTop = false
        lastSmoothedPose = PoseFrame.EMPTY
        phase = SessionPhase.SETUP
    }

    // -----------------------------------------------------------------------

    private fun runCalibration(
        setup: SetupResult,
        features: PushUpFeatures,
        pose: PoseFrame,
    ): SessionState {
        val progress = calibrationCollector.collect(features, pose.timestampNanos)

        progress.calibration?.let {
            calibration = it
            phase = SessionPhase.COUNTING
            awaitingTop = true
        }

        return state(setup, features, phaseSignal = null, calibrationProgress = progress)
    }

    private fun runCounting(
        setup: SetupResult,
        features: PushUpFeatures,
        pose: PoseFrame,
    ): SessionState {
        val phaseSignal = if (classifier != null) {
            // Model yolu: sinyal agin olasiligindan turuyor, kalibrasyon yok.
            lastOutput?.phaseSignal()
        } else {
            // Kural yolu: faz sinyali KISISEL — ayni ham aci, iki kullanicida
            // farkli p uretir.
            val cal = calibration ?: return state(setup, features, phaseSignal = null)
            features.elbowAngle?.let(cal::phaseSignal)
        }

        // Kullanici tepeye donene kadar FSM'e dokunmuyoruz (bkz. [awaitingTop]).
        if (awaitingTop) {
            if (phaseSignal != null && phaseSignal > fsmConfig.exitTop) awaitingTop = false
            return state(setup, features, phaseSignal)
        }

        // Form gozlemi FSM'den ONCE: tekrarin son karesi de sayilmali.
        formAnalyzer.observe(features, repFsm.state)

        repFsm.update(phaseSignal, pose.timestampNanos)?.let { summary ->
            lastRep = summary
            // Form yorumu YALNIZCA sayilan tekrarlarda. Sayilmayan bir tekrar
            // zaten eksik/bozuk; ustune "yeterince inmedin" demek, kullaniciya
            // ayni seyi iki kez farkli kelimelerle soylemek olur.
            lastFindings = if (summary.isCounted) formAnalyzer.onRepEnd(summary) else emptyList()
            setTracker.onRep(summary, lastFindings, pose.timestampNanos)
        }

        // Dinlenme suresi dolduysa set kapanir.
        justCompletedSet = setTracker.tick(pose.timestampNanos)

        return state(setup, features, phaseSignal)
    }

    private fun state(
        setup: SetupResult,
        features: PushUpFeatures,
        phaseSignal: Float?,
        calibrationProgress: CalibrationProgress? = null,
    ) = SessionState(
        phase = phase,
        pose = lastSmoothedPose,
        setup = setup,
        features = features,
        calibrationProgress = calibrationProgress,
        calibration = calibration,
        phaseSignal = phaseSignal,
        repState = repFsm.state,
        repCount = repFsm.repCount,
        lastRep = lastRep,
        classifierOutput = lastOutput,
        usesClassifier = classifier != null,
        formFindings = lastFindings,
        hasFormReference = formAnalyzer.hasReference,
        completedSet = justCompletedSet,
        setIndex = setTracker.currentSetIndex,
        sessionReps = setTracker.totalReps,
    )
}

/**
 * Oturumun hangi asamada oldugu.
 *
 * Sira sabittir ve atlanmaz: kurulum dogrulanmadan kalibre edilmez, kalibrasyon
 * bitmeden sayilmaz. "Esikler kisisel kalibrasyona goreli tanimlanir" kuralinin
 * akistaki karsiligi budur.
 */
enum class SessionPhase {
    /** Kamera kurulumu bekleniyor. */
    SETUP,

    /** 3 kontrollu tekrar toplaniyor. */
    CALIBRATING,

    /** Tekrar sayiliyor. */
    COUNTING,
}

/** Bir frame islendikten sonraki tam oturum durumu. UI bunu cizer, karar vermez. */
data class SessionState(
    val phase: SessionPhase,
    /** Smoothed poz — iskelet cizimi bundan yapilir, ham pozdan degil. */
    val pose: PoseFrame,
    val setup: SetupResult,
    val features: PushUpFeatures,
    /** Yalnizca [SessionPhase.CALIBRATING] sirasinda dolu. */
    val calibrationProgress: CalibrationProgress?,
    val calibration: PersonalCalibration?,
    /** `p in [0,1]`; olculemediyse `null`. */
    val phaseSignal: Float?,
    val repState: RepState,
    val repCount: Int,
    /** En son sonuclanan tekrar — sayilmayanlar dahil. */
    val lastRep: RepSummary?,
    /** Modelin bu kare icin urettigi olasiliklar; model yoksa `null`. */
    val classifierOutput: ClassifierOutput? = null,
    /** Sayim modelden mi geliyor yoksa kuraldan mi — UI'da gostermek icin. */
    val usesClassifier: Boolean = false,
    /** Son SAYILAN tekrarin form bulgulari, onceliğe gore sirali. */
    val formFindings: List<FormFinding> = emptyList(),
    /**
     * Kisisel form referansi olustu mu?
     *
     * Ilk tekrarda `false`: "yeterince indin mi" sorusu kisinin KENDI dibine gore
     * anlamli ve o dip henuz bilinmiyor. UI bu durumda form yorumu beklememeli.
     */
    val hasFormReference: Boolean = false,
    /** Bu karede bir set kapandiysa o set; yalnizca BIR kare dolu kalir. */
    val completedSet: CompletedSet? = null,
    /** Kacinci settesin (1'den baslar). */
    val setIndex: Int = 1,
    /** Oturumun tamami boyunca sayilan tekrar — [repCount] yalnizca bu seti sayar. */
    val sessionReps: Int = 0,
) {
    /**
     * Ekranda gosterilecek faz: `TOP` / `BOTTOM` / `NOT_PUSHUP`.
     *
     * Model varsa dogrudan onun karari. Model yoksa FSM durumundan turetiliyor,
     * boylece UI iki yolda da ayni sekilde yazilabiliyor.
     */
    val displayPhase: PhaseClass?
        get() = when {
            classifierOutput != null -> classifierOutput.best
            !setup.isReady -> PhaseClass.NOT_PUSHUP
            phase != SessionPhase.COUNTING -> null
            repState == RepState.BOTTOM || repState == RepState.DESCENDING -> PhaseClass.BOTTOM
            else -> PhaseClass.TOP
        }
}
