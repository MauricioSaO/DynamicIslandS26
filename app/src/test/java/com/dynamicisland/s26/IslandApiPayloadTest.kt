package com.dynamicisland.s26

import com.dynamicisland.s26.api.IslandApiPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IslandApiPayloadTest {

    @Test
    fun rejectsMissingIdOrTitle() {
        assertNull(IslandApiPayload.from("a.b", null, "Título", null, null, null, null))
        assertNull(IslandApiPayload.from("a.b", "build", "  ", null, null, null, null))
    }

    @Test
    fun clampsProgressAndDuration() {
        val p = IslandApiPayload.from("a.b", "build", "Compilando", null, null, 1.7f, 600_000L)!!
        assertEquals(1f, p.progress)
        assertEquals(IslandApiPayload.MAX_DURATION_MS, p.durationMs)

        val q = IslandApiPayload.from("a.b", "build", "Compilando", null, null, -2f, -5L)!!
        assertEquals(0f, q.progress)
        assertEquals(0L, q.durationMs)

        assertNull(IslandApiPayload.from("a.b", "x", "t", null, null, Float.NaN, null)!!.progress)
    }

    @Test
    fun idsAreNamespacedPerSender() {
        val fromA = IslandApiPayload.from("app.a", "build", "t", null, null, null, null)!!
        val fromB = IslandApiPayload.from("app.b", "build", "t", null, null, null, null)!!
        assertNotEquals(fromA.id, fromB.id)
        assertEquals(IslandApiPayload.namespacedId("app.a", "build"), fromA.id)
    }

    @Test
    fun trimsLongText() {
        val p = IslandApiPayload.from("a", "id", "x".repeat(200), "y".repeat(200), "z".repeat(100), null, null)!!
        assertEquals(60, p.title.length)
        assertEquals(90, p.subtitle.length)
        assertEquals(30, p.appLabel.length)
    }
}
