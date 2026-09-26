package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.ml.ClassifierOutput
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClass
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClassifier
import com.bitirmeprojesi.trainerasistant.core.ml.PoseFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.CalibrationCollector
import com.bitirmeprojesi.trainerasistant.core.pose.FormFinding
import com.bitirmeprojesi.trainerasistant.core.pose.CalibrationProgress
import com.bitirmeprojesi.trainerasistant.core.pose.PersonalCalibration
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.PoseSmoother
import com.bitirmeprojesi.trainerasistant.core.pose.ExerciseFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.PushUpFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.RepFsm
import com.bitirmeprojesi.trainerasistant.core.pose.RepFsmConfig
import com.bitirmeprojesi.trainerasistant.core.pose.RepState
import com.bitirmeprojesi.trainerasistant.core.pose.RepSummary
import com.bitirmeprojesi.trainerasistant.core.pose.SetupResult
import com.bitirmeprojesi.trainerasistant.core.pose.SetupValidator
import com.bitirmeprojesi.trainerasistant.core.pose.normalizationBasis
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistant.core.workout.RestState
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
    /**
     * Hangi egzersiz — kurulum kapisi, FSM esikleri, feature cikarimi ve form yorumu
     * hepsi buradan gelir. Once bunlar ayri parametrelerdi ve feature cikarici hic
     * disaridan verilemiyordu; mekik eklenirken bu kirilma noktasi cikti (ADR 0011).
     */
    private val profile: ExerciseProfile = ExerciseProfile.PUSH_UP,
    /**
     * Faz sinifi landirici. `null` ise KURAL TABANLI yol kosulur (kalibrasyon +
     * profilin faz sinyali esigi).
     *
     * MODEL VARSA KALIBRASYON ATLANIR. Sebep dongusellik degil, gereksizlik:
     * kalibrasyonun isi kisinin hareket araligini olcup esigi ona gore koymakti.
     * Ag zaten kisiden bagimsiz ogrenildi — 101 kayitla egitildi ve gorulmemis
     * kisilerde global esikten %20 daha iyi cikti (bkz. trainer_ann/OZET.md §6.1).
     * Kullanicidan 3 kontrollu tekrar istemek, cevabi zaten bilinen bir soruyu
     * sormaktir.
     */
    private val classifier: PhaseClassifier? = null,
    setConfig: SetConfig = SetConfig(),
    /**
     * Hatali tekrarlarin kac tanesi oynatilmak uzere saklansin.
     *
     * `0` verilirse tampon hic doldurulmaz — kare saklamanin bedeli tamamen
     * kalkar. Sinirli tutulmasinin gerekcesi [RepFrameBuffer]'da.
     */
    private val maxRetainedClips: Int = DEFAULT_RETAINED_CLIPS,
) {
    private val fsmConfig: RepFsmConfig = profile.fsmConfig
    private val smoother = PoseSmoother()
    private val analyzer = profile.analyzer()
    private val setupValidator = SetupValidator(profile.setupConfig)
    private val calibrationCollector = CalibrationCollector()
    private val repFsm = RepFsm(fsmConfig)
    private val setTracker = SetTracker(setConfig)
    private val frameBuffer = RepFrameBuffer()

    /**
     * Bu setteki hatali tekrarlarin klipleri.
     *
     * DEGISMEZ LISTE, HER KAREDE YENIDEN URETILMIYOR: [SessionState] her karede
     * olusturuluyor ve icine `toList()` koymak saniyede 15-30 kopya demek olurdu.
     * Liste yalnizca yeni bir klip eklendiginde degisiyor; [state] onu referansla
     * tasiyor.
     */
    private var clips: List<RepClip> = emptyList()

    /**
     * Bu setin İLK hatasız tekrarının klibi (D2 — yan yana karşılaştırma).
     *
     * NEDEN AYRI ALAN, `clips` DEĞİL: [retainClip] yalnızca HATALI tekrarları
     * saklıyor ("temiz tekrarı izlemek bilgi taşımıyor" — bkz. `runCounting`).
     * O karar hâlâ doğru; karşılaştırma ekranı ayrı bir ihtiyaç ve tek bir
     * referans klip yeterli — setin HER temiz tekrarını tutmanın burada
     * hiçbir tüketicisi yok.
     */
    private var cleanClip: RepClip? = null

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

    /** Bu frame'in model ciktisi — UI faz rozetini bundan uretir. */
    private var lastOutput: ClassifierOutput? = null

    /**
     * Setler arasi dinlenme durumu; set aciksa `null`.
     *
     * [justCompletedSet]'in aksine BIR KARE DEGIL, dinlenme boyunca dolu kaliyor:
     * biri "olay oldu" bildirimi, digeri "su an suren bir durum".
     */
    private var restState: RestState? = null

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
     * Kurulumun GERCEKTEN hazir gorulduğu son an — [effectivelyReady]'nin toleransi.
     *
     * NEDEN GEREKLI:
     * Push-up/squat/mekigin bugunku kurulum kapisi (`torso_inclination`, `knee_angle`)
     * tekrar BOYUNCA sabit — bir kare bile duşmesi gercekten kadraj dişina cikmak
     * demektir. Ama motor genel: gelecekte kurulum kapisi feature'i REP BOYUNCA
     * sabit OLMAYAN bir egzersiz eklenirse (ornegin bar'a asili durmanin ANLIK
     * bir olcutle ayirt edilip tekrarin tepesinde dogal olarak zayiflamasi),
     * katı `!setup.isReady` kontrolu bu farki bilmez: her tekrarin en zorlandigi
     * noktasinda kalibrasyon/sayim kesilir, ilerleme sifirlanir. Bu tam olarak
     * boyle bir denemede (Faz 16, sonradan geri alindi) gercek cihazda 0/0
     * donguyu olarak yakalandi.
     *
     * COZUM EGZERSIZE OZEL DEGIL, GENEL: [READY_GRACE_NANOS] kadar kisa bir
     * toleransla "az once hazirdik" durumunu koruyoruz. Squat/mekik/sinavda
     * kapi zaten hic dusmedigi icin bu tolerans PRATIKTE HIC DEVREYE GIRMEZ —
     * davranışları degismiyor. Ayni sinir deger `CalibrationCollector.MAX_GAP_MS`
     * ile TUTARLI tutuldu (iki farkli "ne kadar kesinti tolere edilir" sabiti
     * tutmanin gerekcesi yok).
     */
    private var lastReadyNanos: Long = 0L

    /**
     * `setup.isReady` yerine kullanilir: anlik bir kare kaybini (bkz. [lastReadyNanos]
     * KDoc'u) gercek kurulum bozulmasindan ayirir.
     *
     * GUVENLIK SINIRI KORUNUYOR: tolerans yalnizca "az once hazirdik" durumuna
     * uygulanir — kullanici GERCEKTEN kadraj disina cikarsa (>500ms) tolerans
     * biter ve normal davranışa (ilerleme durur) donülür. `CalibrationCollector`
     * kendi `signal_gap_ms` mantigiyla zaten yarim kalan tekrari ayrica atiyor —
     * bu iki katmanli koruma bilerek: biri "kapi ne zaman kapanir" karar veriyor,
     * digeri "kapi acikken toplanan veri gecerli mi" karar veriyor.
     */
    private fun effectivelyReady(setup: SetupResult, timestampNanos: Long): Boolean {
        if (setup.isReady) {
            lastReadyNanos = timestampNanos
            return true
        }
        return lastReadyNanos != 0L && timestampNanos - lastReadyNanos <= READY_GRACE_NANOS
    }

    /**
     * @param rawFrame ML Kit adapter'inin urettigi HAM frame (smoothing burada yapilir).
     * @param fps Olculen kamera FPS'i — isik kontrolu icin.
     */
    fun update(rawFrame: PoseFrame, fps: Double): SessionState {
        // ★ "YALNIZCA BIR KARE" GARANTISI BURADA ★
        // Alan her karenin BASINDA temizleniyor; dolduran tek yer
        // [handleSetClosure]. Once boyle degildi ve erken donus dallari alani hic
        // ellemiyordu: set kapandiktan hemen sonra kullanici dogrulup kadraji
        // bozarsa (tipik davranis) ayni "set bitti" olayi her karede yeniden
        // yayinlaniyordu.
        justCompletedSet = null

        // Sira baglayici (ADR 0004): smoothing -> normalizasyon -> feature.
        val pose = smoother.smooth(rawFrame)
        lastSmoothedPose = pose
        val features = analyzer.extract(pose)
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
        //
        // `setup.isReady` DEGIL `effectivelyReady`: anlik bir kare kaybina KISA
        // tolerans taniniyor (bkz. [lastReadyNanos] KDoc'u). Push-up/squat/mekikte
        // kapi hic dusmedigi icin bu satir onlarin davranışını degistirmiyor.
        if (!effectivelyReady(setup, pose.timestampNanos)) {
            val summary = if (phase == SessionPhase.COUNTING) {
                repFsm.update(null, pose.timestampNanos)
            } else {
                null
            }
            summary?.let { lastRep = it }

            // ★ ZAMAN BURADA DA AKIYOR ★
            // Once yalnizca `restState` guncelleniyordu; `tick` cagrilmiyordu.
            // Sonuc: kadraj disinda gecen sure "hic yasanmamis" gibi birikiyor,
            // kullanici geri girdigi anda `runCounting` o birikmis sureyi bir
            // kerede goruyor ve seti TAM KULLANICI BASLARKEN kapatiyordu —
            // ustelik dinlenme sayaci coktan dolmus oldugu icin geri sayim hic
            // gorunmuyordu. Kurulum bozukken kullanici zaten calismiyor; sureyi
            // zamaninda islemek dogru olan.
            handleSetClosure(setTracker.tick(pose.timestampNanos))
            restState = setTracker.restState(pose.timestampNanos)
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
     * Taraf secimi `analyzer`'dan GERI KULLANILIYOR, yeniden hesaplanmiyor:
     * iki ayri secici iki farkli tarafa karar verebilir ve o zaman feature vektoru
     * ile kural motoru farkli vucut yarilarina bakar. Offline etiketleyici
     * (`SequenceLabeler`) de ayni tek-secici desenini kullaniyor.
     */
    private fun classify(pose: PoseFrame, features: ExerciseFeatures): ClassifierOutput? {
        val model = classifier ?: return null
        val basis = pose.normalizationBasis() ?: return null
        val choice = features.side ?: return null
        // Hangi sutunlarin cikarilacagini MODEL soyluyor: her egzersizin agi farkli
        // bir alt kumeyle egitildi (bkz. PhaseClassifier.featureIndices).
        val vector = PoseFeatures.extract(pose, basis, choice, model.featureIndices) ?: return null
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
        analyzer.reset()
        smoother.reset()
        setupValidator.reset()
        lastRep = null
        lastOutput = null
        lastFindings = emptyList()
        // ★ KLIPLER YENI SETTE ATILIYOR ★
        // Ozet karti kapandi, kullanici devam ediyor. Kliplerin tasinmasi hem
        // bellegi set sayisiyla buyuturdu hem de tekrar numaralari carpisirdi:
        // her sette 1'den basliyorlar.
        clips = emptyList()
        cleanClip = null
        frameBuffer.clear()
        lastReadyNanos = 0L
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
    fun finishWorkout(id: String): WorkoutRecord? =
        setTracker.toRecord(id, profile.exerciseId)

    /** Her seyi sifirlar — kalibrasyon dahil. Yeni kullanici ya da yeni egzersiz. */
    fun reset() {
        smoother.reset()
        analyzer.reset()
        setupValidator.reset()
        calibrationCollector.reset()
        repFsm.reset()
        calibration = null
        lastRep = null
        lastOutput = null
        lastFindings = emptyList()
        justCompletedSet = null
        restState = null
        clips = emptyList()
        cleanClip = null
        frameBuffer.clear()
        setTracker.reset()
        awaitingTop = false
        lastSmoothedPose = PoseFrame.EMPTY
        lastReadyNanos = 0L
        phase = SessionPhase.SETUP
    }

    // -----------------------------------------------------------------------

    private fun runCalibration(
        setup: SetupResult,
        features: ExerciseFeatures,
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
        features: ExerciseFeatures,
        pose: PoseFrame,
    ): SessionState {
        val phaseSignal = if (classifier != null) {
            // Model yolu: sinyal agin olasiligindan turuyor, kalibrasyon yok.
            lastOutput?.phaseSignal()
        } else {
            // Kural yolu: faz sinyali KISISEL — ayni ham aci, iki kullanicida
            // farkli p uretir.
            val cal = calibration ?: return state(setup, features, phaseSignal = null)
            features.phaseSignalRaw?.let(cal::phaseSignal)
        }

        // ★ SMOOTHED KARE SAKLANIYOR, HAM OLAN DEGIL ★
        // `SessionRecorder` (veri seti kaydi) tam tersini yapiyor ve dogrusu o:
        // orada kayit boru hattinin GIRDISI olmali ki smoothing sonradan
        // degistirilebilsin. Burada amac farkli — kullaniciya "az once ne yaptin"
        // gostermek. Gosterilen iskelet, canli ekranda gordugunun aynisi olmali.
        //
        // `awaitingTop` KONTROLUNDEN ONCE: tekrar o bekleme sirasinda basliyor
        // olabilir ve baslangic kareleri de klibe girmeli.
        if (maxRetainedClips > 0) frameBuffer.record(pose)

        // Kullanici tepeye donene kadar FSM'e dokunmuyoruz (bkz. [awaitingTop]).
        if (awaitingTop) {
            if (phaseSignal != null && phaseSignal > fsmConfig.exitTop) awaitingTop = false
            return state(setup, features, phaseSignal)
        }

        // Form gozlemi FSM'den ONCE: tekrarin son karesi de sayilmali.
        analyzer.observe(repFsm.state)

        repFsm.update(phaseSignal, pose.timestampNanos)?.let { summary ->
            lastRep = summary
            // Form yorumu YALNIZCA sayilan tekrarlarda. Sayilmayan bir tekrar
            // zaten eksik/bozuk; ustune "yeterince inmedin" demek, kullaniciya
            // ayni seyi iki kez farkli kelimelerle soylemek olur.
            lastFindings = if (summary.isCounted) analyzer.onRepEnd(summary) else emptyList()
            setTracker.onRep(summary, lastFindings, pose.timestampNanos)

            // Klip YALNIZCA sayilan VE hatali tekrarlar icin. Sayilmayan tekrarin
            // zaten bir form yorumu yok; temiz tekrari izlemek de bilgi tasimiyor.
            if (summary.isCounted && lastFindings.isNotEmpty()) {
                retainClip(summary, pose.timestampNanos)
            } else if (summary.isCounted && lastFindings.isEmpty() && cleanClip == null) {
                // D2: setin ILK temiz tekrari referans olarak saklanir.
                frameBuffer.slice(pose.timestampNanos, summary.durationSeconds)?.let { clip ->
                    cleanClip = clip.copy(repIndex = setTracker.currentRepCount, errors = emptyList())
                        .also { it.isTruncated = clip.isTruncated }
                }
            }
        }

        // Dinlenme suresi dolduysa set kapanir.
        handleSetClosure(setTracker.tick(pose.timestampNanos))
        restState = setTracker.restState(pose.timestampNanos)

        return state(setup, features, phaseSignal)
    }

    /**
     * Otomatik kapanan seti yayinlar ve set-yerel durumu sifirlar.
     *
     * ★ NEDEN SIFIRLAMA BURADA DA GEREKLI ★
     * Sifirlama yalnizca [startNewSet]'te vardi; `tick` ile kapanan sette
     * yapilmiyordu. Uc gorunur sonucu vardi:
     *  1. `repFsm.repCount` devam ediyordu — yeni setin ilk tekrari 1 yerine
     *     13 gosteriyordu (`SessionState.repCount` "yalnizca bu seti sayar" diyor).
     *  2. `WorkoutControls` `currentSetReps > 0` ile "set surüyor" saniyordu;
     *     "Set bitir"e basildiginda `finishSet()` bos set icin `null` donuyor ve
     *     hicbir sey olmuyordu.
     *  3. `clips` temizlenmedigi icin yeni setin 1'den baslayan `repIndex`leri
     *     eski kliplerle carpisiyordu (bkz. [startNewSet]'teki ayni gerekce).
     *
     * `smoother` ve `setupValidator` BILEREK sifirlanmiyor: ikisi de kameraya
     * ait, sete degil. Kalibrasyon da korunuyor — ayni kisi devam ediyor.
     */
    private fun handleSetClosure(closed: CompletedSet?) {
        justCompletedSet = closed
        if (closed == null) return

        repFsm.reset()
        analyzer.reset()
        lastRep = null
        lastFindings = emptyList()
        clips = emptyList()
        cleanClip = null
        frameBuffer.clear()
        // Kullanici sete tepeden baslamayabilir; ayni gerekce [startNewSet]'te.
        awaitingTop = true
    }

    /**
     * Biten hatali tekrarin klibini saklar.
     *
     * ★ TEKRAR NUMARASI SET TAKIPCISINDEN ALINIYOR ★
     * `setTracker.currentRepCount` bu tekrar eklendikten SONRAKI sayi, yani
     * tekrarin set icindeki sirasi. Ayri bir sayac tutmak ayni bilgiyi iki yerde
     * tutmak olurdu ve sayilmayan tekrarlar yuzunden ikisi kolayca ayrisirdi.
     */
    private fun retainClip(summary: RepSummary, endNanos: Long) {
        val clip = frameBuffer.slice(endNanos, summary.durationSeconds) ?: return

        val stored = clip.copy(
            repIndex = setTracker.currentRepCount,
            errors = lastFindings.map { it.error },
        ).also { it.isTruncated = clip.isTruncated }

        // EN ESKI ATILIYOR: ozet kartinda gorulen set en son yapilan set ve
        // kullanicinin ilgilendigi tekrarlar da onun icinde.
        clips = (clips + stored).takeLast(maxRetainedClips)
    }

    private fun state(
        setup: SetupResult,
        features: ExerciseFeatures,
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
        hasFormReference = analyzer.hasReference,
        completedSet = justCompletedSet,
        setIndex = setTracker.currentSetIndex,
        sessionReps = setTracker.totalReps,
        rest = restState,
        repClips = clips,
        cleanClip = cleanClip,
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
    val features: ExerciseFeatures,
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
    /** Setler arasi dinlenme; aktif set varsa `null`. */
    val rest: RestState? = null,
    /**
     * Bu setteki HATALI tekrarlarin oynatilabilir klipleri.
     *
     * Temiz tekrarlar YOK ve butun tekrarlar da yok — gerekcesi [RepClip]'te.
     * Yeni sette temizleniyor.
     */
    val repClips: List<RepClip> = emptyList(),
    /**
     * Bu setin İLK hatasız tekrarının klibi (D2 — yan yana karşılaştırma).
     * `null` = bu sette henüz hatasız sayılan tekrar yok.
     */
    val cleanClip: RepClip? = null,
) {
    /** Verilen tekrarin klibi; yoksa `null` (temiz tekrar ya da tampon kacirdi). */
    fun clipFor(repIndex: Int): RepClip? = repClips.firstOrNull { it.repIndex == repIndex }
    /**
     * Ekranda gosterilecek faz: [PhaseClass.START] / [PhaseClass.PEAK] / [PhaseClass.OTHER].
     *
     * Model varsa dogrudan onun karari. Model yoksa FSM durumundan turetiliyor,
     * boylece UI iki yolda da ayni sekilde yazilabiliyor.
     *
     * FSM'in `BOTTOM`/`DESCENDING` durumlari [PhaseClass.PEAK]'e esleniyor: ikisi de
     * "hareketin zorlanma tarafi" demek. Isimler farkli cunku FSM yonu (asagi/yukari),
     * sinif ise rolu (dinlenme/zorlanma) anlatiyor — mekikte bu ikisi ters yonlerde.
     */
    val displayPhase: PhaseClass?
        get() = when {
            classifierOutput != null -> classifierOutput.best
            !setup.isReady -> PhaseClass.OTHER
            phase != SessionPhase.COUNTING -> null
            repState == RepState.BOTTOM || repState == RepState.DESCENDING -> PhaseClass.PEAK
            else -> PhaseClass.START
        }
}

/**
 * Kac hatali tekrar klibi saklanir.
 *
 * 8: bir sette bundan fazla hatali tekrar varsa sorun tek tek tekrarlarda degil,
 * ve kullanici sekiz klip izlemez. Ust sinir bellegi de sabitliyor —
 * 8 × ~4 saniye × 15 FPS ≈ 480 kare, tampon boyutuyla ayni buyukluk sinifinda.
 */
private const val DEFAULT_RETAINED_CLIPS = 8

/**
 * [WorkoutSession.effectivelyReady] toleransi, nanosaniye.
 *
 * `CalibrationCollector.MAX_GAP_MS` (500ms) ile AYNI deger — iki farkli "ne kadar
 * kesinti tolere edilir" sabiti tutmanin gerekcesi yok, ikisi de ayni soruyu
 * cevapliyor: "bu kisa kesinti gercek mi, olcum gurultusu mu".
 */
private const val READY_GRACE_MS = 500L
private const val READY_GRACE_NANOS = READY_GRACE_MS * 1_000_000L
