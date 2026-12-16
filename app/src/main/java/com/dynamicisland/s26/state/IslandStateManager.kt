package com.dynamicisland.s26.state

import com.dynamicisland.s26.model.CalibrationConfig
import com.dynamicisland.s26.model.CutoutGeometry
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.model.IslandUiState
import com.dynamicisland.s26.model.PrivacyIndicators
import com.dynamicisland.s26.model.TouchDebugInfo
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

    private val _touchDebug = MutableStateFlow(TouchDebugInfo())
    val touchDebug: StateFlow<TouchDebugInfo> = _touchDebug.asStateFlow()

    fun recordTouch(action: String, x: Int, y: Int, windowWidth: Int, windowHeight: Int, outside: Boolean) {
        _touchDebug.update {
            it.copy(
                count = it.count + 1,
                outsideCount = it.outsideCount + if (outside) 1 else 0,
                lastAction = action,
                lastX = x,
                lastY = y,
                windowWidth = windowWidth,
                windowHeight = windowHeight
            )
        }
    }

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

    /** Atividade que o usuário abriu; fica no card aberto até ele recolher ou ela sumir. */
    @Volatile private var pinnedId: String? = null
    @Volatile private var lastUserExpandAt = 0L

    fun setServiceRunning(running: Boolean) {
        _uiState.update { it.copy(isServiceRunning = running) }
    }

    fun updateCutout(geometry: CutoutGeometry) {
        _uiState.update { it.copy(cutout = geometry) }
    }

    fun updateCalibration(config: CalibrationConfig) {
        _uiState.update { it.copy(calibration = config) }
    }

    fun setAboveStatusBar(above: Boolean) {
        _uiState.update { it.copy(aboveStatusBar = above) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    /** Ao bloquear, um card aberto volta ao estado compacto para não reaparecer expandido. */
    fun setLocked(locked: Boolean) {
        if (locked) pinnedId = null
        _uiState.update { it.copy(isLocked = locked, showStackPeek = if (locked) false else it.showStackPeek) }
        if (locked) recomputeState()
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
        // Chamada recebida abre o card sozinha.
        if (activity is IslandActivity.CallActivity && !activity.isOngoing && pinnedId == null) {
            pinnedId = activity.id
        }
        recomputeState()
        scheduleTransientCleanupIfNeeded()
    }

    fun removeActivity(id: String) {
        if (activities.remove(id) != null) {
            if (pinnedId == id) pinnedId = null
            recomputeState()
        }
    }

    fun triggerGlance() {
        val glance = glanceProvider?.invoke() ?: return
        activities[glance.id] = glance
        pin(glance.id, showStackPeek = false)
        scheduleTransientCleanupIfNeeded()
    }

    fun toggleStackPeek() {
        _uiState.update { it.copy(showStackPeek = !it.showStackPeek) }
    }

    /** Puxar para baixo um card já aberto mostra todas as atividades em andamento. */
    fun showStackPeek() {
        val current = _uiState.value
        if (current.allActivities.size < 2) return
        val target = pinnedId ?: current.primary?.id ?: return
        pin(target, showStackPeek = true)
    }

    fun focusActivity(id: String) {
        if (!activities.containsKey(id)) return
        pin(id, showStackPeek = false)
    }

    fun expand() {
        val primary = _uiState.value.primary ?: return
        pin(primary.id, showStackPeek = false)
    }

    fun toggleExpanded() {
        if (_uiState.value.mode == IslandMode.EXPANDED) collapse() else expand()
    }

    fun collapse() {
        pinnedId = null
        _uiState.update { it.copy(showStackPeek = false) }
        recomputeState()
        scheduleTransientCleanupIfNeeded()
    }

    /** Toque fora da janela da ilha (ACTION_OUTSIDE). */
    fun collapseFromOutsideTouch() {
        if (_uiState.value.mode != IslandMode.EXPANDED) return
        if (IslandLayoutResolver.shouldIgnoreOutsideTouch(System.currentTimeMillis(), lastUserExpandAt)) return
        collapse()
    }

    fun dismissCurrent() {
        val primary = _uiState.value.primary ?: return
        activities.remove(primary.id)
        if (pinnedId == primary.id) pinnedId = null
        _uiState.update { it.copy(showStackPeek = false) }
        recomputeState()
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
        if (current.mode == IslandMode.EXPANDED) {
            pin(sec.id, showStackPeek = false)
        } else {
            _uiState.update { it.copy(primary = sec, secondary = pri) }
        }
    }

    private fun pin(id: String, showStackPeek: Boolean) {
        pinnedId = id
        lastUserExpandAt = System.currentTimeMillis()
        recomputeState()
        _uiState.update { it.copy(showStackPeek = showStackPeek) }
    }

    @Synchronized
    private fun recomputeState() {
        val now = System.currentTimeMillis()
        activities.entries.removeIf { (id, act) ->
            // A atividade aberta pelo usuário não expira enquanto ele está olhando para ela.
            if (id == pinnedId) return@removeIf false
            isExpired(act, now)
        }

        val layout = IslandLayoutResolver.resolve(activities.values, pinnedId)
        pinnedId = layout.pinnedId

        _uiState.update { current ->
            current.copy(
                mode = layout.mode,
                primary = layout.primary,
                secondary = layout.secondary,
                allActivities = layout.sorted,
                showStackPeek = if (layout.mode == IslandMode.EXPANDED) current.showStackPeek else false
            )
        }
    }

    private fun expiryOf(act: IslandActivity): Long? = when (act) {
        is IslandActivity.TransientAlert -> act.expiresAtMs
        is IslandActivity.ScreenshotActivity -> act.expiresAtMs
        is IslandActivity.NotificationBanner -> act.expiresAtMs
        is IslandActivity.GlanceActivity -> act.expiresAtMs
        is IslandActivity.TimerActivity -> if (act.isCountDown && !act.isPaused) act.baseTimeMs + 3000L else null
        else -> null
    }

    private fun isExpired(act: IslandActivity, now: Long): Boolean = expiryOf(act)?.let { it <= now } ?: false

    private fun scheduleTransientCleanupIfNeeded() {
        transientCleanupJob?.cancel()
        val nextExpiry = activities.values
            .filter { it.id != pinnedId }
            .mapNotNull { expiryOf(it) }
            .minOrNull() ?: return

        val delayMs = (nextExpiry - System.currentTimeMillis()).coerceAtLeast(100L)
        transientCleanupJob = scope.launch {
            delay(delayMs)
            recomputeState()
            scheduleTransientCleanupIfNeeded()
        }
    }
}
