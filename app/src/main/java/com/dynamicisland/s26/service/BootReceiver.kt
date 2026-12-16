package com.dynamicisland.s26.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.dynamicisland.s26.monitor.TimerManager
import com.dynamicisland.s26.storage.CalibrationStore

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        // Alarmes do AlarmManager são apagados no reinício: reagenda os timers locais salvos.
        TimerManager.init(context)
        val config = CalibrationStore.load(context)
        if (config.autoStartOnBoot && Settings.canDrawOverlays(context)) {
            val serviceIntent = Intent(context, IslandOverlayService::class.java)
            runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
        }
    }
}
