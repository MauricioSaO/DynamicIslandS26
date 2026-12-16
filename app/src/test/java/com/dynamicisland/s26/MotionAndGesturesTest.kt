package com.dynamicisland.s26

import com.dynamicisland.s26.animation.IslandGestures
import com.dynamicisland.s26.animation.IslandGestures.Swipe
import com.dynamicisland.s26.animation.MotionMath
import com.dynamicisland.s26.animation.MotionPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionAndGesturesTest {

    @Test
    fun normalScaleKeepsStiffness() {
        assertEquals(380f, MotionPreset.NATURAL.stiffnessFor(1f), 0.001f)
    }

    @Test
    fun slowerSystemScaleLowersStiffness() {
        // Escala 2x = animação duas vezes mais longa = rigidez / 4.
        assertEquals(95f, MotionPreset.NATURAL.stiffnessFor(2f), 0.001f)
        assertTrue(MotionPreset.SNAPPY.stiffnessFor(0.5f) > MotionPreset.SNAPPY.stiffness)
    }

    @Test
    fun animationsOffIsInstant() {
        assertEquals(MotionMath.INSTANT_STIFFNESS, MotionMath.scaledStiffness(380f, 0f))
        assertEquals(MotionMath.INSTANT_STIFFNESS, MotionMath.scaledStiffness(380f, Float.NaN))
    }

    @Test
    fun elasticBouncesMoreThanSnappy() {
        assertTrue(MotionPreset.ELASTIC.dampingRatio < MotionPreset.SNAPPY.dampingRatio)
    }

    @Test
    fun classifiesSwipes() {
        assertEquals(Swipe.NONE, IslandGestures.classify(10f, 12f, 48f))
        assertEquals(Swipe.DOWN, IslandGestures.classify(5f, 120f, 48f))
        assertEquals(Swipe.UP, IslandGestures.classify(-8f, -90f, 48f))
        assertEquals(Swipe.SIDEWAYS, IslandGestures.classify(-150f, 20f, 48f))
        // Diagonal sem direção dominante não dispara nada.
        assertEquals(Swipe.NONE, IslandGestures.classify(80f, 75f, 48f))
    }
}
