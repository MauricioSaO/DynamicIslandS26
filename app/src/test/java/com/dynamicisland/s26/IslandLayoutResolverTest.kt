package com.dynamicisland.s26

import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.state.IslandLayoutResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandLayoutResolverTest {

    private val media = IslandActivity.MediaActivity(packageName = "app.music", title = "Música", artist = "Artista", isPlaying = true)
    private val timer = IslandActivity.TimerActivity(id = "t1", label = "Timer", baseTimeMs = 0L, isCountDown = true)
    private val alert = IslandActivity.TransientAlert(id = "a1", type = IslandActivity.TransientAlert.AlertType.TASK_DONE, title = "Concluído")
    private val call = IslandActivity.CallActivity(id = "c1", callerName = "Ana", statusText = "Chamando", isOngoing = false, startTimeMs = 0L)

    @Test
    fun noActivitiesIsIdle() {
        val layout = IslandLayoutResolver.resolve(emptyList(), pinnedId = null)
        assertEquals(IslandMode.IDLE, layout.mode)
        assertNull(layout.primary)
        assertNull(layout.pinnedId)
    }

    @Test
    fun twoLiveActivitiesSplit() {
        val layout = IslandLayoutResolver.resolve(listOf(media, timer), pinnedId = null)
        assertEquals(IslandMode.SPLIT, layout.mode)
        assertEquals(timer.id, layout.primary?.id)
        assertEquals(media.id, layout.secondary?.id)
    }

    @Test
    fun pinnedCardStaysOpenWhenOtherActivitiesChange() {
        // O usuário abriu a mídia; chega um alerta de prioridade maior e o timer some.
        val opened = IslandLayoutResolver.resolve(listOf(media, timer), pinnedId = media.id)
        assertEquals(IslandMode.EXPANDED, opened.mode)
        assertEquals(media.id, opened.primary?.id)

        val afterAlert = IslandLayoutResolver.resolve(listOf(media, timer, alert), pinnedId = opened.pinnedId)
        assertEquals(IslandMode.EXPANDED, afterAlert.mode)
        assertEquals(media.id, afterAlert.primary?.id)

        val afterRemoval = IslandLayoutResolver.resolve(listOf(media, alert), pinnedId = afterAlert.pinnedId)
        assertEquals(IslandMode.EXPANDED, afterRemoval.mode)
        assertEquals(media.id, afterRemoval.primary?.id)
    }

    @Test
    fun pinnedActivityGoneCollapses() {
        val layout = IslandLayoutResolver.resolve(listOf(timer), pinnedId = media.id)
        assertEquals(IslandMode.COMPACT, layout.mode)
        assertEquals(timer.id, layout.primary?.id)
        assertNull(layout.pinnedId)
    }

    @Test
    fun incomingCallTakesOverOpenCard() {
        val layout = IslandLayoutResolver.resolve(listOf(media, call), pinnedId = media.id)
        assertEquals(IslandMode.EXPANDED, layout.mode)
        assertEquals(call.id, layout.primary?.id)
        assertEquals(call.id, layout.pinnedId)
    }

    @Test
    fun alertsNeverBecomeTheSideBubble() {
        val layout = IslandLayoutResolver.resolve(listOf(alert, media), pinnedId = null)
        assertEquals(alert.id, layout.primary?.id)
        assertEquals(media.id, layout.secondary?.id)
        val onlyAlerts = IslandLayoutResolver.resolve(listOf(alert, media.copy(id = "m2")).filterIsInstance<IslandActivity.TransientAlert>(), null)
        assertNull(onlyAlerts.secondary)
    }

    @Test
    fun outsideTouchRightAfterOpeningIsIgnored() {
        assertTrue(IslandLayoutResolver.shouldIgnoreOutsideTouch(nowMs = 1_200, lastUserExpandMs = 1_000))
        assertFalse(IslandLayoutResolver.shouldIgnoreOutsideTouch(nowMs = 2_000, lastUserExpandMs = 1_000))
    }
}
