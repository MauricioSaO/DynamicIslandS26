package com.dynamicisland.s26

import com.dynamicisland.s26.blend.BlendPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlendPolicyTest {

    @Test
    fun mergeKeepsUserItemsFirstWithoutDuplicates() {
        assertEquals("rotate,clock,battery", BlendPolicy.mergeBlacklist("rotate, clock", listOf("clock", "battery")))
        assertEquals("clock", BlendPolicy.mergeBlacklist(null, listOf("clock")))
        assertEquals("clock", BlendPolicy.mergeBlacklist("", listOf("clock")))
    }

    @Test
    fun statusBarOnlyHiddenWhileExpandedAndUnlocked() {
        assertTrue(BlendPolicy.shouldHideStatusBar(enabled = true, expanded = true, locked = false))
        assertFalse(BlendPolicy.shouldHideStatusBar(enabled = true, expanded = false, locked = false))
        assertFalse(BlendPolicy.shouldHideStatusBar(enabled = true, expanded = true, locked = true))
        assertFalse(BlendPolicy.shouldHideStatusBar(enabled = false, expanded = true, locked = false))
    }

    @Test
    fun headsUpRestoredWhenLockedOrHidden() {
        assertTrue(BlendPolicy.shouldSuppressHeadsUp(enabled = true, islandVisible = true, locked = false))
        assertFalse(BlendPolicy.shouldSuppressHeadsUp(enabled = true, islandVisible = false, locked = false))
        assertFalse(BlendPolicy.shouldSuppressHeadsUp(enabled = true, islandVisible = true, locked = true))
    }
}
