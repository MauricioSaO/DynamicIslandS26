package com.dynamicisland.s26.monitor

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.service.TimerAlarmReceiver
import com.dynamicisland.s26.state.IslandStateManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Timers e cronômetro locais.
 *
 * O estado é salvo em SharedPreferences a cada mudança, então os timers sobrevivem à morte do
 * processo e a reinícios do aparelho. A conclusão de cada contagem regressiva é agendada no
 * AlarmManager, que dispara [TimerAlarmReceiver] mesmo com o app fechado ou em sono profundo.
 */
object TimerManager {

    private const val PREFS = "dynamic_island_timers"
    private const val KEY_TIMERS = "timers"
    private const val CHANNEL_ID = "timer_finished"
    private const val MAX_LAPS = 4
    private const val ONE_MINUTE = 60_000L
    /** Timers que terminaram enquanto o aparelho estava desligado ainda avisam se for recente. */
    private const val LATE_FINISH_GRACE_MS = 10 * 60_000L

    private val localTimers = ConcurrentHashMap<String, IslandActivity.TimerActivity>()
    @Volatile private var appContext: Context? = null
    @Volatile private var restored = false

    /** Carrega os timers salvos e reagenda os alarmes. Pode ser chamado várias vezes. */
    @Synchronized
    fun init(context: Context) {
        appContext = context.applicationContext
        if (restored) return
        restored = true
        val now = System.currentTimeMillis()
        load(context).forEach { timer ->
            if (timer.isCountDown && !timer.isPaused && timer.baseTimeMs <= now) {
                if (now - timer.baseTimeMs <= LATE_FINISH_GRACE_MS) announceFinished(context, timer)
                return@forEach
            }
            localTimers[timer.id] = timer
            IslandStateManager.upsertActivity(timer)
            scheduleAlarm(timer)
        }
        persist()
    }

    fun activeTimers(): List<IslandActivity.TimerActivity> = localTimers.values.toList()

    fun startTimer(label: String, durationMs: Long): String {
        val id = "local_timer_${System.currentTimeMillis()}"
        val act = IslandActivity.TimerActivity(
            id = id,
            label = label,
            baseTimeMs = System.currentTimeMillis() + durationMs,
            isCountDown = true,
            isPaused = false,
            isLocal = true,
            isStopwatch = false
        )
        put(act)
        return id
    }

    fun startStopwatch(): String {
        val id = "local_stopwatch"
        val act = IslandActivity.TimerActivity(
            id = id,
            label = "Cronômetro",
            baseTimeMs = System.currentTimeMillis(),
            isCountDown = false,
            isPaused = false,
            isLocal = true,
            isStopwatch = true,
            laps = emptyList()
        )
        put(act)
        return id
    }

    fun togglePause(id: String) {
        val current = localTimers[id] ?: return
        val now = System.currentTimeMillis()
        val updated = if (!current.isPaused) {
            val remainingOrElapsed = if (current.isCountDown) {
                (current.baseTimeMs - now).coerceAtLeast(0L)
            } else {
                (now - current.baseTimeMs).coerceAtLeast(0L)
            }
            current.copy(isPaused = true, pausedElapsedMs = remainingOrElapsed)
        } else {
            val newBase = if (current.isCountDown) {
                now + current.pausedElapsedMs
            } else {
                now - current.pausedElapsedMs
            }
            current.copy(isPaused = false, baseTimeMs = newBase)
        }
        put(updated)
    }

    /** Soma um minuto a uma contagem regressiva (rodando ou pausada). */
    fun addMinute(id: String) {
        val current = localTimers[id] ?: return
        if (!current.isCountDown) return
        val updated = if (current.isPaused) {
            current.copy(pausedElapsedMs = current.pausedElapsedMs + ONE_MINUTE)
        } else {
            current.copy(baseTimeMs = current.baseTimeMs.coerceAtLeast(System.currentTimeMillis()) + ONE_MINUTE)
        }
        put(updated)
    }

    fun addLap(id: String) {
        val current = localTimers[id] ?: return
        if (!current.isStopwatch) return
        val elapsed = if (current.isPaused) {
            current.pausedElapsedMs
        } else {
            (System.currentTimeMillis() - current.baseTimeMs).coerceAtLeast(0L)
        }
        put(current.copy(laps = (listOf(elapsed) + current.laps).take(MAX_LAPS)))
    }

    fun cancel(id: String) {
        val removed = localTimers.remove(id) ?: return
        cancelAlarm(removed.id)
        IslandStateManager.removeActivity(id)
        persist()
    }

    /** Chamado pelo [TimerAlarmReceiver] quando uma contagem regressiva chega a zero. */
    fun onAlarm(context: Context, id: String) {
        init(context)
        val timer = localTimers[id] ?: return
        if (timer.isPaused || !timer.isCountDown) return
        // Um "+1 min" pode ter adiado o fim depois que o alarme antigo foi agendado.
        if (timer.baseTimeMs - System.currentTimeMillis() > 1_500L) {
            scheduleAlarm(timer)
            return
        }
        localTimers.remove(id)
        IslandStateManager.removeActivity(id)
        persist()
        announceFinished(context, timer)
    }

    private fun put(timer: IslandActivity.TimerActivity) {
        localTimers[timer.id] = timer
        IslandStateManager.upsertActivity(timer)
        if (timer.isCountDown && !timer.isPaused) scheduleAlarm(timer) else cancelAlarm(timer.id)
        persist()
    }

    private fun announceFinished(context: Context, timer: IslandActivity.TimerActivity) {
        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "timer_done_${timer.id}",
                type = IslandActivity.TransientAlert.AlertType.TIMER_DONE,
                title = "Timer concluído",
                subtitle = timer.label,
                expiresAtMs = System.currentTimeMillis() + 6_000L
            )
        )
        postFinishedNotification(context, timer)
    }

    @SuppressLint("MissingPermission")
    private fun postFinishedNotification(context: Context, timer: IslandActivity.TimerActivity) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(CHANNEL_ID, "Timer concluído", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Timer concluído")
            .setContentText(timer.label)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            runCatching { nm.notify(timer.id.hashCode(), notification) }
        }
    }

    private fun alarmIntent(context: Context, id: String, create: Boolean): PendingIntent? {
        val intent = Intent(context, TimerAlarmReceiver::class.java)
            .setAction(TimerAlarmReceiver.ACTION_TIMER_FINISHED)
            .putExtra(TimerAlarmReceiver.EXTRA_TIMER_ID, id)
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, id.hashCode(), intent, flags)
    }

    private fun scheduleAlarm(timer: IslandActivity.TimerActivity) {
        if (!timer.isCountDown || timer.isPaused) return
        val context = appContext ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmIntent(context, timer.id, create = true) ?: return
        runCatching {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timer.baseTimeMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timer.baseTimeMs, pi)
            }
        }
    }

    private fun cancelAlarm(id: String) {
        val context = appContext ?: return
        val pi = alarmIntent(context, id, create = false) ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pi)
        pi.cancel()
    }

    private fun persist() {
        val context = appContext ?: return
        val array = JSONArray()
        localTimers.values.forEach { array.put(toJson(it)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TIMERS, array.toString())
            .apply()
    }

    private fun load(context: Context): List<IslandActivity.TimerActivity> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TIMERS, null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i -> runCatching { fromJson(array.getJSONObject(i)) }.getOrNull() }
        }.getOrDefault(emptyList())
    }

    private fun toJson(t: IslandActivity.TimerActivity) = JSONObject().apply {
        put("id", t.id)
        put("label", t.label)
        put("base", t.baseTimeMs)
        put("countDown", t.isCountDown)
        put("paused", t.isPaused)
        put("stopwatch", t.isStopwatch)
        put("pausedMs", t.pausedElapsedMs)
        put("laps", JSONArray(t.laps))
    }

    private fun fromJson(o: JSONObject): IslandActivity.TimerActivity {
        val laps = o.optJSONArray("laps")
        return IslandActivity.TimerActivity(
            id = o.getString("id"),
            label = o.optString("label", "Timer"),
            baseTimeMs = o.getLong("base"),
            isCountDown = o.getBoolean("countDown"),
            isPaused = o.optBoolean("paused"),
            isLocal = true,
            isStopwatch = o.optBoolean("stopwatch"),
            pausedElapsedMs = o.optLong("pausedMs"),
            laps = if (laps == null) emptyList() else (0 until laps.length()).map { laps.getLong(it) }
        )
    }
}
