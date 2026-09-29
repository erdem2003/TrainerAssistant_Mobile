package com.bitirmeprojesi.trainerasistantmobile.data.local

import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord

/**
 * Misafir modu: hesap açmadan yapılan TEK deneme antrenmanı.
 *
 * Kamera, sayım ve form analizi zaten cihazda çalışıyor (ADR 0002); hesap
 * yalnızca kaydı sunucuya yazmak için gerekli. Kullanıcı önce değeri görür,
 * sonra hesap açar — kayıt duvarı en büyük düşüş noktası.
 *
 * Kayıt BELLEKTE bekler ve giriş yapılınca yüklenir (`RootViewModel`).
 * Uygulama tamamen kapatılırsa kaybolur: `WorkoutUploadViewModel`'in bekleyen
 * kaydıyla aynı, bilinen sınır (ADR 0009 — kalıcı yerel kuyruk yok).
 */
object GuestWorkout {
    @Volatile
    var pending: WorkoutRecord? = null

    fun take(): WorkoutRecord? = pending.also { pending = null }
}
