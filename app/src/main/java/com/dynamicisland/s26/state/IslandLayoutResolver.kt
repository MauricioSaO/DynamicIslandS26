package com.dynamicisland.s26.state

import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode

/**
 * Decide, de forma pura, qual atividade aparece e em qual modo.
 *
 * Regra central: quando o usuário abre um card, aquela atividade fica "fixada" no card aberto até
 * ele recolher ou a atividade sumir. Atualizações, chegadas e remoções de OUTRAS atividades não
 * fecham o card (antes qualquer remoção recolhia a ilha logo depois de abrir). A única exceção é
 * uma chamada nova, que assume o card.
 */
object IslandLayoutResolver {

    data class Layout(
        val mode: IslandMode,
        val primary: IslandActivity?,
        val secondary: IslandActivity?,
        val sorted: List<IslandActivity>,
        /** Atividade fixada no card aberto depois desta resolução (null = nenhum card aberto). */
        val pinnedId: String?
    )

    fun resolve(activities: Collection<IslandActivity>, pinnedId: String?): Layout {
        val sorted = activities.sortedByDescending { it.priority }
        val top = sorted.firstOrNull()
        val pinned = pinnedId?.let { id -> sorted.firstOrNull { it.id == id } }

        val newCall = top as? IslandActivity.CallActivity
        val callTakesOver = newCall != null && pinned != null && pinned.id != newCall.id

        val primary = when {
            callTakesOver -> newCall
            pinned != null -> pinned
            else -> top
        }
        val secondary = sorted.firstOrNull { it.id != primary?.id && canBeSecondary(it) }
        val keepExpanded = pinned != null
        val mode = when {
            primary == null -> IslandMode.IDLE
            keepExpanded -> IslandMode.EXPANDED
            secondary != null -> IslandMode.SPLIT
            else -> IslandMode.COMPACT
        }
        return Layout(
            mode = mode,
            primary = primary,
            secondary = secondary,
            sorted = sorted,
            pinnedId = if (keepExpanded) primary?.id else null
        )
    }

    fun canBeSecondary(activity: IslandActivity): Boolean =
        activity !is IslandActivity.TransientAlert &&
            activity !is IslandActivity.ScreenshotActivity &&
            activity !is IslandActivity.NotificationBanner &&
            activity !is IslandActivity.GlanceActivity &&
            activity !is IslandActivity.SystemStatsActivity

    /** Um toque "fora" que chega logo depois de abrir o card vem do mesmo gesto: é ignorado. */
    fun shouldIgnoreOutsideTouch(nowMs: Long, lastUserExpandMs: Long, graceMs: Long = OUTSIDE_TOUCH_GRACE_MS): Boolean =
        nowMs - lastUserExpandMs in 0 until graceMs

    const val OUTSIDE_TOUCH_GRACE_MS = 700L
}
