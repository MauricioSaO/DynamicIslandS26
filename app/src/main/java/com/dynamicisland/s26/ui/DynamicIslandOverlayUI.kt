package com.dynamicisland.s26.ui

import android.app.RemoteInput
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynamicisland.s26.model.IdleStyle
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.model.IslandTheme
import com.dynamicisland.s26.model.IslandUiState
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

    val cornerRadius by animateDpAsState(
        targetValue = if (state.mode == IslandMode.EXPANDED) 32.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "cornerRadius"
    )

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
        primary is IslandActivity.NavigationActivity -> Brush.linearGradient(listOf(AppleGreen.copy(0.65f), AppleGreen.copy(0.65f)))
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(visible = isSplit) {
                Spacer(modifier = Modifier.width(minPillHeightDp + 8.dp))
            }

            // PÍLULA PRINCIPAL
            Box(
                modifier = Modifier
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.68f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(pillBackground)
                    .border(1.2.dp, borderBrush, RoundedCornerShape(cornerRadius))
                    .pointerInput(state.mode, primary?.id, isSplit) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                            onDragEnd = {
                                if (abs(totalDrag) > 65f && primary != null) {
                                    if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    IslandStateManager.swipeHorizontal()
                                }
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = {
                            if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (primary == null) {
                                IslandStateManager.triggerGlance()
                            } else {
                                IslandStateManager.toggleExpanded()
                            }
                        },
                        onLongClick = {
                            if (cal.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (primary == null) {
                                IslandStateManager.triggerGlance()
                            } else {
                                primary.contentIntent?.let { runCatching { it.send() } }
                                    ?: IslandStateManager.toggleStackPeek()
                            }
                        }
                    )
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

            // BOLINHA LATERAL (MODO SPLIT)
            AnimatedVisibility(
                visible = isSplit,
                enter = scaleIn(spring(dampingRatio = 0.7f)) + fadeIn(),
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
        is IslandActivity.NotificationBanner -> 80.dp
        is IslandActivity.TransientAlert -> 68.dp
        else -> 62.dp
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
                    is IslandActivity.ScreenRecordingActivity -> Icon(Icons.Rounded.FiberManualRecord, null, tint = AppleRed, modifier = Modifier.size(16.dp))
                    is IslandActivity.TimerActivity -> Icon(Icons.Rounded.Timer, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
                    is IslandActivity.NavigationActivity -> IconThumbOrFallback(activity.icon, Icons.Rounded.Navigation, AppleGreen, 18.dp)
                    is IslandActivity.CalendarActivity -> Icon(Icons.Rounded.CalendarToday, null, tint = ApplePurple, modifier = Modifier.size(16.dp))
                    is IslandActivity.TorchActivity -> Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(18.dp))
                    is IslandActivity.LiveUpdateActivity -> IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, AppleBlue, 18.dp)
                    is IslandActivity.NotificationBanner -> IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, Color.White, 18.dp)
                    is IslandActivity.TransientAlert -> AlertIcon(activity.type, 18.dp)
                    is IslandActivity.GlanceActivity -> Icon(Icons.Rounded.Schedule, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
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
                    is IslandActivity.ScreenRecordingActivity -> LiveChronometerText(activity.startTimeMs, isCountDown = false, color = AppleRed)
                    is IslandActivity.TimerActivity -> LiveChronometerText(activity.baseTimeMs, isCountDown = activity.isCountDown, color = AppleOrange)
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
                    is IslandActivity.LiveUpdateActivity -> {
                        val pct = if (activity.maxProgress > 0) "${(activity.progress * 100) / activity.maxProgress}%" else "•"
                        Text(pct, color = AppleBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
        is IslandActivity.TimerActivity -> Icon(Icons.Rounded.Timer, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
        is IslandActivity.NavigationActivity -> Icon(Icons.Rounded.Navigation, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
        is IslandActivity.CalendarActivity -> Icon(Icons.Rounded.CalendarToday, null, tint = ApplePurple, modifier = Modifier.size(16.dp))
        is IslandActivity.TorchActivity -> Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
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
                is IslandActivity.ScreenRecordingActivity -> ExpandedScreenRecording(activity)
                is IslandActivity.TimerActivity -> ExpandedTimer(activity)
                is IslandActivity.NavigationActivity -> ExpandedNavigation(activity)
                is IslandActivity.CalendarActivity -> ExpandedCalendar(activity)
                is IslandActivity.TorchActivity -> ExpandedTorch(activity)
                is IslandActivity.LiveUpdateActivity -> ExpandedLiveUpdate(activity)
                is IslandActivity.NotificationBanner -> ExpandedNotification(activity, onRequestKeyboardFocus)
                is IslandActivity.TransientAlert -> ExpandedAlert(activity)
                is IslandActivity.GlanceActivity -> ExpandedGlance(activity)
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Atividades ativas", color = Color(0xFFA1A1AA), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        items.take(4).forEach { act ->
            val label = when (act) {
                is IslandActivity.MediaActivity -> "${act.title} • ${act.artist}"
                is IslandActivity.CallActivity -> "Chamada: ${act.callerName}"
                is IslandActivity.ScreenRecordingActivity -> "Gravação de tela"
                is IslandActivity.TimerActivity -> act.label
                is IslandActivity.NavigationActivity -> "${act.appName}: ${act.instruction}"
                is IslandActivity.CalendarActivity -> "Agenda: ${act.title}"
                is IslandActivity.TorchActivity -> "Lanterna ligada"
                is IslandActivity.LiveUpdateActivity -> "${act.appName}: ${act.title}"
                is IslandActivity.NotificationBanner -> "${act.appName}: ${act.title}"
                is IslandActivity.TransientAlert -> act.title
                is IslandActivity.GlanceActivity -> "Glance (${act.batteryPercent}%)"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF18181D))
                    .clickable { IslandStateManager.focusActivity(act.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Rounded.Close,
                    "Dispensar",
                    tint = Color(0xFF71717A),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { IslandStateManager.removeActivity(act.id) }
                )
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
                LiveChronometerText(timer.baseTimeMs, isCountDown = timer.isCountDown, color = AppleOrange, fontSizeSp = 22)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    val timeStr = remember(cal.beginMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(cal.beginMs))
    }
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
}

@Composable
private fun ExpandedTorch(torch: IslandActivity.TorchActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Lanterna ligada", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Galaxy S26+", color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
        }
        Text(
            text = "Desligar",
            color = Color.Black,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(AppleOrange)
                .clickable { IslandStateManager.torchOffHandler?.invoke(torch.cameraId) }
                .padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ExpandedLiveUpdate(live: IslandActivity.LiveUpdateActivity) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconThumbOrFallback(live.icon, Icons.Rounded.Notifications, AppleBlue, 36.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(live.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (live.subtitle.isNotBlank()) {
                    Text(live.subtitle, color = Color(0xFFA1A1AA), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (live.isIndeterminate) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = AppleBlue, trackColor = Color(0xFF2C2C32))
        } else if (live.maxProgress > 0) {
            val pct = (live.progress.toFloat() / live.maxProgress.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = AppleBlue, trackColor = Color(0xFF2C2C32))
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconThumbOrFallback(notif.icon, Icons.Rounded.Notifications, Color.White, 38.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(notif.appName, color = Color(0xFF8E8E93), fontSize = 11.sp)
                Text(notif.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (notif.text.isNotBlank()) {
                    Text(notif.text, color = Color(0xFFD4D4D8), fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (notif.replyAction != null) {
            if (!showReplyBox) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        text = notif.replyAction.label,
                        color = AppleBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppleBlue.copy(alpha = 0.16f))
                            .clickable {
                                showReplyBox = true
                                onRequestKeyboardFocus(true)
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Responder...", fontSize = 13.sp, color = Color.Gray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = AppleBlue,
                            unfocusedBorderColor = IslandBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (replyText.isNotBlank()) {
                            val replyIntent = Intent()
                            val bundle = Bundle().apply {
                                putCharSequence(notif.replyAction.remoteInput.resultKey, replyText)
                            }
                            RemoteInput.addResultsToIntent(arrayOf(notif.replyAction.remoteInput), replyIntent, bundle)
                            runCatching { notif.replyAction.pendingIntent.send(context, 0, replyIntent) }
                            onRequestKeyboardFocus(false)
                            IslandStateManager.dismissCurrent()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Enviar", tint = AppleBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedAlert(alert: IslandActivity.TransientAlert) {
    val accent = alertColor(alert.type)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AlertIcon(alert.type, 28.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(alert.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    val extra = buildList {
                        alert.watts?.let { add("%.1f W".format(it)) }
                        alert.temperatureC?.let { add("%.1f°C".format(it)) }
                        alert.timeToFullMin?.let { add("~${it}min p/ 100%") }
                    }.joinToString(" • ")
                    val sub = extra.ifBlank { alert.subtitle }
                    if (sub.isNotBlank()) {
                        Text(sub, color = accent, fontSize = 12.sp)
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
private fun AlertIcon(type: IslandActivity.TransientAlert.AlertType, size: Dp) {
    val (icon, color) = when (type) {
        IslandActivity.TransientAlert.AlertType.CHARGING -> Icons.Rounded.BatteryChargingFull to AppleGreen
        IslandActivity.TransientAlert.AlertType.FULL_BATTERY -> Icons.Rounded.BatteryFull to AppleGreen
        IslandActivity.TransientAlert.AlertType.LOW_BATTERY -> Icons.Rounded.BatteryAlert to AppleRed
        IslandActivity.TransientAlert.AlertType.POWER_SAVING -> Icons.Rounded.BatterySaver to AppleOrange
        IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED -> Icons.Rounded.BluetoothConnected to AppleBlue
        IslandActivity.TransientAlert.AlertType.RINGER_SILENT -> Icons.AutoMirrored.Rounded.VolumeOff to AppleRed
        IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE -> Icons.Rounded.Vibration to AppleOrange
        IslandActivity.TransientAlert.AlertType.RINGER_NORMAL -> Icons.AutoMirrored.Rounded.VolumeUp to AppleGreen
        IslandActivity.TransientAlert.AlertType.SCREENSHOT -> Icons.Rounded.PhotoCamera to AppleBlue
    }
    Icon(icon, null, tint = color, modifier = Modifier.size(size))
}

private fun alertColor(type: IslandActivity.TransientAlert.AlertType): Color = when (type) {
    IslandActivity.TransientAlert.AlertType.CHARGING,
    IslandActivity.TransientAlert.AlertType.FULL_BATTERY,
    IslandActivity.TransientAlert.AlertType.RINGER_NORMAL -> AppleGreen
    IslandActivity.TransientAlert.AlertType.LOW_BATTERY,
    IslandActivity.TransientAlert.AlertType.RINGER_SILENT -> AppleRed
    IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED,
    IslandActivity.TransientAlert.AlertType.SCREENSHOT -> AppleBlue
    IslandActivity.TransientAlert.AlertType.POWER_SAVING,
    IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE -> AppleOrange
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
