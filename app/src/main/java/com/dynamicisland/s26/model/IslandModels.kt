package com.dynamicisland.s26.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import com.dynamicisland.s26.animation.MotionPreset

enum class IslandMode {
    IDLE,       // Repouso (oculta, disco na câmera ou pílula discreta)
    COMPACT,    // Pílula única ao redor da câmera
    SPLIT,      // Pílula principal + bolinha lateral (2 atividades simultâneas)
    EXPANDED    // Card completo expandido com controles e ações
}

enum class BluetoothKind(val label: String) {
    EARBUDS("Fones"),
    HEADPHONES("Headphone"),
    SPEAKER("Caixa de som"),
    WATCH("Relógio"),
    CAR("Carro"),
    OTHER("Dispositivo")
}

enum class RingerModeType {
    NORMAL,
    VIBRATE,
    SILENT
}

enum class IslandTheme(val label: String) {
    CLASSIC_BLACK("Clássico"),
    GLASS("Glass"),
    SAMSUNG("Samsung"),
    MINIMAL("Minimal"),
    RGB_GAMING("RGB")
}

enum class IdleStyle(val label: String) {
    HIDDEN("Oculta"),
    CAMERA_DISC("Disco"),
    TINY_PILL("Pílula")
}

data class CalibrationConfig(
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val deadZoneDp: Float = 38f,
    val pillHeightDp: Float = 34f,
    val theme: IslandTheme = IslandTheme.CLASSIC_BLACK,
    val idleStyle: IdleStyle = IdleStyle.HIDDEN,
    val hapticsEnabled: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val privacyHideBody: Boolean = false,
    val showSystemStats: Boolean = false,
    val mutedPackages: Set<String> = emptySet(),
    val hideWhenLocked: Boolean = true,
    val localApiEnabled: Boolean = false,
    val motionPreset: MotionPreset = MotionPreset.NATURAL,
    val matchSystemAnimationSpeed: Boolean = true,
    val blendSeamlessStatusBar: Boolean = false,
    val blendReplacePopups: Boolean = false,
    val touchDebug: Boolean = false
)

data class RemoteReplyAction(
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
    val label: String
)

data class CutoutGeometry(
    val centerX: Int = 540,
    val topY: Int = 24,
    val widthPx: Int = 72,
    val heightPx: Int = 72,
    /** Altura real da barra de status (insets), usada para posicionar a faixa de toque. */
    val statusBarPx: Int = 0
)

sealed interface IslandActivity {
    val id: String
    val priority: Int
    val contentIntent: PendingIntent? get() = null

    data class CallActivity(
        override val id: String,
        val callerName: String,
        val statusText: String,
        val isOngoing: Boolean,
        val startTimeMs: Long,
        val icon: Bitmap? = null,
        val answerIntent: PendingIntent? = null,
        val hangupIntent: PendingIntent? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 100
    }

    data class TransientAlert(
        override val id: String,
        val type: AlertType,
        val title: String,
        val subtitle: String = "",
        val levelPercent: Int? = null,
        val watts: Float? = null,
        val temperatureC: Float? = null,
        val timeToFullMin: Long? = null,
        val powerHistory: List<Float> = emptyList(),
        val bluetoothKind: BluetoothKind? = null,
        val expiresAtMs: Long = System.currentTimeMillis() + 3500L
    ) : IslandActivity {
        override val priority: Int = 90

        enum class AlertType {
            CHARGING,
            FULL_BATTERY,
            LOW_BATTERY,
            POWER_SAVING,
            BLUETOOTH_CONNECTED,
            RINGER_SILENT,
            RINGER_VIBRATE,
            RINGER_NORMAL,
            DND_ON,
            DND_OFF,
            SCREENSHOT,
            TIMER_DONE,
            TASK_DONE,
            HEADSET_CONNECTED,
            HEADSET_DISCONNECTED
        }
    }

    data class ScreenshotActivity(
        override val id: String = "screenshot_latest",
        val uriString: String,
        val thumbnail: Bitmap? = null,
        val expiresAtMs: Long = System.currentTimeMillis() + 5000L
    ) : IslandActivity {
        override val priority: Int = 88
    }

    data class ScreenRecordingActivity(
        override val id: String = "screen_recording",
        val startTimeMs: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val priority: Int = 85
    }

    data class NotificationBanner(
        override val id: String,
        val appName: String,
        val title: String,
        val text: String,
        val participants: List<String> = emptyList(),
        val messages: List<String> = emptyList(),
        val quickReplies: List<String> = emptyList(),
        val icon: Bitmap? = null,
        val replyAction: RemoteReplyAction? = null,
        override val contentIntent: PendingIntent? = null,
        val expiresAtMs: Long = System.currentTimeMillis() + 5000L
    ) : IslandActivity {
        override val priority: Int = 80
    }

    data class TimerActivity(
        override val id: String,
        val label: String,
        val baseTimeMs: Long,
        val isCountDown: Boolean,
        val isPaused: Boolean = false,
        val isLocal: Boolean = false,
        val isStopwatch: Boolean = false,
        val pausedElapsedMs: Long = 0L,
        val laps: List<Long> = emptyList(),
        val toggleIntent: PendingIntent? = null,
        val cancelIntent: PendingIntent? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 70
    }

    data class NavigationActivity(
        override val id: String,
        val appName: String,
        val instruction: String,
        val distanceOrEta: String,
        val icon: Bitmap? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 68
    }

    data class VoiceRecordActivity(
        override val id: String,
        val appName: String,
        val startTimeMs: Long,
        val icon: Bitmap? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 67
    }

    data class CalendarActivity(
        override val id: String,
        val title: String,
        val location: String,
        val beginMs: Long,
        val endMs: Long,
        val joinUrl: String? = null,
        val joinLabel: String? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 66
    }

    data class TorchActivity(
        override val id: String = "torch_active",
        val cameraId: String,
        val strengthLevel: Int = 3,
        val maxStrengthLevel: Int = 5,
        val supportsStrength: Boolean = false
    ) : IslandActivity {
        override val priority: Int = 65
    }

    data class SportsActivity(
        override val id: String,
        val league: String,
        val teamA: String,
        val teamB: String,
        val scoreA: String,
        val scoreB: String,
        val statusText: String,
        val icon: Bitmap? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 64
    }

    data class HealthActivity(
        override val id: String,
        val title: String,
        val metricsText: String,
        val startTimeMs: Long,
        val icon: Bitmap? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 63
    }

    data class LiveUpdateActivity(
        override val id: String,
        val appName: String,
        val title: String,
        val subtitle: String,
        val etaText: String = "",
        val progress: Int,
        val maxProgress: Int,
        val isIndeterminate: Boolean,
        val icon: Bitmap? = null,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 60
    }

    data class MediaActivity(
        override val id: String = "media_session",
        val packageName: String,
        val title: String,
        val artist: String,
        val albumArt: Bitmap? = null,
        val isPlaying: Boolean,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val audioOutputName: String = "Alto-falante",
        val volumePercent: Int = 50,
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 50
    }

    data class GlanceActivity(
        override val id: String = "glance_summary",
        val batteryPercent: Int,
        val isCharging: Boolean,
        val nextEventTitle: String? = null,
        val nextEventBeginMs: Long? = null,
        val expiresAtMs: Long = System.currentTimeMillis() + 6000L
    ) : IslandActivity {
        override val priority: Int = 40
    }

    data class SystemStatsActivity(
        override val id: String = "system_stats",
        val downKbps: Int,
        val upKbps: Int,
        val freeRamMb: Int,
        val tempC: Float?
    ) : IslandActivity {
        override val priority: Int = 35
    }
}

/** Diagnóstico de toque: o que a janela da ilha recebeu. */
data class TouchDebugInfo(
    val count: Int = 0,
    val outsideCount: Int = 0,
    val lastAction: String = "-",
    val lastX: Int = 0,
    val lastY: Int = 0,
    val windowWidth: Int = 0,
    val windowHeight: Int = 0
)

data class PrivacyIndicators(
    val cameraActive: Boolean = false,
    val micActive: Boolean = false
)

data class IslandUiState(
    val mode: IslandMode = IslandMode.IDLE,
    val primary: IslandActivity? = null,
    val secondary: IslandActivity? = null,
    val allActivities: List<IslandActivity> = emptyList(),
    val showStackPeek: Boolean = false,
    val privacy: PrivacyIndicators = PrivacyIndicators(),
    val isFullscreen: Boolean = false,
    val isLocked: Boolean = false,
    /** A janela da ilha está acima da barra de status (modo acessibilidade): toque direto na pílula. */
    val aboveStatusBar: Boolean = false,
    val cutout: CutoutGeometry = CutoutGeometry(),
    val calibration: CalibrationConfig = CalibrationConfig(),
    val isServiceRunning: Boolean = false
)
