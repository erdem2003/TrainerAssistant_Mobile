plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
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

        // Sunucu adresi — gelistirme PC'sinin LAN IP'si (api-gateway, nginx).
        //
        // Telefon ve PC AYNI Wi-Fi AGINDA olmak zorunda. Ag degisirse ya da
        // yonlendirici PC'ye yeni bir IP verirse bu deger elle guncellenmeli;
        // adres burada tek yerde duruyor, `BuildConfig.API_BASE_URL` ile okunuyor.
        //
        // Alternatif `adb reverse tcp:18080 tcp:18080` + 127.0.0.1'dir; USB'ye
        // bagli calisir ama agdan bagimsizdir.
        //
        // Duz HTTP kullaniliyor: Android 9+ varsayilan olarak engeller, bu yuzden
        // `res/xml/network_security_config.xml` yalnizca bu adres icin istisna
        // taniyor. TLS, servisler dagitildiginda eklenecek.
        buildConfigField("String", "API_BASE_URL", "\"http://192.168.1.22:18080/\"")

        // Gercek zamanli baglanti (ADR 0014). AYNI gateway, AYNI IP — yalnizca
        // sema `ws://`. `network_security_config.xml`'de ayrica bir istisna
        // GEREKMIYOR: cleartext izni domain bazli, protokolden bagimsiz.
        buildConfigField("String", "WS_BASE_URL", "\"ws://192.168.1.22:18080/ws\"")
    }

    buildTypes {
        release {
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