package com.dynamicisland.s26.blend

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.model.IslandUiState

/**
 * "Blend com One UI": faz a ilha parecer parte do sistema usando configurações seguras do Android.
 *
 * - Barra de status contínua: enquanto um card está aberto, esconde relógio e ícones pelo
 *   `icon_blacklist` (o mesmo do System UI Tuner). Indicadores de câmera, microfone e
 *   localização do sistema não passam por essa lista e continuam aparecendo.
 * - Substituir pop-ups: desliga `heads_up_notifications_enabled` enquanto a ilha está visível,
 *   para a notificação aparecer uma vez só.
 *
 * Precisa de `WRITE_SECURE_SETTINGS`, concedida uma vez por ADB, nunca pedida pelo app:
 *   adb shell pm grant com.dynamicisland.s26 android.permission.WRITE_SECURE_SETTINGS
 *
 * Todo valor alterado tem backup em SharedPreferences e é restaurado exatamente ao desligar a
 * opção, ao bloquear a tela, quando a ilha para, e no próximo início se o app morreu no meio.
 */
class OneUiBlend(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private var statusBarHidden = false
    private var headsUpSuppressed = false

    fun hasPermission(): Boolean = Companion.hasPermission(context)

    /** Restaura o que ficou alterado se o processo morreu com o Blend ativo. */
    fun recoverIfNeeded() {
        if (prefs.contains(KEY_BACKUP_BLACKLIST)) restoreStatusBar()
        if (prefs.contains(KEY_BACKUP_HEADS_UP)) restoreHeadsUp()
    }

    fun onStateChanged(state: IslandUiState) {
        if (!hasPermission()) return
        val cal = state.calibration
        val expanded = state.mode == IslandMode.EXPANDED && state.primary != null && !state.isFullscreen
        val visible = state.primary != null && !state.isFullscreen

        if (BlendPolicy.shouldHideStatusBar(cal.blendSeamlessStatusBar, expanded, state.isLocked)) {
            hideStatusBar()
        } else {
            restoreStatusBar()
        }

        if (BlendPolicy.shouldSuppressHeadsUp(cal.blendReplacePopups, visible, state.isLocked)) {
            suppressHeadsUp()
        } else {
            restoreHeadsUp()
        }
    }

    fun restoreAll() {
        restoreStatusBar()
        restoreHeadsUp()
    }

    private fun hideStatusBar() {
        if (statusBarHidden) return
        runCatching {
            val resolver = context.contentResolver
            if (!prefs.contains(KEY_BACKUP_BLACKLIST)) {
                val original = Settings.Secure.getString(resolver, ICON_BLACKLIST)
                prefs.edit().putString(KEY_BACKUP_BLACKLIST, original ?: NULL_MARKER).commit()
            }
            val original = prefs.getString(KEY_BACKUP_BLACKLIST, NULL_MARKER).takeUnless { it == NULL_MARKER }
            Settings.Secure.putString(resolver, ICON_BLACKLIST, BlendPolicy.mergeBlacklist(original, BlendPolicy.SEAMLESS_ICONS))
            statusBarHidden = true
        }
    }

    private fun restoreStatusBar() {
        if (!statusBarHidden && !prefs.contains(KEY_BACKUP_BLACKLIST)) return
        runCatching {
            val original = prefs.getString(KEY_BACKUP_BLACKLIST, NULL_MARKER)
            val resolver = context.contentResolver
            if (original == null || original == NULL_MARKER) {
                Settings.Secure.putString(resolver, ICON_BLACKLIST, null)
            } else {
                Settings.Secure.putString(resolver, ICON_BLACKLIST, original)
            }
            prefs.edit().remove(KEY_BACKUP_BLACKLIST).commit()
        }
        statusBarHidden = false
    }

    private fun suppressHeadsUp() {
        if (headsUpSuppressed) return
        runCatching {
            val resolver = context.contentResolver
            if (!prefs.contains(KEY_BACKUP_HEADS_UP)) {
                prefs.edit().putInt(KEY_BACKUP_HEADS_UP, Settings.Global.getInt(resolver, HEADS_UP, 1)).commit()
            }
            Settings.Global.putInt(resolver, HEADS_UP, 0)
            headsUpSuppressed = true
        }
    }

    private fun restoreHeadsUp() {
        if (!headsUpSuppressed && !prefs.contains(KEY_BACKUP_HEADS_UP)) return
        runCatching {
            Settings.Global.putInt(context.contentResolver, HEADS_UP, prefs.getInt(KEY_BACKUP_HEADS_UP, 1))
            prefs.edit().remove(KEY_BACKUP_HEADS_UP).commit()
        }
        headsUpSuppressed = false
    }

    companion object {
        private const val PREFS = "one_ui_blend_backup"
        private const val KEY_BACKUP_BLACKLIST = "icon_blacklist"
        private const val KEY_BACKUP_HEADS_UP = "heads_up"
        private const val NULL_MARKER = "\u0000null"
        private const val ICON_BLACKLIST = "icon_blacklist"
        private const val HEADS_UP = "heads_up_notifications_enabled"

        const val ADB_GRANT_COMMAND =
            "adb shell pm grant com.dynamicisland.s26 android.permission.WRITE_SECURE_SETTINGS"

        fun hasPermission(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }
}
