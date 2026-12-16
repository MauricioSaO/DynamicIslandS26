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

    // Callback para controlar mídia diretamente no MediaController ativo
    var mediaActionHandler: MediaActionHandler? = null
    var torchOffHandler: ((String) -> Unit)? = null

    interface MediaActionHandler {
        fun playPause()
        fun next()
        fun previous()
        fun seekTo(positionMs: Long)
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

    fun toggleExpanded() {
        _uiState.update { current ->
            if (current.primary == null) return@update current
            val nextMode = if (current.mode == IslandMode.EXPANDED) {
                if (current.secondary != null) IslandMode.SPLIT else IslandMode.COMPACT
            } else {
                IslandMode.EXPANDED
            }
            current.copy(mode = nextMode)
        }
    }

    fun collapse() {
        val current = _uiState.value
        if (current.primary == null) {
            _uiState.update { it.copy(mode = IslandMode.IDLE) }
            return
        }
        val nextMode = if (current.secondary != null) IslandMode.SPLIT else IslandMode.COMPACT
        _uiState.update { it.copy(mode = nextMode) }
        recomputeState(keepExpandedIfSame = false)
        scheduleTransientCleanupIfNeeded()
    }

    fun dismissCurrent() {
        val primary = _uiState.value.primary ?: return
        activities.remove(primary.id)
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
        // Remove expirados (alertas, notificações e timers regressivos finalizados)
        activities.entries.removeIf { (_, act) ->
            when (act) {
                is IslandActivity.TransientAlert -> act.expiresAtMs <= now
                is IslandActivity.NotificationBanner -> act.expiresAtMs <= now
                is IslandActivity.TimerActivity -> act.isCountDown && (act.baseTimeMs + 3000L) <= now
                else -> false
            }
        }

        val sorted = activities.values.sortedByDescending { it.priority }
        val primary = sorted.firstOrNull()
        val secondary = sorted.getOrNull(1)?.takeIf {
            // Só mostra bolinha lateral para atividades contínuas (não para alertas passageiros)
            it !is IslandActivity.TransientAlert && it !is IslandActivity.NotificationBanner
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
                secondary = secondary
            )
        }
    }

    private fun scheduleTransientCleanupIfNeeded() {
        transientCleanupJob?.cancel()
        val nextExpiry = activities.values.mapNotNull { act ->
            when (act) {
                is IslandActivity.TransientAlert -> act.expiresAtMs
                is IslandActivity.NotificationBanner -> act.expiresAtMs
                is IslandActivity.TimerActivity -> if (act.isCountDown) act.baseTimeMs + 3000L else null
                else -> null
            }
        }.minOrNull() ?: return

        val delayMs = (nextExpiry - System.currentTimeMillis()).coerceAtLeast(100L)
        transientCleanupJob = scope.launch {
            delay(delayMs)
            if (_uiState.value.mode == IslandMode.EXPANDED) {
                // Se o usuário ainda estiver olhando expandido, tenta novamente em 3s
                delay(3000L)
            }
            if (_uiState.value.mode != IslandMode.EXPANDED) {
                recomputeState(keepExpandedIfSame = false)
            }
            scheduleTransientCleanupIfNeeded()
        }
    }
}
