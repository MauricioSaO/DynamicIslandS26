package com.dynamicisland.s26.api

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.state.IslandStateManager
import com.dynamicisland.s26.storage.CalibrationStore

/**
 * API local: outros apps do usuário podem mostrar atividades na ilha.
 *
 * Proteções: o receiver exige a permissão [PERMISSION] (nível "dangerous", então o usuário precisa
 * aprovar cada app), a API vem desligada por padrão e os ids são separados por remetente.
 * Veja client/IslandClient.kt para o lado do app que envia.
 */
class IslandApiReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        intent ?: return
        if (!CalibrationStore.load(context).localApiEnabled) return
        val sender = if (Build.VERSION.SDK_INT >= 34) sentFromPackage else null

        when (intent.action) {
            ACTION_SHOW -> show(intent, sender)
            ACTION_DISMISS -> {
                val rawId = intent.getStringExtra(EXTRA_ID) ?: return
                IslandStateManager.removeActivity(IslandApiPayload.namespacedId(sender, rawId))
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun show(intent: Intent, sender: String?) {
        val payload = IslandApiPayload.from(
            sender = sender,
            rawId = intent.getStringExtra(EXTRA_ID),
            title = intent.getStringExtra(EXTRA_TITLE),
            subtitle = intent.getStringExtra(EXTRA_SUBTITLE),
            appLabel = intent.getStringExtra(EXTRA_APP_LABEL),
            progress = if (intent.hasExtra(EXTRA_PROGRESS)) intent.getFloatExtra(EXTRA_PROGRESS, 0f) else null,
            durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
        ) ?: return

        val icon = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_ICON_BITMAP, Bitmap::class.java)
            } else {
                intent.getParcelableExtra(EXTRA_ICON_BITMAP)
            }
        }.getOrNull()?.let { scaleDown(it) }

        val progressPercent = payload.progress?.let { (it * 100).toInt() }
        IslandStateManager.upsertActivity(
            IslandActivity.LiveUpdateActivity(
                id = payload.id,
                appName = payload.appLabel,
                title = payload.title,
                subtitle = payload.subtitle,
                progress = progressPercent ?: 0,
                maxProgress = if (progressPercent != null) 100 else 0,
                isIndeterminate = false,
                icon = icon
            )
        )
        if (payload.durationMs > 0) {
            val id = payload.id
            mainHandler.removeCallbacksAndMessages(id)
            mainHandler.postAtTime({ IslandStateManager.removeActivity(id) }, id,
                android.os.SystemClock.uptimeMillis() + payload.durationMs)
        }
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val max = 128
        if (bitmap.width <= max && bitmap.height <= max) return bitmap
        val scale = max.toFloat() / maxOf(bitmap.width, bitmap.height)
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1), true)
    }

    companion object {
        const val PERMISSION = "com.dynamicisland.s26.permission.POST_ISLAND_ACTIVITY"
        const val ACTION_SHOW = "com.dynamicisland.s26.api.SHOW"
        const val ACTION_DISMISS = "com.dynamicisland.s26.api.DISMISS"
        const val EXTRA_ID = "id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_SUBTITLE = "subtitle"
        const val EXTRA_APP_LABEL = "app_label"
        const val EXTRA_PROGRESS = "progress"
        const val EXTRA_DURATION_MS = "duration_ms"
        const val EXTRA_ICON_BITMAP = "icon_bitmap"

        private val mainHandler = Handler(Looper.getMainLooper())
    }
}
