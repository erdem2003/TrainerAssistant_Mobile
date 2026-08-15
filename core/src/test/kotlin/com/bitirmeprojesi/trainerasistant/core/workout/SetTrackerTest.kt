package com.bitirmeprojesi.trainerasistant.core.workout

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.FormFinding
import com.bitirmeprojesi.trainerasistant.core.pose.RepOutcome
import com.bitirmeprojesi.trainerasistant.core.pose.RepSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ADIM 19 — tekrarlarin setlere, setlerin oturuma toplanmasi.
 */
class SetTrackerTest {

    private val second = 1_000_000_000L

    /** Testler saate bagli olmamali: duvar saati elle ilerletiliyor. */
    private var now = 1_000_000L
    private val clock = { now }

    private fun tracker(rest: Float = 20f) = SetTracker(SetConfig(restSeconds = rest), clock)

    private fun rep(counted: Boolean = true, eccentric: Float = 1f) = RepSummary(
        outcome = if (counted) RepOutcome.COUNTED else RepOutcome.TOO_FAST,
        durationSeconds = 2f,
        eccentricSeconds = eccentric,
        concentricSeconds = 1f,
        rom = 0.9f,
        phaseSignalMin = 0.05f,
        phaseSignalMax = 0.95f,
        validFrameRatio = 1f,
    )

    // ---------- toplama ----------

    @Test
    fun `sayilan tekrarlar sete eklenir`() {
        val t = tracker()

        t.onRep(rep(), emptyList(), second)
        t.onRep(rep(), emptyList(), 2 * second)

        assertEquals(2, t.currentRepCount)
        assertEquals(2, t.totalReps)
    }

    @Test
    fun `SAYILMAYAN tekrar kaydedilmez`() {
        // Kayit "ne yaptim" sorusunun cevabi; sayilmayan tekrar yapilmis sayilmiyor.
        val t = tracker()

        t.onRep(rep(counted = false), emptyList(), second)

        assertEquals(0, t.currentRepCount)
    }

    @Test
    fun `form hatalari tekrarla birlikte saklanir`() {
        val t = tracker()

        t.onRep(rep(), listOf(FormFinding(FormError.HIP_SAG, 0.05f)), second)
        val set = t.finishSet()!!

        assertEquals(listOf(FormError.HIP_SAG), set.reps.single().formErrors)
        assertEquals(1, set.repsWithErrors)
        assertEquals(mapOf(FormError.HIP_SAG to 1), set.errorCounts())
    }

    // ---------- otomatik set bitisi ----------

    @Test
    fun `dinlenme suresi dolunca set kapanir`() {
        val t = tracker(rest = 20f)

        t.onRep(rep(), emptyList(), second)
        assertNull("henuz erken", t.tick(10 * second))

        val set = t.tick(25 * second)
        assertNotNull("20 sn gecti, set kapanmali", set)
        assertEquals(1, set!!.repCount)
        assertEquals(1, set.index)
    }

    @Test
    fun `set kapandiktan sonra yeni set baslar`() {
        val t = tracker(rest = 20f)

        t.onRep(rep(), emptyList(), second)
        t.tick(25 * second)

        assertEquals(2, t.currentSetIndex)
        assertEquals(0, t.currentRepCount)

        t.onRep(rep(), emptyList(), 30 * second)
        assertEquals(1, t.currentRepCount)
        assertEquals(2, t.totalReps)
    }

    @Test
    fun `tekrarlar arasi kisa bosluk seti BOLMEZ`() {
        // Yorulan birinin son tekrarlari yavaslar; o seti bolmemeliyiz.
        val t = tracker(rest = 20f)

        t.onRep(rep(), emptyList(), second)
        assertNull(t.tick(15 * second))
        t.onRep(rep(), emptyList(), 16 * second)

        assertEquals(2, t.currentRepCount)
        assertEquals(1, t.currentSetIndex)
    }

    @Test
    fun `bos sette dinlenme sayaci calismaz`() {
        val t = tracker(rest = 20f)
        assertNull(t.tick(999 * second))
    }

    // ---------- elle bitirme ----------

    @Test
    fun `elle bitirme seti kapatir`() {
        val t = tracker()

        t.onRep(rep(), emptyList(), second)
        val set = t.finishSet()

        assertNotNull(set)
        assertEquals(0, t.currentRepCount)
    }

    @Test
    fun `BOS set yazilmaz`() {
        // Tekrar icermeyen bir "set" veri degil gurultudur.
        val t = tracker()
        assertNull(t.finishSet())
        assertTrue(t.sets.isEmpty())
    }

    // ---------- kayit ----------

    @Test
    fun `oturum kaydi setleri toplar`() {
        val t = tracker(rest = 20f)

        t.onRep(rep(), emptyList(), second)
        t.onRep(rep(), emptyList(), 2 * second)
        t.tick(25 * second)

        now += 60_000
        t.onRep(rep(), emptyList(), 90 * second)

        val record = t.toRecord("abc")!!

        assertEquals("abc", record.id)
        assertEquals(WorkoutRecord.PUSH_UP, record.exerciseId)
        assertEquals(2, record.totalSets)
        assertEquals(3, record.totalReps)
    }

    @Test
    fun `kayit uretirken ACIK set kapatilir`() {
        // Yarim kalan bir set kaybolmamali.
        val t = tracker()

        t.onRep(rep(), emptyList(), second)
        val record = t.toRecord("abc")!!

        assertEquals(1, record.totalSets)
        assertEquals(1, record.totalReps)
    }

    @Test
    fun `hic tekrar yoksa kayit uretilmez`() {
        assertNull(tracker().toRecord("abc"))
    }

    @Test
    fun `sifirlama her seyi temizler`() {
        val t = tracker()
        t.onRep(rep(), emptyList(), second)
        t.finishSet()

        t.reset()

        assertEquals(0, t.totalReps)
        assertEquals(1, t.currentSetIndex)
        assertTrue(t.sets.isEmpty())
    }

    @Test
    fun `set suresi duvar saatinden olculur`() {
        val t = tracker()
        now = 1_000_000L

        t.onRep(rep(), emptyList(), second)
        now += 45_000
        val set = t.finishSet()!!

        assertEquals(45f, set.durationSeconds, 0.01f)
    }
}
