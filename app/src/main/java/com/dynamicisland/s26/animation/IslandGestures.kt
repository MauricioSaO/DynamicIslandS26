package com.dynamicisland.s26.animation

import kotlin.math.abs

/** Classifica um arrasto na ilha em deslizar para baixo, para cima ou para o lado. */
object IslandGestures {

    enum class Swipe { NONE, DOWN, UP, SIDEWAYS }

    fun classify(dx: Float, dy: Float, threshold: Float): Swipe {
        val ax = abs(dx)
        val ay = abs(dy)
        if (ax < threshold && ay < threshold) return Swipe.NONE
        // Exige uma direção claramente dominante para não confundir diagonais.
        return when {
            ax > ay * 1.3f -> Swipe.SIDEWAYS
            ay > ax * 1.3f -> if (dy > 0) Swipe.DOWN else Swipe.UP
            else -> Swipe.NONE
        }
    }
}
