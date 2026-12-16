package com.dynamicisland.s26.monitor

import android.Manifest
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.state.IslandStateManager
import com.dynamicisland.s26.util.MeetingLinks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CalendarMonitor(private val context: Context) {

    data class EventSummary(
        val id: Long,
        val title: String,
        val location: String,
        val beginMs: Long,
        val endMs: Long,
        val description: String = ""
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var pollJob: Job? = null
    private var observing = false

    @Volatile
    var latestNextEvent: EventSummary? = null
        private set

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            refreshNow()
        }
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun start() {
        if (!hasPermission()) return
        if (!observing) {
            runCatching {
                context.contentResolver.registerContentObserver(
                    CalendarContract.Events.CONTENT_URI,
                    true,
                    observer
                )
                observing = true
            }
        }
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                refreshNow()
                delay(60_000L)
            }
        }
    }

    fun stop() {
        pollJob?.cancel()
        pollJob = null
        if (observing) {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
            observing = false
        }
        IslandStateManager.removeActivity("calendar_next")
    }

    fun refreshNow() {
        if (!hasPermission()) return
        scope.launch {
            val event = withContext(Dispatchers.IO) { queryNextEvent() }
            latestNextEvent = event
            val now = System.currentTimeMillis()
            if (event != null && event.beginMs - now <= 15 * 60_000L && now - event.beginMs <= 5 * 60_000L) {
                val calUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)
                val openIntent = PendingIntent.getActivity(
                    context,
                    event.id.toInt(),
                    Intent(Intent.ACTION_VIEW, calUri),
                    PendingIntent.FLAG_IMMUTABLE
                )
                val link = MeetingLinks.find(event.location, event.description)
                IslandStateManager.upsertActivity(
                    IslandActivity.CalendarActivity(
                        id = "calendar_next",
                        title = event.title,
                        location = event.location,
                        beginMs = event.beginMs,
                        endMs = event.endMs,
                        joinUrl = link?.url,
                        joinLabel = link?.provider,
                        contentIntent = openIntent
                    )
                )
            } else {
                IslandStateManager.removeActivity("calendar_next")
            }
        }
    }

    private fun queryNextEvent(): EventSummary? {
        val now = System.currentTimeMillis()
        val windowStart = now - 5 * 60_000L
        val windowEnd = now + 12 * 60 * 60_000L
        val uriBuilder: Uri.Builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, windowStart)
        ContentUris.appendId(uriBuilder, windowEnd)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DESCRIPTION
        )

        return runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                "${CalendarContract.Instances.ALL_DAY} = 0",
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    EventSummary(
                        id = cursor.getLong(0),
                        title = cursor.getString(1).orEmpty().ifBlank { "Evento" },
                        location = cursor.getString(2).orEmpty(),
                        beginMs = cursor.getLong(3),
                        endMs = cursor.getLong(4),
                        description = cursor.getString(6).orEmpty()
                    )
                } else null
            }
        }.getOrNull()
    }
}
