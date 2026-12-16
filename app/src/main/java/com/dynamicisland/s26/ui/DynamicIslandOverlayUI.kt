package com.dynamicisland.s26.ui

import com.dynamicisland.s26.animation.IslandGestures
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.provider.Settings
import android.app.RemoteInput
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynamicisland.s26.model.BluetoothKind
import com.dynamicisland.s26.model.IdleStyle
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.model.IslandTheme
import com.dynamicisland.s26.model.IslandUiState
import com.dynamicisland.s26.monitor.TimerManager
import com.dynamicisland.s26.state.IslandStateManager
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val IslandBlack = Color(0xFF000000)
private val IslandBorder = Color(0xFF222228)
private val AppleGreen = Color(0xFF30D158)
private val AppleOrange = Color(0xFFFF9F0A)
private val AppleRed = Color(0xFFFF453A)
private val AppleBlue = Color(0xFF0A84FF)
private val ApplePurple = Color(0xFFBF5AF2)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandOverlay(
    state: IslandUiState,
    onRequestKeyboardFocus: (Boolean) -> Unit
) {
    if (state.isFullscreen) return
    if (state.isLocked && state.calibration.hideWhenLocked) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val cal = state.calibration
    val primary = state.primary

    val baseTopDp: Dp = with(density) { (state.cutout.topY.coerceAtLeast(10)).toDp() }
    val topOffsetDp: Dp = (baseTopDp + cal.offsetYDp.dp).coerceAtLeast(0.dp)
    val minPillHeightDp: Dp = cal.pillHeightDp.dp.coerceIn(28.dp, 46.dp)
    val cameraDeadZoneDp: Dp = cal.deadZoneDp.dp.coerceIn(28.dp, 56.dp)

    if (primary == null && cal.idleStyle == IdleStyle.HIDDEN) return

    // Motor de molas: preset escolhido + escala de animação do sistema (Opções do desenvolvedor).
    val animatorScale = remember(cal.matchSystemAnimationSpeed) {
        if (cal.matchSystemAnimationSpeed) {
            runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            }.getOrDefault(1f)
        } else 1f
    }
    val preset = cal.motionPreset
    val springStiffness = preset.stiffnessFor(animatorScale)

    val cornerRadius by animateDpAsState(
        targetValue = if (state.mode == IslandMode.EXPANDED) 32.dp else 24.dp,
        animationSpec = spring(dampingRatio = preset.dampingRatio, stiffness = springStiffness),
        label = "cornerRadius"
    )

    // Compressão ao toque: a ilha "afunda" levemente enquanto o dedo está sobre ela.
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = springStiffness * 1.6f),
        label = "pressScale"
    )

    // Altura da faixa de toque: do fim da pílula até um pouco abaixo da barra de status.
    val statusBarHeightDp: Dp = remember(state.cutout.statusBarPx) {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val resPx = if (id > 0) context.resources.getDimensionPixelSize(id) else 0
        // Usa o maior entre o inset real e o recurso: se a faixa começar dentro da barra de
        // status, o toque vai para a barra e nunca chega à ilha.
        with(density) { maxOf(resPx, state.cutout.statusBarPx).toDp() }
    }
    val pillBottomDp = topOffsetDp + minPillHeightDp
    // Acima da barra de status (modo acessibilidade) o toque chega direto na pílula: sem faixa.
    val touchStripDp: Dp = if (state.isFullscreen || state.aboveStatusBar) 0.dp
        else ((statusBarHeightDp - pillBottomDp).coerceAtLeast(0.dp) + TOUCH_STRIP_EXTRA)

    LaunchedEffect(state.mode) {
        if (state.mode != IslandMode.EXPANDED) {
            onRequestKeyboardFocus(false)
        }
    }

    val isSplit = state.mode == IslandMode.SPLIT && state.secondary != null
    val samsungAccent = remember(cal.theme) {
        if (cal.theme == IslandTheme.SAMSUNG) dynamicDarkColorScheme(context).primary else AppleBlue
    }
    val pillBackground = when (cal.theme) {
        IslandTheme.CLASSIC_BLACK -> IslandBlack
        IslandTheme.GLASS -> Color(0xD6121216)
        IslandTheme.SAMSUNG -> Color(0xFF0A0A0E)
        IslandTheme.MINIMAL -> Color(0xEE0D0D10)
        IslandTheme.RGB_GAMING -> IslandBlack
    }

    val rgbTransition = rememberInfiniteTransition(label = "rgb")
    val rgbShift by rgbTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "rgbShift"
    )

    val borderBrush: Brush = when {
        cal.theme == IslandTheme.RGB_GAMING -> Brush.linearGradient(
            listOf(
                Color(0xFFFF2E63),
                Color(0xFF08D9D6).copy(alpha = 0.6f + 0.4f * rgbShift),
                Color(0xFF9D4EDD)
            )
        )
        cal.theme == IslandTheme.MINIMAL -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        primary is IslandActivity.TorchActivity -> Brush.linearGradient(listOf(AppleOrange.copy(0.65f), AppleOrange.copy(0.65f)))
        primary is IslandActivity.CallActivity -> Brush.linearGradient(listOf(AppleGreen.copy(0.65f), AppleGreen.copy(0.65f)))
        primary is IslandActivity.ScreenRecordingActivity -> Brush.linearGradient(listOf(AppleRed.copy(0.75f), AppleRed.copy(0.75f)))
        primary is IslandActivity.VoiceRecordActivity -> Brush.linearGradient(listOf(AppleRed.copy(0.65f), AppleRed.copy(0.65f)))
        primary is IslandActivity.NavigationActivity -> Brush.linearGradient(listOf(AppleGreen.copy(0.65f), AppleGreen.copy(0.65f)))
        primary is IslandActivity.HealthActivity -> Brush.linearGradient(listOf(AppleGreen.copy(0.65f), AppleGreen.copy(0.65f)))
        primary is IslandActivity.SportsActivity -> Brush.linearGradient(listOf(AppleBlue.copy(0.65f), AppleBlue.copy(0.65f)))
        primary is IslandActivity.CalendarActivity -> Brush.linearGradient(listOf(ApplePurple.copy(0.65f), ApplePurple.copy(0.65f)))
        primary is IslandActivity.TransientAlert -> {
            val c = alertColor(primary.type).copy(alpha = 0.65f)
            Brush.linearGradient(listOf(c, c))
        }
        cal.theme == IslandTheme.GLASS -> Brush.linearGradient(listOf(Color.White.copy(0.28f), Color.White.copy(0.12f)))
        cal.theme == IslandTheme.SAMSUNG -> Brush.linearGradient(listOf(samsungAccent.copy(0.7f), samsungAccent.copy(0.4f)))
        else -> Brush.linearGradient(listOf(IslandBorder, IslandBorder))
    }

    Box(
        modifier = Modifier
            .padding(top = topOffsetDp)
            .offset(x = cal.offsetXDp.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AnimatedVisibility(visible = isSplit) {
                Spacer(modifier = Modifier.width(minPillHeightDp + 8.dp))
            }

            // PÍLULA PRINCIPAL + faixa de toque.
            // A janela da barra de status fica acima de overlays de apps e recebe os toques feitos
            // ao lado da câmera. Por isso os gestos ficam numa coluna que inclui uma faixa
            // invisível logo abaixo da barra de status, onde o toque chega até a ilha.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .pointerInput(state.mode, primary?.id, isSplit) {
                        val threshold = 48.dp.toPx()
                        var dragX = 0f
                        var dragY = 0f
                        detectDragGestures(
                            onDragStart = { dragX = 0f; dragY = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                dragX += amount.x
                                dragY += amount.y
                            },
                            onDragEnd = {
                                when (IslandGestures.classify(dragX, dragY, threshold)) {
                                    IslandGestures.Swipe.SIDEWAYS -> if (primary != null) {
                                        if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        IslandStateManager.swipeHorizontal()
                                    }
                                    IslandGestures.Swipe.DOWN -> {
                                        if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when {
                                            primary == null -> IslandStateManager.triggerGlance()
                                            state.mode == IslandMode.EXPANDED -> IslandStateManager.showStackPeek()
                                            else -> IslandStateManager.expand()
                                        }
                                    }
                                    IslandGestures.Swipe.UP -> {
                                        if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        IslandStateManager.collapse()
                                    }
                                    IslandGestures.Swipe.NONE -> Unit
                                }
                            }
                        )
                    }
                    .combinedClickable(
                        interactionSource = pressSource,
                        indication = null,
                        onClick = {
                            if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            when {
                                primary == null -> IslandStateManager.triggerGlance()
                                // Toque na ilha compacta expande; no card aberto, abre o app da atividade.
                                state.mode != IslandMode.EXPANDED -> IslandStateManager.expand()
                                state.showStackPeek -> IslandStateManager.collapse()
                                else -> {
                                    primary.contentIntent?.let { runCatching { it.send() } }
                                    IslandStateManager.collapse()
                                }
                            }
                        },
                        onLongClick = {
                            if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            when {
                                primary == null -> IslandStateManager.triggerGlance()
                                state.allActivities.size > 1 -> IslandStateManager.showStackPeek()
                                else -> IslandStateManager.toggleExpanded()
                            }
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = preset.dampingRatio,
                                stiffness = springStiffness
                            )
                        )
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(pillBackground)
                        .border(1.2.dp, borderBrush, RoundedCornerShape(cornerRadius))
                        .padding(
                            horizontal = when {
                                state.mode == IslandMode.EXPANDED -> 16.dp
                                primary == null -> 0.dp
                                else -> 12.dp
                            },
                            vertical = when {
                                state.mode == IslandMode.EXPANDED -> 14.dp
                                primary == null -> 0.dp
                                else -> 6.dp
                            }
                        )
                ) {
                    if (primary == null) {
                        IdleCameraPill(cal.idleStyle, cameraDeadZoneDp, minPillHeightDp)
                    } else {
                        when (state.mode) {
                            IslandMode.EXPANDED -> ExpandedContent(
                                state = state,
                                activity = primary,
                                cameraClearanceDp = (minPillHeightDp - 10.dp).coerceAtLeast(24.dp),
                                onRequestKeyboardFocus = onRequestKeyboardFocus
                            )
                            IslandMode.COMPACT, IslandMode.SPLIT -> CompactContent(
                                activity = primary,
                                minHeight = minPillHeightDp,
                                cameraDeadZoneDp = cameraDeadZoneDp,
                                cameraDot = state.privacy.cameraActive,
                                micDot = state.privacy.micActive
                            )
                            IslandMode.IDLE -> Unit
                        }
                    }
                }

                if (touchStripDp > 0.dp && state.mode != IslandMode.EXPANDED) {
                    Spacer(
                        modifier = Modifier
                            .width(TOUCH_STRIP_WIDTH)
                            .height(touchStripDp)
                            .then(
                                if (cal.touchDebug) Modifier.background(Color(0x66FF3B30)) else Modifier
                            )
                    )
                }
                if (cal.touchDebug) {
                    TouchDebugLabel(statusBarHeightDp = statusBarHeightDp, pillBottomDp = pillBottomDp)
                }
            }

            // BOLINHA LATERAL (MODO SPLIT)
            AnimatedVisibility(
                visible = isSplit,
                enter = scaleIn(spring(dampingRatio = preset.dampingRatio, stiffness = springStiffness)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                state.secondary?.let { secondary ->
                    Row {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(minPillHeightDp)
                                .clip(CircleShape)
                                .background(pillBackground)
                                .border(1.2.dp, borderBrush, CircleShape)
                                .clickable {
                                    if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    IslandStateManager.swapPrimaryAndSecondary()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            SecondaryBubbleIcon(secondary)
                        }
                    }
                }
            }
        }
    }
}

/** Mostra, no modo diagnóstico, quantos toques a janela da ilha recebeu e onde. */
@Composable
private fun TouchDebugLabel(statusBarHeightDp: Dp, pillBottomDp: Dp) {
    val info by IslandStateManager.touchDebug.collectAsState()
    Text(
        text = "toques ${info.count} (fora ${info.outsideCount}) • ${info.lastAction} @${info.lastX},${info.lastY}\n" +
            "janela ${info.windowWidth}x${info.windowHeight} • barra ${statusBarHeightDp.value.toInt()}dp • pílula até ${pillBottomDp.value.toInt()}dp",
        color = Color.White,
        fontSize = 10.sp,
        modifier = Modifier
            .padding(top = 4.dp)
            .background(Color(0xCC000000), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

private val TOUCH_STRIP_WIDTH = 150.dp
private val TOUCH_STRIP_EXTRA = 22.dp

@Composable
private fun IdleCameraPill(style: IdleStyle, cameraDeadZoneDp: Dp, pillHeightDp: Dp) {
    val width = when (style) {
        IdleStyle.CAMERA_DISC -> cameraDeadZoneDp + 6.dp
        IdleStyle.TINY_PILL -> cameraDeadZoneDp + 44.dp
        IdleStyle.HIDDEN -> 0.dp
    }
    Box(modifier = Modifier.width(width).height(pillHeightDp))
}

@Composable
private fun CompactContent(
    activity: IslandActivity,
    minHeight: Dp,
    cameraDeadZoneDp: Dp,
    cameraDot: Boolean,
    micDot: Boolean
) {
    val sideSlotWidth = when (activity) {
        is IslandActivity.NotificationBanner -> 68.dp
        is IslandActivity.TransientAlert -> 54.dp
        else -> 46.dp
    }

    Row(
        modifier = Modifier.height(minHeight - 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (activity) {
                    is IslandActivity.MediaActivity -> AlbumArtThumb(activity.albumArt, 22.dp)
                    is IslandActivity.CallActivity -> Icon(Icons.Rounded.Call, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
                    is IslandActivity.ScreenshotActivity -> Icon(Icons.Rounded.PhotoCamera, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
                    is IslandActivity.ScreenRecordingActivity -> Icon(Icons.Rounded.FiberManualRecord, null, tint = AppleRed, modifier = Modifier.size(16.dp))
                    is IslandActivity.VoiceRecordActivity -> Icon(Icons.Rounded.Mic, null, tint = AppleRed, modifier = Modifier.size(16.dp))
                    is IslandActivity.TimerActivity -> Icon(Icons.Rounded.Timer, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
                    is IslandActivity.NavigationActivity -> IconThumbOrFallback(activity.icon, Icons.Rounded.Navigation, AppleGreen, 18.dp)
                    is IslandActivity.CalendarActivity -> Icon(Icons.Rounded.CalendarToday, null, tint = ApplePurple, modifier = Modifier.size(16.dp))
                    is IslandActivity.TorchActivity -> Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(18.dp))
                    is IslandActivity.SportsActivity -> Icon(Icons.Rounded.SportsSoccer, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
                    is IslandActivity.HealthActivity -> Icon(Icons.Rounded.DirectionsRun, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
                    is IslandActivity.LiveUpdateActivity -> IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, AppleBlue, 18.dp)
                    is IslandActivity.NotificationBanner -> IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, Color.White, 18.dp)
                    is IslandActivity.TransientAlert -> AlertIcon(activity.type, 18.dp, activity.bluetoothKind)
                    is IslandActivity.GlanceActivity -> Icon(Icons.Rounded.Schedule, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
                    is IslandActivity.SystemStatsActivity -> Icon(Icons.Rounded.Speed, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.width(cameraDeadZoneDp))

        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when (activity) {
                    is IslandActivity.MediaActivity -> AudioWaveform(isPlaying = activity.isPlaying)
                    is IslandActivity.CallActivity -> LiveChronometerText(activity.startTimeMs, isCountDown = false, color = AppleGreen)
                    is IslandActivity.ScreenshotActivity -> Text("Print", color = AppleBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    is IslandActivity.ScreenRecordingActivity -> LiveChronometerText(activity.startTimeMs, isCountDown = false, color = AppleRed)
                    is IslandActivity.VoiceRecordActivity -> LiveChronometerText(activity.startTimeMs, isCountDown = false, color = AppleRed)
                    is IslandActivity.TimerActivity -> {
                        if (activity.isPaused) {
                            Text(formatDurationMs(activity.pausedElapsedMs), color = AppleOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            LiveChronometerText(activity.baseTimeMs, isCountDown = activity.isCountDown, color = AppleOrange)
                        }
                    }
                    is IslandActivity.NavigationActivity -> Text(
                        activity.distanceOrEta.ifBlank { activity.instruction },
                        color = AppleGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    is IslandActivity.CalendarActivity -> LiveChronometerText(activity.beginMs, isCountDown = true, color = ApplePurple)
                    is IslandActivity.TorchActivity -> Text("Ativa", color = AppleOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    is IslandActivity.SportsActivity -> Text("${activity.scoreA}×${activity.scoreB}", color = AppleBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    is IslandActivity.HealthActivity -> LiveChronometerText(activity.startTimeMs, isCountDown = false, color = AppleGreen)
                    is IslandActivity.LiveUpdateActivity -> {
                        val txt = activity.etaText.ifBlank {
                            if (activity.maxProgress > 0) "${(activity.progress * 100) / activity.maxProgress}%" else "•"
                        }
                        Text(txt, color = AppleOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    is IslandActivity.NotificationBanner -> Text(
                        activity.title,
                        color = Color.White,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    is IslandActivity.TransientAlert -> Text(
                        activity.levelPercent?.let { "$it%" } ?: activity.title,
                        color = alertColor(activity.type),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    is IslandActivity.GlanceActivity -> Text("${activity.batteryPercent}%", color = AppleBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    is IslandActivity.SystemStatsActivity -> Text("↓${activity.downKbps}K", color = AppleBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                if (cameraDot) Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(AppleGreen))
                if (micDot) Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(AppleOrange))
            }
        }
    }
}

@Composable
private fun SecondaryBubbleIcon(activity: IslandActivity) {
    when (activity) {
        is IslandActivity.MediaActivity -> AlbumArtThumb(activity.albumArt, 22.dp)
        is IslandActivity.CallActivity -> Icon(Icons.Rounded.Call, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
        is IslandActivity.ScreenRecordingActivity -> Icon(Icons.Rounded.FiberManualRecord, null, tint = AppleRed, modifier = Modifier.size(16.dp))
        is IslandActivity.VoiceRecordActivity -> Icon(Icons.Rounded.Mic, null, tint = AppleRed, modifier = Modifier.size(16.dp))
        is IslandActivity.TimerActivity -> Icon(Icons.Rounded.Timer, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
        is IslandActivity.NavigationActivity -> Icon(Icons.Rounded.Navigation, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
        is IslandActivity.CalendarActivity -> Icon(Icons.Rounded.CalendarToday, null, tint = ApplePurple, modifier = Modifier.size(16.dp))
        is IslandActivity.TorchActivity -> Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
        is IslandActivity.SportsActivity -> Icon(Icons.Rounded.SportsSoccer, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
        is IslandActivity.HealthActivity -> Icon(Icons.Rounded.DirectionsRun, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
        is IslandActivity.LiveUpdateActivity -> IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, AppleBlue, 18.dp)
        else -> Icon(Icons.Rounded.Notifications, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ExpandedContent(
    state: IslandUiState,
    activity: IslandActivity,
    cameraClearanceDp: Dp,
    onRequestKeyboardFocus: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .width(332.dp)
            .padding(top = cameraClearanceDp)
    ) {
        if (state.showStackPeek && state.allActivities.size > 1) {
            StackPeekList(state.allActivities)
        } else {
            when (activity) {
                is IslandActivity.MediaActivity -> ExpandedMedia(activity)
                is IslandActivity.CallActivity -> ExpandedCall(activity)
                is IslandActivity.ScreenshotActivity -> ExpandedScreenshot(activity)
                is IslandActivity.ScreenRecordingActivity -> ExpandedScreenRecording(activity)
                is IslandActivity.VoiceRecordActivity -> ExpandedVoiceRecord(activity)
                is IslandActivity.TimerActivity -> ExpandedTimer(activity)
                is IslandActivity.NavigationActivity -> ExpandedNavigation(activity)
                is IslandActivity.CalendarActivity -> ExpandedCalendar(activity)
                is IslandActivity.TorchActivity -> ExpandedTorch(activity)
                is IslandActivity.SportsActivity -> ExpandedSports(activity)
                is IslandActivity.HealthActivity -> ExpandedHealth(activity)
                is IslandActivity.LiveUpdateActivity -> ExpandedLiveUpdate(activity)
                is IslandActivity.NotificationBanner -> ExpandedNotification(activity, onRequestKeyboardFocus)
                is IslandActivity.TransientAlert -> ExpandedAlert(activity)
                is IslandActivity.GlanceActivity -> ExpandedGlance(activity)
                is IslandActivity.SystemStatsActivity -> ExpandedSystemStats(activity)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.allActivities.size > 1) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1F1F24))
                        .clickable { IslandStateManager.toggleStackPeek() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Layers, null, tint = AppleBlue, modifier = Modifier.size(13.dp))
                    Text(
                        if (state.showStackPeek) "Voltar" else "Pilha (${state.allActivities.size})",
                        color = AppleBlue,
                        fontSize = 11.sp
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                activity.contentIntent?.let { intent ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1F1F24))
                            .clickable {
                                runCatching { intent.send() }
                                IslandStateManager.collapse()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Text("Abrir", color = Color.White, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1F1F24))
                        .clickable { IslandStateManager.dismissCurrent() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Close, null, tint = Color(0xFFA1A1AA), modifier = Modifier.size(13.dp))
                    Text("Fechar", color = Color(0xFFA1A1AA), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun StackPeekList(items: List<IslandActivity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.take(4).forEach { act ->
            val (title, subtitle, rightValue, badgeColor) = when (act) {
                is IslandActivity.MediaActivity -> listOf(act.title, act.artist, if (act.isPlaying) "▶" else "❚❚", AppleBlue)
                is IslandActivity.CallActivity -> listOf(act.callerName, act.statusText, "Em chamada", AppleGreen)
                is IslandActivity.ScreenshotActivity -> listOf("Captura de tela", "Pronta", "Print", AppleBlue)
                is IslandActivity.ScreenRecordingActivity -> listOf("Gravação de tela", "Ativa", "● REC", AppleRed)
                is IslandActivity.VoiceRecordActivity -> listOf("Gravador de Voz", act.appName, "Gravando", AppleRed)
                is IslandActivity.TimerActivity -> listOf(act.label, if (act.isStopwatch) "Cronômetro" else "Timer", if (act.isPaused) "Pausado" else "Ativo", AppleOrange)
                is IslandActivity.NavigationActivity -> listOf(act.instruction, act.appName, act.distanceOrEta, AppleGreen)
                is IslandActivity.CalendarActivity -> listOf(act.title, act.location.ifBlank { "Agenda" }, "Em breve", ApplePurple)
                is IslandActivity.TorchActivity -> listOf("Lanterna", "Brilho ${act.strengthLevel}/${act.maxStrengthLevel}", "Ativa", AppleOrange)
                is IslandActivity.SportsActivity -> listOf("${act.teamA} × ${act.teamB}", act.statusText, "${act.scoreA}×${act.scoreB}", AppleBlue)
                is IslandActivity.HealthActivity -> listOf(act.title, act.metricsText, "Treino", AppleGreen)
                is IslandActivity.LiveUpdateActivity -> listOf(act.title, act.subtitle, act.etaText.ifBlank { "${act.progress}%" }, AppleOrange)
                is IslandActivity.NotificationBanner -> listOf(act.title, act.text, act.appName, AppleGreen)
                is IslandActivity.TransientAlert -> listOf(act.title, act.subtitle, act.levelPercent?.let { "$it%" } ?: "", alertColor(act.type))
                is IslandActivity.GlanceActivity -> listOf("Glance", "Resumo", "${act.batteryPercent}%", AppleBlue)
                is IslandActivity.SystemStatsActivity -> listOf("Sistema", "RAM ${act.freeRamMb}MB", "↓${act.downKbps}K", AppleBlue)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141418))
                    .clickable { IslandStateManager.focusActivity(act.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val color = badgeColor as Color
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    when (act) {
                        is IslandActivity.MediaActivity -> AlbumArtThumb(act.albumArt, 34.dp, corner = 10.dp)
                        is IslandActivity.TimerActivity -> Icon(Icons.Rounded.Timer, null, tint = color, modifier = Modifier.size(18.dp))
                        is IslandActivity.TorchActivity -> Icon(Icons.Rounded.FlashlightOn, null, tint = color, modifier = Modifier.size(18.dp))
                        is IslandActivity.LiveUpdateActivity -> Icon(Icons.Rounded.DirectionsBike, null, tint = color, modifier = Modifier.size(18.dp))
                        is IslandActivity.CalendarActivity -> Icon(Icons.Rounded.CalendarToday, null, tint = color, modifier = Modifier.size(18.dp))
                        is IslandActivity.NavigationActivity -> Icon(Icons.Rounded.Navigation, null, tint = color, modifier = Modifier.size(18.dp))
                        is IslandActivity.TransientAlert -> AlertIcon(act.type, 18.dp, act.bluetoothKind)
                        else -> Icon(Icons.Rounded.Notifications, null, tint = color, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title as String, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if ((subtitle as String).isNotBlank()) {
                        Text(subtitle, color = Color(0xFF8E8E93), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val rightStr = rightValue as String
                if (rightStr.isNotBlank()) {
                    Text(rightStr, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ExpandedMedia(media: IslandActivity.MediaActivity) {
    var volSlider by remember(media.volumePercent) { mutableStateOf(media.volumePercent.toFloat()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtThumb(media.albumArt, 52.dp, corner = 12.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(media.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, color = Color(0xFFA1A1AA), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Headphones, null, tint = AppleBlue, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(media.audioOutputName, color = AppleBlue, fontSize = 11.sp, maxLines = 1)
                }
            }
            AudioWaveform(isPlaying = media.isPlaying)
        }

        if (media.durationMs > 0L) {
            val progress = (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = Color.White,
                trackColor = Color(0xFF2C2C32)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { IslandStateManager.mediaActionHandler?.previous() }) {
                Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = { IslandStateManager.mediaActionHandler?.playPause() }) {
                Icon(if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = { IslandStateManager.mediaActionHandler?.next() }) {
                Icon(Icons.Rounded.SkipNext, "Próxima", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color(0xFFA1A1AA), modifier = Modifier.size(16.dp))
            Slider(
                value = volSlider,
                onValueChange = {
                    volSlider = it
                    IslandStateManager.mediaActionHandler?.setVolume(it.toInt())
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
    }
}

@Composable
private fun ExpandedCall(call: IslandActivity.CallActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconThumbOrFallback(call.icon, Icons.Rounded.Call, AppleGreen, 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(call.callerName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(call.statusText, color = Color(0xFFA1A1AA), fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    LiveChronometerText(call.startTimeMs, isCountDown = false, color = AppleGreen)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            call.answerIntent?.let { intent ->
                IconButton(onClick = { runCatching { intent.send() } }, modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleGreen)) {
                    Icon(Icons.Rounded.Call, "Atender", tint = Color.White)
                }
            }
            call.hangupIntent?.let { intent ->
                IconButton(onClick = { runCatching { intent.send() } }, modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleRed)) {
                    Icon(Icons.Rounded.CallEnd, "Desligar", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ExpandedScreenRecording(rec: IslandActivity.ScreenRecordingActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleRed.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.FiberManualRecord, null, tint = AppleRed, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Gravando tela", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Galaxy S26+", color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
        }
        LiveChronometerText(rec.startTimeMs, isCountDown = false, color = AppleRed, fontSizeSp = 18)
    }
}

@Composable
private fun ExpandedTimer(timer: IslandActivity.TimerActivity) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Timer, null, tint = AppleOrange, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(timer.label, color = Color(0xFFA1A1AA), fontSize = 12.sp)
                    if (timer.isPaused) {
                        Text(formatDurationMs(timer.pausedElapsedMs), color = AppleOrange, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        LiveChronometerText(timer.baseTimeMs, isCountDown = timer.isCountDown, color = AppleOrange, fontSizeSp = 22)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (timer.isLocal) {
                    if (timer.isCountDown) {
                        IconButton(onClick = { TimerManager.addMinute(timer.id) }, modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF2C2C32))) {
                            Icon(Icons.Rounded.Add, "Mais 1 minuto", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (timer.isStopwatch) {
                        IconButton(onClick = { TimerManager.addLap(timer.id) }, modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF2C2C32))) {
                            Icon(Icons.Rounded.Flag, "Volta", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { TimerManager.togglePause(timer.id) }, modifier = Modifier.size(38.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.25f))) {
                        Icon(if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, "Pausar", tint = AppleOrange)
                    }
                    IconButton(onClick = { TimerManager.cancel(timer.id) }, modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF2C2C32))) {
                        Icon(Icons.Rounded.Close, "Cancelar", tint = Color.White)
                    }
                } else {
                    timer.toggleIntent?.let { intent ->
                        IconButton(onClick = { runCatching { intent.send() } }, modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.25f))) {
                            Icon(Icons.Rounded.Pause, "Pausar", tint = AppleOrange)
                        }
                    }
                    timer.cancelIntent?.let { intent ->
                        IconButton(onClick = { runCatching { intent.send() } }, modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF2C2C32))) {
                            Icon(Icons.Rounded.Close, "Cancelar", tint = Color.White)
                        }
                    }
                }
            }
        }

        if (timer.laps.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                timer.laps.forEachIndexed { idx, lapMs ->
                    Text(
                        text = "#${timer.laps.size - idx} ${formatDurationMs(lapMs)}",
                        color = Color(0xFFD4D4D8),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F1F24))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedScreenshot(shot: IslandActivity.ScreenshotActivity) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            AlbumArtThumb(shot.thumbnail, 48.dp, corner = 10.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Captura de tela", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Salva na galeria", color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = {
                    val uri = Uri.parse(shot.uriString)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    IslandStateManager.dismissCurrent()
                },
                modifier = Modifier.size(38.dp).clip(CircleShape).background(AppleBlue.copy(alpha = 0.22f))
            ) {
                Icon(Icons.Rounded.Share, "Compartilhar", tint = AppleBlue, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(shot.uriString), "image/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(viewIntent) }
                    IslandStateManager.dismissCurrent()
                },
                modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF232328))
            ) {
                Icon(Icons.Rounded.OpenInNew, "Abrir", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ExpandedVoiceRecord(voice: IslandActivity.VoiceRecordActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(AppleRed.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Mic, null, tint = AppleRed, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Gravador de Voz", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(voice.appName, color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
        }
        LiveChronometerText(voice.startTimeMs, isCountDown = false, color = AppleRed, fontSizeSp = 18)
    }
}

@Composable
private fun ExpandedSports(sports: IslandActivity.SportsActivity) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sports.league, color = AppleBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(sports.statusText, color = Color(0xFFA1A1AA), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sports.teamA, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${sports.scoreA}  ×  ${sports.scoreB}",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Text(
                sports.teamB,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End
            )
        }
    }
}

@Composable
private fun ExpandedHealth(health: IslandActivity.HealthActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(AppleGreen.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DirectionsRun, null, tint = AppleGreen, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(health.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (health.metricsText.isNotBlank()) {
                    Text(health.metricsText, color = Color(0xFFA1A1AA), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        LiveChronometerText(health.startTimeMs, isCountDown = false, color = AppleGreen, fontSizeSp = 17)
    }
}

@Composable
private fun ExpandedSystemStats(stats: IslandActivity.SystemStatsActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Download", color = Color(0xFF8E8E93), fontSize = 11.sp)
            Text("${stats.downKbps} KB/s", color = AppleGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Column {
            Text("Upload", color = Color(0xFF8E8E93), fontSize = 11.sp)
            Text("${stats.upKbps} KB/s", color = AppleBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Column {
            Text("RAM livre", color = Color(0xFF8E8E93), fontSize = 11.sp)
            Text("${stats.freeRamMb} MB", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        stats.tempC?.let { t ->
            Column(horizontalAlignment = Alignment.End) {
                Text("Bat.", color = Color(0xFF8E8E93), fontSize = 11.sp)
                Text("%.1f°C".format(t), color = AppleOrange, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ExpandedNavigation(nav: IslandActivity.NavigationActivity) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(AppleGreen.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            IconThumbOrFallback(nav.icon, Icons.Rounded.Navigation, AppleGreen, 26.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(nav.appName, color = AppleGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(nav.instruction, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (nav.distanceOrEta.isNotBlank()) {
                Text(nav.distanceOrEta, color = Color(0xFFA1A1AA), fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ExpandedCalendar(cal: IslandActivity.CalendarActivity) {
    val context = LocalContext.current
    val timeStr = remember(cal.beginMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(cal.beginMs))
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(ApplePurple.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CalendarToday, null, tint = ApplePurple, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Próximo compromisso • $timeStr", color = ApplePurple, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(cal.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (cal.location.isNotBlank()) {
                    Text(cal.location, color = Color(0xFFA1A1AA), fontSize = 12.sp, maxLines = 1)
                }
            }
            LiveChronometerText(cal.beginMs, isCountDown = true, color = ApplePurple, fontSizeSp = 16)
        }

        // Botão "Entrar" quando o evento tem link de Meet, Zoom, Teams ou Webex.
        val joinUrl = cal.joinUrl
        if (joinUrl != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppleGreen.copy(alpha = 0.22f))
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(joinUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.VideoCall, null, tint = AppleGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Entrar no ${cal.joinLabel ?: "link"}", color = AppleGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ExpandedTorch(torch: IslandActivity.TorchActivity) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Lanterna", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                val sub = if (torch.supportsStrength) {
                    "Brilho ${torch.strengthLevel} de ${torch.maxStrengthLevel}"
                } else {
                    "Ligada • Galaxy S26+"
                }
                Text(sub, color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val steps = torch.maxStrengthLevel.coerceIn(1, 5)
                for (lvl in 1..steps) {
                    val active = lvl <= torch.strengthLevel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFFFFD670) else Color(0xFF2C2C32))
                            .clickable(enabled = torch.supportsStrength) {
                                IslandStateManager.torchStrengthHandler?.invoke(torch.cameraId, lvl)
                            }
                    )
                }
            }
            Text(
                text = "Desligar",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF232328))
                    .clickable { IslandStateManager.torchOffHandler?.invoke(torch.cameraId) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ExpandedLiveUpdate(live: IslandActivity.LiveUpdateActivity) {
    val pct = if (live.maxProgress > 0) (live.progress.toFloat() / live.maxProgress.toFloat()).coerceIn(0f, 1f) else 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                IconThumbOrFallback(live.icon, Icons.Rounded.DirectionsBike, AppleOrange, 24.dp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(live.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (live.subtitle.isNotBlank()) {
                    Text(live.subtitle, color = Color(0xFFA1A1AA), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val rightTxt = live.etaText.ifBlank { if (live.maxProgress > 0) "${(pct * 100).toInt()}%" else "" }
            if (rightTxt.isNotBlank()) {
                Text(rightTxt, color = AppleOrange, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Barra de progresso em dois tons (laranja concluído + verde restante) com ícone flutuante
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            val totalW = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(AppleGreen.copy(alpha = 0.8f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(AppleOrange)
            )
            val badgeOffset = ((totalW - 22.dp) * pct).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .offset(x = badgeOffset, y = (-8).dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF3A2212))
                    .border(1.dp, AppleOrange, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DirectionsBike, null, tint = AppleOrange, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun ExpandedNotification(
    notif: IslandActivity.NotificationBanner,
    onRequestKeyboardFocus: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var showReplyBox by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }

    fun sendQuickReply(text: String) {
        val action = notif.replyAction ?: return
        val replyIntent = Intent()
        val bundle = Bundle().apply {
            putCharSequence(action.remoteInput.resultKey, text)
        }
        RemoteInput.addResultsToIntent(arrayOf(action.remoteInput), replyIntent, bundle)
        runCatching { action.pendingIntent.send(context, 0, replyIntent) }
        onRequestKeyboardFocus(false)
        IslandStateManager.dismissCurrent()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!showReplyBox) {
            Row(verticalAlignment = Alignment.Top) {
                if (notif.participants.size >= 2) {
                    StackedAvatars(notif.participants)
                } else {
                    IconThumbOrFallback(notif.icon, Icons.Rounded.Notifications, AppleGreen, 38.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(notif.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                        val meta = if (notif.participants.size >= 2) "${notif.appName} • ${notif.participants.size} pessoas" else notif.appName
                        Text(meta, color = Color(0xFF8E8E93), fontSize = 11.sp)
                    }
                    if (notif.messages.isNotEmpty()) {
                        notif.messages.forEach { line ->
                            Text(line, color = Color(0xFFD4D4D8), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else if (notif.text.isNotBlank()) {
                        Text(notif.text, color = Color(0xFFD4D4D8), fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (notif.replyAction != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF153824))
                        .clickable {
                            showReplyBox = true
                            onRequestKeyboardFocus(true)
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, null, tint = Color(0xFFD4F5DF), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(notif.replyAction.label, color = Color(0xFFD4F5DF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            val suggestions = notif.quickReplies.ifEmpty { listOf("A caminho", "Tudo certo", "Te ligo já") }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.take(3).forEach { chip ->
                    Text(
                        text = chip,
                        color = Color(0xFFD4F5DF),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF153824))
                            .clickable { sendQuickReply(chip) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = { Text("Responder...", fontSize = 13.sp, color = Color.Gray) },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF1A1A20),
                        unfocusedContainerColor = Color(0xFF1A1A20),
                        focusedBorderColor = AppleGreen,
                        unfocusedBorderColor = IslandBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(AppleGreen)
                        .clickable {
                            if (replyText.isNotBlank()) sendQuickReply(replyText)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowUpward, "Enviar", tint = Color.Black, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun StackedAvatars(names: List<String>) {
    val palette = listOf(AppleGreen, AppleBlue, ApplePurple)
    Box(modifier = Modifier.width(46.dp).height(42.dp)) {
        names.take(3).forEachIndexed { idx, name ->
            val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            Box(
                modifier = Modifier
                    .offset(x = (idx * 9).dp, y = (idx * 3).dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette[idx % palette.size].copy(alpha = 0.85f))
                    .border(1.5.dp, IslandBlack, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initial, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExpandedAlert(alert: IslandActivity.TransientAlert) {
    val accent = alertColor(alert.type)
    if (alert.type == IslandActivity.TransientAlert.AlertType.CHARGING && alert.levelPercent != null) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("${alert.levelPercent}%", color = AppleGreen, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("Carregando", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                BatteryVisualIcon(percent = alert.levelPercent)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Fonte", color = Color(0xFF8E8E93), fontSize = 11.sp)
                    Text(alert.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Potência", color = Color(0xFF8E8E93), fontSize = 11.sp)
                    val rightLabel = alert.watts?.let { "%.1f W".format(it) }
                        ?: alert.timeToFullMin?.let { "~${it} min" }
                        ?: "Ativa"
                    Text(rightLabel, color = AppleGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            ChargingPowerGraph(
                samples = alert.powerHistory.ifEmpty {
                    listOfNotNull(alert.watts).let { if (it.isEmpty()) listOf(12f, 18f, 22f, 20f, 19f) else listOf(it[0] * 0.6f, it[0] * 0.9f, it[0], it[0] * 0.95f) }
                },
                accent = AppleGreen
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AlertIcon(alert.type, 28.dp, alert.bluetoothKind)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(alert.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (alert.subtitle.isNotBlank()) {
                        Text(alert.subtitle, color = accent, fontSize = 12.sp)
                    }
                }
            }
            alert.levelPercent?.let {
                Text("$it%", color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        alert.levelPercent?.let { pct ->
            LinearProgressIndicator(
                progress = { (pct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = accent,
                trackColor = Color(0xFF2C2C32)
            )
        }
    }
}

@Composable
private fun BatteryVisualIcon(percent: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(2.dp, Color(0xFF9CA3AF), RoundedCornerShape(8.dp))
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent / 100f).coerceIn(0.08f, 1f))
                    .height(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(AppleGreen)
            )
            Icon(
                Icons.Rounded.Bolt,
                null,
                tint = IslandBlack,
                modifier = Modifier.size(18.dp).align(Alignment.Center)
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF9CA3AF))
        )
    }
}

@Composable
private fun ChargingPowerGraph(samples: List<Float>, accent: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val pts = if (samples.size >= 2) samples else listOf(10f, 18f, 16f)
        val maxVal = (pts.maxOrNull() ?: 25f).coerceAtLeast(1f)
        val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()
        pts.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v / maxVal) * (size.height - 6f)) - 3f
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = accent,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        val lastY = size.height - ((pts.last() / maxVal) * (size.height - 6f)) - 3f
        drawCircle(color = accent, radius = 5f, center = Offset(size.width - 3f, lastY))
    }
}

@Composable
private fun ExpandedGlance(glance: IslandActivity.GlanceActivity) {
    val nowTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, dd MMM", Locale("pt", "BR")).format(Date()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(nowTime, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(dateStr, color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (glance.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    null,
                    tint = AppleGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("${glance.batteryPercent}%", color = AppleGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (glance.nextEventTitle != null) {
            val evTime = glance.nextEventBeginMs?.let {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
            }.orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ApplePurple.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CalendarToday, null, tint = ApplePurple, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("$evTime • ${glance.nextEventTitle}", color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AlbumArtThumb(bitmap: Bitmap?, size: Dp, corner: Dp = 6.dp) {
    if (bitmap != null) {
        Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(RoundedCornerShape(corner)))
    } else {
        Box(modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(Color(0xFF27272A)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Headphones, null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
        }
    }
}

@Composable
private fun IconThumbOrFallback(
    bitmap: Bitmap?,
    fallback: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    size: Dp
) {
    if (bitmap != null) {
        Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(size).clip(CircleShape))
    } else {
        Icon(fallback, null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun AlertIcon(type: IslandActivity.TransientAlert.AlertType, size: Dp, bluetoothKind: BluetoothKind? = null) {
    val (icon, color) = when (type) {
        IslandActivity.TransientAlert.AlertType.CHARGING -> Icons.Rounded.BatteryChargingFull to AppleGreen
        IslandActivity.TransientAlert.AlertType.FULL_BATTERY -> Icons.Rounded.BatteryFull to AppleGreen
        IslandActivity.TransientAlert.AlertType.LOW_BATTERY -> Icons.Rounded.BatteryAlert to AppleRed
        IslandActivity.TransientAlert.AlertType.POWER_SAVING -> Icons.Rounded.BatterySaver to AppleOrange
        IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED -> when (bluetoothKind) {
            BluetoothKind.EARBUDS, BluetoothKind.HEADPHONES -> Icons.Rounded.Headphones
            BluetoothKind.SPEAKER -> Icons.Rounded.Speaker
            BluetoothKind.WATCH -> Icons.Rounded.Watch
            BluetoothKind.CAR -> Icons.Rounded.DirectionsCar
            BluetoothKind.OTHER, null -> Icons.Rounded.BluetoothConnected
        } to AppleBlue
        IslandActivity.TransientAlert.AlertType.RINGER_SILENT -> Icons.AutoMirrored.Rounded.VolumeOff to AppleRed
        IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE -> Icons.Rounded.Vibration to AppleOrange
        IslandActivity.TransientAlert.AlertType.RINGER_NORMAL -> Icons.AutoMirrored.Rounded.VolumeUp to AppleGreen
        IslandActivity.TransientAlert.AlertType.DND_ON -> Icons.Rounded.DoNotDisturbOn to ApplePurple
        IslandActivity.TransientAlert.AlertType.DND_OFF -> Icons.Rounded.DoNotDisturbOff to AppleGreen
        IslandActivity.TransientAlert.AlertType.SCREENSHOT -> Icons.Rounded.PhotoCamera to AppleBlue
        IslandActivity.TransientAlert.AlertType.TIMER_DONE -> Icons.Rounded.AlarmOn to AppleOrange
        IslandActivity.TransientAlert.AlertType.TASK_DONE -> Icons.Rounded.CheckCircle to AppleGreen
        IslandActivity.TransientAlert.AlertType.HEADSET_CONNECTED -> Icons.Rounded.Headset to AppleBlue
        IslandActivity.TransientAlert.AlertType.HEADSET_DISCONNECTED -> Icons.Rounded.HeadsetOff to Color(0xFFA1A1AA)
    }
    // Conclusões (download, timer) entram com um "pop" para chamar atenção.
    val pops = type == IslandActivity.TransientAlert.AlertType.TASK_DONE ||
        type == IslandActivity.TransientAlert.AlertType.TIMER_DONE
    val scale = remember(type) { Animatable(if (pops) 0.4f else 1f) }
    LaunchedEffect(type) {
        if (pops) scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }
    Icon(
        icon,
        null,
        tint = color,
        modifier = Modifier
            .size(size)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
    )
}

private fun alertColor(type: IslandActivity.TransientAlert.AlertType): Color = when (type) {
    IslandActivity.TransientAlert.AlertType.CHARGING,
    IslandActivity.TransientAlert.AlertType.FULL_BATTERY,
    IslandActivity.TransientAlert.AlertType.RINGER_NORMAL,
    IslandActivity.TransientAlert.AlertType.DND_OFF,
    IslandActivity.TransientAlert.AlertType.TASK_DONE -> AppleGreen
    IslandActivity.TransientAlert.AlertType.TIMER_DONE -> AppleOrange
    IslandActivity.TransientAlert.AlertType.HEADSET_CONNECTED -> AppleBlue
    IslandActivity.TransientAlert.AlertType.HEADSET_DISCONNECTED -> Color(0xFFA1A1AA)
    IslandActivity.TransientAlert.AlertType.LOW_BATTERY,
    IslandActivity.TransientAlert.AlertType.RINGER_SILENT -> AppleRed
    IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED,
    IslandActivity.TransientAlert.AlertType.SCREENSHOT -> AppleBlue
    IslandActivity.TransientAlert.AlertType.DND_ON -> ApplePurple
    IslandActivity.TransientAlert.AlertType.POWER_SAVING,
    IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE -> AppleOrange
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}

@Composable
private fun AudioWaveform(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val bar1 by transition.animateFloat(initialValue = 0.3f, targetValue = 1.0f, animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(initialValue = 0.9f, targetValue = 0.25f, animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(initialValue = 0.4f, targetValue = 0.95f, animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "b3")

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(14.dp)) {
        listOf(bar1, bar2, bar3).forEach { factor ->
            val h = if (isPlaying) (14f * factor).dp else 4.dp
            Box(modifier = Modifier.width(3.dp).height(h).clip(CircleShape).background(AppleGreen))
        }
    }
}

@Composable
private fun LiveChronometerText(
    baseTimeMs: Long,
    isCountDown: Boolean,
    color: Color,
    fontSizeSp: Int = 11
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(baseTimeMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val diffSec = if (isCountDown) ((baseTimeMs - nowMs).coerceAtLeast(0L) / 1000L) else ((nowMs - baseTimeMs).coerceAtLeast(0L) / 1000L)
    val min = diffSec / 60
    val sec = diffSec % 60
    Text(text = "%02d:%02d".format(min, sec), color = color, fontSize = fontSizeSp.sp, fontWeight = FontWeight.SemiBold)
}
