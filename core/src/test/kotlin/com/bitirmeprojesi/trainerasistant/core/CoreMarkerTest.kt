package com.bitirmeprojesi.trainerasistant.core

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * GEÇİCİ — ADIM 7'de `PoseFrame` testleri gelince silinecek.
 *
 * Bu test bir iş mantığını doğrulamıyor. Tek amacı :core modülünün JVM test hattının
 * (emülatörsüz, cihazsız) çalıştığını kanıtlamak. ADIM 8'den itibaren buraya
 * pose-math test vektörleri gelecek.
 */
class CoreMarkerTest {

    @Test
    fun `core modulu derleniyor ve JVM testleri kosuyor`() {
        assertEquals("trainer-assistant-core", CoreMarker.NAME)
    }
}
