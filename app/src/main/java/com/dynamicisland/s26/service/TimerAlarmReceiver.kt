package com.dynamicisland.s26.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dynamicisland.s26.monitor.TimerManager

/** Recebe o alarme do AlarmManager quando um timer local termina. */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_TIMER_FINISHED) return
        val id = intent.getStringExtra(EXTRA_TIMER_ID) ?: return
        TimerManager.onAlarm(context, id)
    }

    companion object {
        const val ACTION_TIMER_FINISHED = "com.dynamicisland.s26.action.TIMER_FINISHED"
        const val EXTRA_TIMER_ID = "timer_id"
    }
}
