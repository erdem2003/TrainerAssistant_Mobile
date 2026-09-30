plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.bitirmeprojesi.trainerasistantmobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bitirmeprojesi.trainerasistantmobile"
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Sunucu adresi (ADR 0020): Firebase Hosting, `/v1/...` yollarını her
        // servisin kendi Cloud Run örneğine yönlendiriyor (firebase/firebase.json
        // rewrites). Adres burada tek yerde; `BuildConfig.API_BASE_URL` ile okunuyor.
        // Yerel geliştirme için ngrok'a dönülecekse eski değer:
        // https://cardiac-dawdler-animating.ngrok-free.dev/
        buildConfigField("String", "API_BASE_URL", "\"https://nabiz-trainer.web.app/\"")

        // Canlı ortak antrenman soketi (ADR 0014). Firebase Hosting WebSocket
        // taşımadığı için DOĞRUDAN chat servisinin Cloud Run adresi.
        buildConfigField("String", "WS_BASE_URL", "\"wss://chat-932371692737.europe-west1.run.app/ws\"")

        // AdMob (ADR 0019). defaultConfig'te GOOGLE'IN TEST KİMLİKLERİ: debug
        // derlemede kendi gerçek reklamına tıklamak AdMob politikasına aykırı ve
        // hesabı kapattırabilir. Gerçek kimlikler yalnızca `release`'de (aşağıda).
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        // Geliştiricinin kendi telefonu AdMob TEST CİHAZI: gerçek birimlerden bile
        // "Test Ad" döner, kendi reklamını görmek/tıklamak geçersiz trafik sayılmaz.
        // Kimlik cihaza özel (logcat: setTestDeviceIds) — başka kullanıcıyı etkilemez.
        // Virgülle ayrılmış: Samsung SM-A137F, Xiaomi M2004J19C.
        buildConfigField("String", "ADMOB_TEST_DEVICE_IDS", "\"9185EF73BDD99C845B356C7AC4BC2AD3,26B7C235059FD35A8D9DBF7EFA95621D\"")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
        // Ödüllü video (Nabız+). Google'ın test birimi SSV'yi BİZİM sunucumuza göndermez;
        // uçtan uca ödül için AdMob'daki gerçek birim (SSV adresi tanımlı) gerekir.
        buildConfigField("String", "ADMOB_REWARDED_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
        // Yerel gelişmiş (native advanced) — Google test birimi.
        buildConfigField("String", "ADMOB_NATIVE_ID", "\"ca-app-pub-3940256099942544/2247696110\"")
    }

    buildTypes {
        release {
            // AdMob — "Nabız" uygulaması (AdMob uygulama no. 6061941421).
            manifestPlaceholders["admobAppId"] = "ca-app-pub-6853560682955077~6061941421"
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-6853560682955077/2370108424\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-6853560682955077/4557288066\"")
            // Yerel reklam: AdMob'da "Yerel gelişmiş" birim açılınca kimliği buraya.
            // Boş kaldıkça release'de yerel reklam isteği ATILMAZ (NativeAdCard).
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // .tflite sikistirilmamali: Interpreter modeli dosyadan BELLEGE ESLEYEREK
        // okuyor. Sikistirilmis asset eslenemez, once acilip kopyalanmasi gerekir —
        // hem RAM hem acilis suresi.
        noCompress += "tflite"
    }
}

dependencies {

    // Analiz çekirdeği — saf JVM modülü (ADR 0008).
    // Bağımlılık tek yönlüdür: :app -> :core. Ters yön asla kurulmaz.
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    // CameraX — kamera pipeline'i (ADIM 3)
    implementation(libs.androidx.camera.core)       // temel API'ler, use case tanimlari
    implementation(libs.androidx.camera.camera2)    // Camera2 donanim katmanina kopru
    implementation(libs.androidx.camera.lifecycle)  // kamerayi Activity lifecycle'ina baglar
    implementation(libs.androidx.camera.view)       // PreviewView

    // ML Kit Pose Detection — 33 landmark (ADIM 5)
    implementation(libs.mlkit.pose.detection)

    // TensorFlow Lite — faz siniflandirici (TOP / BOTTOM / NOT_PUSHUP).
    // Model app/src/main/assets/pose_classifier.tflite icinde, 5.4 KB.
    // :core'a konulamaz — orasi saf JVM (ADR 0008); :core arayuzu tanimlar,
    // :app kosturur.
    implementation(libs.tflite)

    // --- Ag (ADR 0009: tek gercek kaynak sunucu) ---
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // --- Hilt: bagimlilik enjeksiyonu ---
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // --- Navigation & ViewModel ---
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // --- Firebase (ADR 0019): kimlik (e-posta + Google), sohbet dinleyicisi, medya ---
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play.services)

    // --- AdMob + AB onay formu ---
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.guava)

    // Token saklama. Room degil: bu bir OTURUM ANAHTARI, kullanici verisi degil.
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}