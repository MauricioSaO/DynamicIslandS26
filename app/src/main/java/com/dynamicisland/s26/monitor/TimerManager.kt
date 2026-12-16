package com.dynamicisland.s26.monitor

import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.state.IslandStateManager
import java.util.concurrent.ConcurrentHashMap

object TimerManager {

    private val localTimers = ConcurrentHashMap<String, IslandActivity.TimerActivity>()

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
        localTimers[id] = act
        IslandStateManager.upsertActivity(act)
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
        localTimers[id] = act
        IslandStateManager.upsertActivity(act)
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
        localTimers[id] = updated
        IslandStateManager.upsertActivity(updated)
    }

    fun addLap(id: String) {
        val current = localTimers[id] ?: return
        if (!current.isStopwatch) return
        val elapsed = if (current.isPaused) {
            current.pausedElapsedMs
        } else {
            (System.currentTimeMillis() - current.baseTimeMs).coerceAtLeast(0L)
        }
        val updated = current.copy(laps = (listOf(elapsed) + current.laps).take(4))
        localTimers[id] = updated
        IslandStateManager.upsertActivity(updated)
    }

    fun cancel(id: String) {
        localTimers.remove(id)
        IslandStateManager.removeActivity(id)
    }
}
