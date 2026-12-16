package com.dynamicisland.s26.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.RemoteReplyAction
import com.dynamicisland.s26.state.IslandStateManager

class IslandNotificationListener : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeMediaController: MediaController? = null
    private var audioManager: AudioManager? = null

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindPrimaryMediaController(controllers?.firstOrNull())
        }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishMediaState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishMediaState()
        }

        override fun onSessionDestroyed() {
            activeMediaController = null
            IslandStateManager.removeActivity("media_session")
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager

        val component = ComponentName(this, IslandNotificationListener::class.java)
        runCatching {
            val sessions = mediaSessionManager?.getActiveSessions(component)
            bindPrimaryMediaController(sessions?.firstOrNull())
            mediaSessionManager?.addOnActiveSessionsChangedListener(activeSessionsListener, component)
        }

        IslandStateManager.mediaActionHandler = object : IslandStateManager.MediaActionHandler {
            override fun playPause() {
                val controller = activeMediaController ?: return
                val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                if (isPlaying) controller.transportControls.pause()
                else controller.transportControls.play()
            }

            override fun next() {
                activeMediaController?.transportControls?.skipToNext()
            }

            override fun previous() {
                activeMediaController?.transportControls?.skipToPrevious()
            }

            override fun seekTo(positionMs: Long) {
                activeMediaController?.transportControls?.seekTo(positionMs)
            }

            override fun setVolume(percent: Int) {
                val am = audioManager ?: return
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                publishMediaState()
            }
        }

        // Processa notificações já ativas ao conectar
        runCatching {
            activeNotifications?.forEach { onNotificationPosted(it) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
        activeMediaController?.unregisterCallback(mediaCallback)
        activeMediaController = null
        IslandStateManager.mediaActionHandler = null
    }

    private val deliveryAndRidePackages = setOf(
        "com.ubercab",
        "com.ubercab.eats",
        "com.taxis99",
        "br.com.brainweb.ifood",
        "com.grability.rappi",
        "com.ubercab.driver",
        "com.application.zomato",
        "in.swiggy.android"
    )

    private var lastInterruptionFilter: Int? = null

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        super.onInterruptionFilterChanged(interruptionFilter)
        if (lastInterruptionFilter == null) {
            lastInterruptionFilter = interruptionFilter
            return
        }
        if (lastInterruptionFilter == interruptionFilter) return
        lastInterruptionFilter = interruptionFilter

        val isDnd = interruptionFilter != INTERRUPTION_FILTER_ALL
        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "dnd_mode",
                type = if (isDnd) IslandActivity.TransientAlert.AlertType.DND_ON
                else IslandActivity.TransientAlert.AlertType.DND_OFF,
                title = if (isDnd) "Não Perturbe" else "Não Perturbe desativado",
                subtitle = if (isDnd) "Ativado" else "",
                expiresAtMs = System.currentTimeMillis() + 2800L
            )
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (pkg in IslandStateManager.uiState.value.calibration.mutedPackages) return

        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val appName = getAppName(pkg)
        val iconBitmap = runCatching {
            notification.smallIcon?.loadDrawable(this)?.toBitmap(96)
        }.getOrNull()

        // 1. Chamadas (Telefone, WhatsApp, Meet, etc.)
        if (notification.category == Notification.CATEGORY_CALL) {
            val actions = notification.actions ?: emptyArray()
            val hangupIntent = actions.firstOrNull {
                it.title?.toString()?.contains("desligar", true) == true ||
                    it.title?.toString()?.contains("recusar", true) == true ||
                    it.title?.toString()?.contains("decline", true) == true ||
                    it.title?.toString()?.contains("end", true) == true
            }?.actionIntent ?: actions.lastOrNull()?.actionIntent

            val answerIntent = actions.firstOrNull {
                it.title?.toString()?.contains("atender", true) == true ||
                    it.title?.toString()?.contains("answer", true) == true
            }?.actionIntent

            IslandStateManager.upsertActivity(
                IslandActivity.CallActivity(
                    id = "call_${sbn.key}",
                    callerName = title.ifBlank { appName },
                    statusText = text.ifBlank { "Em chamada" },
                    isOngoing = sbn.isOngoing,
                    startTimeMs = notification.`when`.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    icon = iconBitmap,
                    answerIntent = answerIntent,
                    hangupIntent = hangupIntent,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 2. Gravador de Voz Samsung (Now Bar)
        if (sbn.isOngoing && pkg == "com.sec.android.app.voicenote") {
            IslandStateManager.upsertActivity(
                IslandActivity.VoiceRecordActivity(
                    id = "voice_${sbn.key}",
                    appName = appName,
                    startTimeMs = notification.`when`.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    icon = iconBitmap,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 3. Samsung Health Treino (Now Bar)
        if (sbn.isOngoing && pkg == "com.sec.android.app.shealth") {
            IslandStateManager.upsertActivity(
                IslandActivity.HealthActivity(
                    id = "health_${sbn.key}",
                    title = title.ifBlank { "Treino" },
                    metricsText = text,
                    startTimeMs = notification.`when`.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    icon = iconBitmap,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 4. Esportes ao vivo (Now Bar / Google Sports)
        if (sbn.isOngoing && pkg == "com.google.android.googlequicksearchbox" &&
            (title.contains(" vs ", true) || title.contains(" - ") || text.contains(" x ", true))
        ) {
            val parts = title.split(" vs ", " - ", ignoreCase = true)
            val teamA = parts.getOrNull(0)?.trim()?.take(12).orEmpty().ifBlank { "Time A" }
            val teamB = parts.getOrNull(1)?.trim()?.take(12).orEmpty().ifBlank { "Time B" }
            val nums = Regex("\\d+").findAll(text).map { it.value }.toList()
            val scoreA = nums.getOrNull(0) ?: "0"
            val scoreB = nums.getOrNull(1) ?: "0"
            IslandStateManager.upsertActivity(
                IslandActivity.SportsActivity(
                    id = "sports_${sbn.key}",
                    league = "Ao vivo",
                    teamA = teamA,
                    teamB = teamB,
                    scoreA = scoreA,
                    scoreB = scoreB,
                    statusText = text.ifBlank { "Em andamento" },
                    icon = iconBitmap,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 5. Timer / Cronômetro / Alarme
        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        if (usesChronometer || notification.category == Notification.CATEGORY_ALARM) {
            val isCountDown = extras.getBoolean("android.chronometerCountDown", false)
            val actions = notification.actions ?: emptyArray()
            val toggleIntent = actions.getOrNull(0)?.actionIntent
            val cancelIntent = actions.getOrNull(1)?.actionIntent

            IslandStateManager.upsertActivity(
                IslandActivity.TimerActivity(
                    id = "timer_${sbn.key}",
                    label = title.ifBlank { "Timer" },
                    baseTimeMs = notification.`when`.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    isCountDown = isCountDown,
                    toggleIntent = toggleIntent,
                    cancelIntent = cancelIntent,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 6. Navegação (Google Maps / Waze)
        if (sbn.isOngoing && (pkg == "com.google.android.apps.maps" || pkg == "com.waze")) {
            if (title.isNotBlank() || text.isNotBlank()) {
                IslandStateManager.upsertActivity(
                    IslandActivity.NavigationActivity(
                        id = "nav_${sbn.key}",
                        appName = appName,
                        instruction = title.ifBlank { text },
                        distanceOrEta = if (title.isNotBlank()) text else "",
                        icon = iconBitmap,
                        contentIntent = notification.contentIntent
                    )
                )
                return
            }
        }

        // 7. Live Activities & Delivery / Corridas (Uber, 99, iFood, Rappi, downloads)
        val maxProgress = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val isDeliveryOrRide = sbn.isOngoing && pkg in deliveryAndRidePackages

        val tracked = progressTracking[sbn.key]
        val reachedEnd = maxProgress > 0 && progress >= maxProgress
        val stillRunning = sbn.isOngoing && (maxProgress > 0 || indeterminate) && !reachedEnd
        if (tracked != null && !stillRunning) {
            progressTracking.remove(sbn.key)
            IslandStateManager.removeActivity("live_${sbn.key}")
            if (reachedEnd || tracked.fraction >= 0.9f) {
                announceTaskDone(tracked, title)
                return
            }
        }
        if (maxProgress > 0 && !isDeliveryOrRide && stillRunning) {
            progressTracking[sbn.key] = TrackedProgress(
                appName = appName,
                title = title.ifBlank { appName },
                fraction = progress.toFloat() / maxProgress
            )
        }

        if (sbn.isOngoing && (maxProgress > 0 || indeterminate || isDeliveryOrRide)) {
            val etaMatch = Regex("\\d+\\s?min").find("$title $text")?.value.orEmpty()
            IslandStateManager.upsertActivity(
                IslandActivity.LiveUpdateActivity(
                    id = "live_${sbn.key}",
                    appName = appName,
                    title = title.ifBlank { appName },
                    subtitle = text,
                    etaText = etaMatch,
                    progress = if (maxProgress > 0) progress else 50,
                    maxProgress = if (maxProgress > 0) maxProgress else 100,
                    isIndeterminate = indeterminate && !isDeliveryOrRide,
                    icon = iconBitmap,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // Ignora notificações silenciosas/contínuas de sistema sem progresso (ex.: mídia já tratada por MediaSession)
        if (sbn.isOngoing || (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return
        }

        // 8. Notificação comum / Mensagem com resposta rápida (RemoteInput)
        if (title.isBlank() && text.isBlank()) return

        val replyAction = notification.actions?.firstNotNullOfOrNull { action ->
            val remoteInput = action.remoteInputs?.firstOrNull() ?: return@firstNotNullOfOrNull null
            val pendingIntent = action.actionIntent ?: return@firstNotNullOfOrNull null
            RemoteReplyAction(
                pendingIntent = pendingIntent,
                remoteInput = remoteInput,
                label = action.title?.toString() ?: "Responder"
            )
        }

        val hideBody = IslandStateManager.uiState.value.calibration.privacyHideBody
        @Suppress("DEPRECATION")
        val rawMsgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        val parsedMsgs = mutableListOf<String>()
        val senders = linkedSetOf<String>()
        rawMsgs?.forEach { item ->
            val b = item as? android.os.Bundle ?: return@forEach
            val sender = b.getCharSequence("sender")?.toString()
                ?: (b.getParcelable("sender_person") as? android.app.Person)?.name?.toString()
                ?: ""
            val msgText = b.getCharSequence("text")?.toString().orEmpty()
            if (sender.isNotBlank()) senders.add(sender)
            if (msgText.isNotBlank()) {
                parsedMsgs.add(if (sender.isNotBlank()) "$sender: $msgText" else msgText)
            }
        }
        val choices = replyAction?.remoteInput?.choices?.mapNotNull { it?.toString() }.orEmpty()

        IslandStateManager.upsertActivity(
            IslandActivity.NotificationBanner(
                id = "notif_${sbn.key}",
                appName = appName,
                title = title.ifBlank { appName },
                text = if (hideBody) "Conteúdo oculto (privacidade)" else text,
                participants = senders.take(3),
                messages = if (hideBody) emptyList() else parsedMsgs.takeLast(3),
                quickReplies = choices.take(3),
                icon = iconBitmap,
                replyAction = replyAction,
                contentIntent = notification.contentIntent
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        progressTracking.remove(key)?.let { tracked ->
            // Apps costumam remover a notificação de progresso assim que terminam.
            if (tracked.fraction >= 0.95f) announceTaskDone(tracked, null)
        }
        IslandStateManager.removeActivity("call_$key")
        IslandStateManager.removeActivity("voice_$key")
        IslandStateManager.removeActivity("health_$key")
        IslandStateManager.removeActivity("sports_$key")
        IslandStateManager.removeActivity("timer_$key")
        IslandStateManager.removeActivity("nav_$key")
        IslandStateManager.removeActivity("live_$key")
        IslandStateManager.removeActivity("notif_$key")
    }

    private data class TrackedProgress(val appName: String, val title: String, val fraction: Float)

    /** Notificações com barra de progresso em andamento, para anunciar a conclusão com um ✓. */
    private val progressTracking = HashMap<String, TrackedProgress>()

    private fun announceTaskDone(tracked: TrackedProgress, finalTitle: String?) {
        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "task_done",
                type = IslandActivity.TransientAlert.AlertType.TASK_DONE,
                title = "Concluído",
                subtitle = finalTitle?.takeIf { it.isNotBlank() } ?: tracked.title,
                expiresAtMs = System.currentTimeMillis() + 3000L
            )
        )
    }

    private fun bindPrimaryMediaController(controller: MediaController?) {
        if (activeMediaController?.sessionToken == controller?.sessionToken) {
            publishMediaState()
            return
        }
        activeMediaController?.unregisterCallback(mediaCallback)
        activeMediaController = controller
        if (controller != null) {
            controller.registerCallback(mediaCallback)
            publishMediaState()
        } else {
            IslandStateManager.removeActivity("media_session")
        }
    }

    private fun publishMediaState() {
        val controller = activeMediaController ?: return
        val state = controller.playbackState
        val metadata = controller.metadata

        if (state == null || state.state == PlaybackState.STATE_NONE || state.state == PlaybackState.STATE_STOPPED) {
            IslandStateManager.removeActivity("media_session")
            return
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Mídia"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: getAppName(controller.packageName)
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val volPct = audioManager?.let { am ->
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            (am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100) / max
        } ?: 50

        IslandStateManager.upsertActivity(
            IslandActivity.MediaActivity(
                packageName = controller.packageName,
                title = title,
                artist = artist,
                albumArt = art,
                isPlaying = state.state == PlaybackState.STATE_PLAYING,
                positionMs = state.position.coerceAtLeast(0L),
                durationMs = duration.coerceAtLeast(0L),
                audioOutputName = getCurrentAudioOutputName(),
                volumePercent = volPct,
                contentIntent = controller.sessionActivity
            )
        )
    }

    private fun getCurrentAudioOutputName(): String {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: return "Alto-falante"
        val bluetooth = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        return bluetooth?.productName?.toString() ?: "Galaxy S26+"
    }

    private fun getAppName(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg)
    }

    private fun Drawable.toBitmap(sizePx: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null) return bitmap
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bmp
    }
}
