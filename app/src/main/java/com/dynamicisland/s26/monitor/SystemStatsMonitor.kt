package com.dynamicisland.s26.monitor

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.state.IslandStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SystemStatsMonitor(
    private val context: Context,
    private val tempProvider: () -> Float?
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var prevRx = 0L
    private var prevTx = 0L
    private var prevTimeMs = 0L

    fun start() {
        job?.cancel()
        prevRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        prevTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        prevTimeMs = System.currentTimeMillis()

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()

        job = scope.launch {
            while (isActive) {
                delay(2000L)
                val enabled = IslandStateManager.uiState.value.calibration.showSystemStats
                if (!enabled) {
                    IslandStateManager.removeActivity("system_stats")
                    continue
                }
                val now = System.currentTimeMillis()
                val dtSec = ((now - prevTimeMs).coerceAtLeast(500L)) / 1000f
                val rx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
                val tx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
                val downKbps = (((rx - prevRx).coerceAtLeast(0L)) / 1024f / dtSec).toInt()
                val upKbps = (((tx - prevTx).coerceAtLeast(0L)) / 1024f / dtSec).toInt()
                prevRx = rx
                prevTx = tx
                prevTimeMs = now

                am.getMemoryInfo(memInfo)
                val freeMb = (memInfo.availMem / (1024L * 1024L)).toInt()

                IslandStateManager.upsertActivity(
                    IslandActivity.SystemStatsActivity(
                        downKbps = downKbps,
                        upKbps = upKbps,
                        freeRamMb = freeMb,
                        tempC = tempProvider()
                    )
                )
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        IslandStateManager.removeActivity("system_stats")
    }
}
