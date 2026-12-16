package com.dynamicisland.s26.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import android.graphics.drawable.Drawable

enum class IslandMode {
    IDLE,       // Apenas o recorte da câmera (invisível / sem overlay visível)
    COMPACT,    // Pílula única ao redor da câmera
    SPLIT,      // Pílula principal + bolinha lateral (2 atividades simultâneas)
    EXPANDED    // Card completo expandido com controles e ações
}

enum class RingerModeType {
    NORMAL,
    VIBRATE,
    SILENT
}

enum class IslandTheme(val label: String) {
    CLASSIC_BLACK("Clássico"),
    GLASS("Glass"),
    SAMSUNG("Samsung")
}

data class CalibrationConfig(
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val deadZoneDp: Float = 38f,
    val pillHeightDp: Float = 34f,
    val theme: IslandTheme = IslandTheme.CLASSIC_BLACK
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
    val heightPx: Int = 72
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
        val expiresAtMs: Long = System.currentTimeMillis() + 3500L
    ) : IslandActivity {
        override val priority: Int = 90

        enum class AlertType {
            CHARGING,
            LOW_BATTERY,
            BLUETOOTH_CONNECTED,
            RINGER_SILENT,
            RINGER_VIBRATE,
            RINGER_NORMAL
        }
    }

    data class NotificationBanner(
        override val id: String,
        val appName: String,
        val title: String,
        val text: String,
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

    data class TorchActivity(
        override val id: String = "torch_active",
        val cameraId: String
    ) : IslandActivity {
        override val priority: Int = 65
    }

    data class LiveUpdateActivity(
        override val id: String,
        val appName: String,
        val title: String,
        val subtitle: String,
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
        override val contentIntent: PendingIntent? = null
    ) : IslandActivity {
        override val priority: Int = 50
    }
}

data class PrivacyIndicators(
    val cameraActive: Boolean = false,
    val micActive: Boolean = false
)

data class IslandUiState(
    val mode: IslandMode = IslandMode.IDLE,
    val primary: IslandActivity? = null,
    val secondary: IslandActivity? = null,
    val privacy: PrivacyIndicators = PrivacyIndicators(),
    val isFullscreen: Boolean = false,
    val cutout: CutoutGeometry = CutoutGeometry(),
    val calibration: CalibrationConfig = CalibrationConfig(),
    val isServiceRunning: Boolean = false
)
