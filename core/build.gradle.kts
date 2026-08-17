import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// :core — saf JVM modülü (ADR 0008)
//
// Burada Android plugin'i YOKTUR ve olmayacaktır. Bu kasıtlıdır:
// pose matematiği, feature extraction, state machine ve kural motoru burada yaşar.
// `import android.*` yazmak derleme hatası verir — kural yazıya değil derleyiciye emanet.
//
// Karşılığında: testler emülatörsüz, saniyeler içinde koşar.
// Bağımlılık yönü tek yönlüdür: :app -> :core

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    // Üçüncü parti bağımlılık eklenmez. Kotlin stdlib + test kütüphanesi yeterli.
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()

    // Veri seti aracina (DatasetToolTest) yol geçirmek için. Gradle sistem
    // özelliklerini test JVM'ine kendiliğinden aktarmaz.
    // Bu özellikler verilmezse araç `assumeTrue` ile atlanır; normal test koşusu
    // etkilenmez.
    listOf("poserec.dir", "dataset.out", "trace", "exercise", "model.txt").forEach { key ->
        System.getProperty(key)?.let { systemProperty(key, it) }
    }

    testLogging {
        showStandardStreams = true
    }
}
