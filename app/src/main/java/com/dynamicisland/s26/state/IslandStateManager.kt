package com.dynamicisland.s26.state

import com.dynamicisland.s26.model.CalibrationConfig
import com.dynamicisland.s26.model.CutoutGeometry
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.model.IslandUiState
import com.dynamicisland.s26.model.PrivacyIndicators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object IslandStateManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val activities = ConcurrentHashMap<String, IslandActivity>()
    private var transientCleanupJob: Job? = null

    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    var mediaActionHandler: MediaActionHandler? = null
    var torchOffHandler: ((String) -> Unit)? = null
    var torchStrengthHandler: ((String, Int) -> Unit)? = null
    var glanceProvider: (() -> IslandActivity.GlanceActivity)? = null

    interface MediaActionHandler {
        fun playPause()
        fun next()
        fun previous()
        fun seekTo(positionMs: Long)
        fun setVolume(percent: Int)
    }

    fun setServiceRunning(running: Boolean) {
        _uiState.update { it.copy(isServiceRunning = running) }
    }

    fun updateCutout(geometry: CutoutGeometry) {
        _uiState.update { it.copy(cutout = geometry) }
    }

    fun updateCalibration(config: CalibrationConfig) {
        _uiState.update { it.copy(calibration = config) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    /** Ao bloquear, um card aberto volta ao estado compacto para não reaparecer expandido. */
    fun setLocked(locked: Boolean) {
        _uiState.update { state ->
            if (!locked) return@update state.copy(isLocked = false)
            val mode = when {
                state.mode != IslandMode.EXPANDED -> state.mode
                state.secondary != null -> IslandMode.SPLIT
                state.primary != null -> IslandMode.COMPACT
                else -> IslandMode.IDLE
            }
            state.copy(isLocked = true, mode = mode, showStackPeek = false)
        }
    }

    fun updatePrivacy(cameraActive: Boolean? = null, micActive: Boolean? = null) {
        _uiState.update { state ->
            val updated = PrivacyIndicators(
                cameraActive = cameraActive ?: state.privacy.cameraActive,
                micActive = micActive ?: state.privacy.micActive
            )
            state.copy(privacy = updated)
        }
    }

    fun upsertActivity(activity: IslandActivity) {
        activities[activity.id] = activity
        recomputeState(keepExpandedIfSame = true)
        scheduleTransientCleanupIfNeeded()
    }

    fun removeActivity(id: String) {
        if (activities.remove(id) != null) {
            recomputeState(keepExpandedIfSame = false)
        }
    }

    fun triggerGlance() {
        val glance = glanceProvider?.invoke() ?: return
        upsertActivity(glance)
        _uiState.update { it.copy(mode = IslandMode.EXPANDED, showStackPeek = false) }
    }

    fun toggleStackPeek() {
        _uiState.update { it.copy(showStackPeek = !it.showStackPeek) }
    }

    fun focusActivity(id: String) {
        val target = activities[id] ?: return
        val rest = activities.values.filter { it.id != id }.sortedByDescending { it.priority }
        _uiState.update {
            it.copy(
                primary = target,
                secondary = rest.firstOrNull()?.takeIf { act ->
                    act !is IslandActivity.TransientAlert &&
                        act !is IslandActivity.NotificationBanner &&
                        act !is IslandActivity.GlanceActivity
                },
                showStackPeek = false,
                mode = IslandMode.EXPANDED
            )
        }
    }

    fun expand() {
        _uiState.update { current ->
            if (current.primary == null || current.mode == IslandMode.EXPANDED) current
            else current.copy(mode = IslandMode.EXPANDED, showStackPeek = false)
        }
    }

    /** Puxar para baixo um card já aberto mostra todas as atividades em andamento. */
    fun showStackPeek() {
        _uiState.update { current ->
            if (current.allActivities.size < 2) current
            else current.copy(mode = IslandMode.EXPANDED, showStackPeek = true)
        }
    }

    fun toggleExpanded() {
        _uiState.update { current ->
            if (current.primary == null) return@update current
            val nextMode = if (current.mode == IslandMode.EXPANDED) {
                if (current.secondary != null) IslandMode.SPLIT else IslandMode.COMPACT
            } else {
                IslandMode.EXPANDED
            }
            current.copy(mode = nextMode, showStackPeek = false)
        }
    }

    fun collapse() {
        val current = _uiState.value
        if (current.primary == null) {
            _uiState.update { it.copy(mode = IslandMode.IDLE, showStackPeek = false) }
            return
        }
        val nextMode = if (current.secondary != null) IslandMode.SPLIT else IslandMode.COMPACT
        _uiState.update { it.copy(mode = nextMode, showStackPeek = false) }
        recomputeState(keepExpandedIfSame = false)
        scheduleTransientCleanupIfNeeded()
    }

    fun dismissCurrent() {
        val primary = _uiState.value.primary ?: return
        activities.remove(primary.id)
        _uiState.update { it.copy(showStackPeek = false) }
        recomputeState(keepExpandedIfSame = false)
        scheduleTransientCleanupIfNeeded()
    }

    fun swipeHorizontal() {
        val current = _uiState.value
        if (current.secondary != null) {
            swapPrimaryAndSecondary()
        } else {
            dismissCurrent()
        }
    }

    fun swapPrimaryAndSecondary() {
        val current = _uiState.value
        val sec = current.secondary ?: return
        val pri = current.primary ?: return
        _uiState.update {
            it.copy(primary = sec, secondary = pri)
        }
    }

    private fun recomputeState(keepExpandedIfSame: Boolean) {
        val now = System.currentTimeMillis()
        activities.entries.removeIf { (_, act) ->
            when (act) {
                is IslandActivity.TransientAlert -> act.expiresAtMs <= now
                is IslandActivity.ScreenshotActivity -> act.expiresAtMs <= now
                is IslandActivity.NotificationBanner -> act.expiresAtMs <= now
                is IslandActivity.GlanceActivity -> act.expiresAtMs <= now
                is IslandActivity.TimerActivity -> act.isCountDown && !act.isPaused && (act.baseTimeMs + 3000L) <= now
                else -> false
            }
        }

        val sorted = activities.values.sortedByDescending { it.priority }
        val primary = sorted.firstOrNull()
        val secondary = sorted.getOrNull(1)?.takeIf {
            it !is IslandActivity.TransientAlert &&
                it !is IslandActivity.ScreenshotActivity &&
                it !is IslandActivity.NotificationBanner &&
                it !is IslandActivity.GlanceActivity &&
                it !is IslandActivity.SystemStatsActivity
        }

        _uiState.update { current ->
            val mode = when {
                primary == null -> IslandMode.IDLE
                keepExpandedIfSame && current.mode == IslandMode.EXPANDED && current.primary?.id == primary.id -> {
                    IslandMode.EXPANDED
                }
                secondary != null -> IslandMode.SPLIT
                else -> IslandMode.COMPACT
            }
            current.copy(
                mode = mode,
                primary = primary,
                secondary = secondary,
                allActivities = sorted,
                showStackPeek = if (primary == null) false else current.showStackPeek
            )
        }
    }

    private fun scheduleTransientCleanupIfNeeded() {
        transientCleanupJob?.cancel()
        val nextExpiry = activities.values.mapNotNull { act ->
            when (act) {
                is IslandActivity.TransientAlert -> act.expiresAtMs
                is IslandActivity.ScreenshotActivity -> act.expiresAtMs
                is IslandActivity.NotificationBanner -> act.expiresAtMs
                is IslandActivity.GlanceActivity -> act.expiresAtMs
                is IslandActivity.TimerActivity -> if (act.isCountDown && !act.isPaused) act.baseTimeMs + 3000L else null
                else -> null
            }
        }.minOrNull() ?: return

        val delayMs = (nextExpiry - System.currentTimeMillis()).coerceAtLeast(100L)
        transientCleanupJob = scope.launch {
            delay(delayMs)
            if (_uiState.value.mode == IslandMode.EXPANDED) {
                delay(3000L)
            }
            if (_uiState.value.mode != IslandMode.EXPANDED) {
                recomputeState(keepExpandedIfSame = false)
            }
            scheduleTransientCleanupIfNeeded()
        }
    }
}
