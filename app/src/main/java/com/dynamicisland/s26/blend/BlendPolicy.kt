package com.dynamicisland.s26.blend

/**
 * Regras puras (sem Android) do "Blend com One UI": decide o que esconder a cada estado da ilha.
 */
object BlendPolicy {

    /** Ícones da barra de status escondidos enquanto um card cobre a área ao redor da câmera. */
    val SEAMLESS_ICONS = listOf(
        "clock", "battery", "wifi", "mobile", "airplane", "bluetooth", "volume", "zen",
        "alarm_clock", "rotate", "location", "hotspot", "cast", "nfc", "data_saver"
    )

    /** Junta a lista salva pelo usuário com a nossa, sem duplicar e mantendo a ordem. */
    fun mergeBlacklist(original: String?, extra: List<String>): String {
        val items = LinkedHashSet<String>()
        original?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.forEach { items.add(it) }
        extra.forEach { items.add(it) }
        return items.joinToString(",")
    }

    fun shouldHideStatusBar(enabled: Boolean, expanded: Boolean, locked: Boolean): Boolean =
        enabled && expanded && !locked

    fun shouldSuppressHeadsUp(enabled: Boolean, islandVisible: Boolean, locked: Boolean): Boolean =
        enabled && islandVisible && !locked
}
