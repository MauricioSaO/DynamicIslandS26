package com.dynamicisland.s26.monitor

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.dynamicisland.s26.state.IslandStateManager

/**
 * Acompanha tela ligada/desligada e bloqueio. Overlays não podem desenhar sobre a tela de
 * bloqueio nem o AOD, então a ilha some enquanto o aparelho está bloqueado e volta ao
 * desbloquear (USER_PRESENT).
 */
class ScreenStateMonitor(private val context: Context) {

    private val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    private val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> IslandStateManager.setLocked(true)
                Intent.ACTION_USER_PRESENT -> IslandStateManager.setLocked(false)
                Intent.ACTION_SCREEN_ON -> IslandStateManager.setLocked(keyguard.isKeyguardLocked)
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true
        IslandStateManager.setLocked(!power.isInteractive || keyguard.isKeyguardLocked)
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
        IslandStateManager.setLocked(false)
    }
}
