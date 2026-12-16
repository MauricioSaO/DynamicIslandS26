package com.dynamicisland.s26.api

/**
 * Conteúdo de uma atividade enviada por outro app pela API local, já validado.
 * Mantido sem dependências do Android para poder ser testado em JVM pura.
 */
data class IslandApiPayload(
    val id: String,
    val title: String,
    val subtitle: String,
    val appLabel: String,
    /** 0..1, ou null quando não há barra de progresso. */
    val progress: Float?,
    /** 0 = persistente até o app remover. */
    val durationMs: Long
) {
    companion object {
        const val MAX_DURATION_MS = 60_000L
        private const val MAX_ID = 64
        private const val MAX_TITLE = 60
        private const val MAX_SUBTITLE = 90
        private const val MAX_LABEL = 30

        /** O id final é prefixado pelo remetente, para que um app não substitua a atividade de outro. */
        fun namespacedId(sender: String?, rawId: String): String =
            "api_${sender ?: "unknown"}_${rawId.take(MAX_ID)}"

        fun from(
            sender: String?,
            rawId: String?,
            title: String?,
            subtitle: String?,
            appLabel: String?,
            progress: Float?,
            durationMs: Long?
        ): IslandApiPayload? {
            val id = rawId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return IslandApiPayload(
                id = namespacedId(sender, id),
                title = cleanTitle.take(MAX_TITLE),
                subtitle = subtitle?.trim().orEmpty().take(MAX_SUBTITLE),
                appLabel = appLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_LABEL) ?: "App",
                progress = progress?.takeIf { !it.isNaN() }?.coerceIn(0f, 1f),
                durationMs = (durationMs ?: 0L).coerceIn(0L, MAX_DURATION_MS)
            )
        }
    }
}
