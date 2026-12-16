package com.dynamicisland.s26.animation

/**
 * Presets de mola para a ilha. Cada um é um par (amortecimento, rigidez) usado pelas animações
 * de tamanho, cantos e entrada/saída. Rigidez maior = mais rápido; amortecimento menor = mais
 * "quique" (overshoot).
 */
enum class MotionPreset(val label: String, val dampingRatio: Float, val stiffness: Float) {
    NATURAL("Natural", dampingRatio = 0.72f, stiffness = 380f),
    SNAPPY("Snappy", dampingRatio = 0.86f, stiffness = 750f),
    SOFT("Suave", dampingRatio = 0.92f, stiffness = 190f),
    ELASTIC("Elástico", dampingRatio = 0.5f, stiffness = 320f);

    /** Rigidez ajustada pela escala de animação do sistema (Opções do desenvolvedor). */
    fun stiffnessFor(animatorScale: Float): Float = MotionMath.scaledStiffness(stiffness, animatorScale)
}

object MotionMath {
    /** Rigidez usada quando o sistema desligou animações (escala 0): praticamente instantâneo. */
    const val INSTANT_STIFFNESS = 10_000f

    /**
     * O tempo de uma mola é proporcional a 1/sqrt(rigidez). Para a animação durar `scale` vezes
     * mais, a rigidez é dividida por scale².
     */
    fun scaledStiffness(stiffness: Float, animatorScale: Float): Float {
        if (animatorScale.isNaN() || animatorScale <= 0f) return INSTANT_STIFFNESS
        val scale = animatorScale.coerceIn(0.1f, 10f)
        return (stiffness / (scale * scale)).coerceIn(5f, INSTANT_STIFFNESS)
    }
}
