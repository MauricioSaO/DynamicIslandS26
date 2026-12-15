package com.dynamicisland.s26.state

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
        _uiState.update { current ->
            if (current.primary == null) return@update current.copy(mode = IslandMode.IDLE)
            val nextMode = if (current.secondary != null) IslandMode.SPLIT else IslandMode.COMPACT
            current.copy(mode = nextMode)
        }
    }

    fun dismissCurrent() {
        val primary = _uiState.value.primary ?: return
        // Não remove mídia/chamada permanentemente; apenas recolhe ou dispensa alertas/notificações
        when (primary) {
            is IslandActivity.NotificationBanner,
            is IslandActivity.TransientAlert -> {
                activities.remove(primary.id)
                recomputeState(keepExpandedIfSame = false)
            }
            else -> collapse()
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
        // Remove expirados
        activities.entries.removeIf { (_, act) ->
            when (act) {
                is IslandActivity.TransientAlert -> act.expiresAtMs <= now
                is IslandActivity.NotificationBanner -> act.expiresAtMs <= now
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
                else -> null
            }
        }.minOrNull() ?: return

        val delayMs = (nextExpiry - System.currentTimeMillis()).coerceAtLeast(100L)
        transientCleanupJob = scope.launch {
            delay(delayMs)
            // Não fecha se o usuário estiver com a ilha expandida interagindo
            if (_uiState.value.mode != IslandMode.EXPANDED) {
                recomputeState(keepExpandedIfSame = false)
                scheduleTransientCleanupIfNeeded()
            }
        }
    }
}
