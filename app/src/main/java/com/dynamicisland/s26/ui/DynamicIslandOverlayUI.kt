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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandMode
import com.dynamicisland.s26.model.IslandTheme
import com.dynamicisland.s26.model.IslandUiState
import com.dynamicisland.s26.state.IslandStateManager
import kotlinx.coroutines.delay
import kotlin.math.abs

private val IslandBlack = Color(0xFF000000)
private val IslandBorder = Color(0xFF222228)
private val AppleGreen = Color(0xFF30D158)
private val AppleOrange = Color(0xFFFF9F0A)
private val AppleRed = Color(0xFFFF453A)
private val AppleBlue = Color(0xFF0A84FF)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandOverlay(
    state: IslandUiState,
    onRequestKeyboardFocus: (Boolean) -> Unit
) {
    if (state.isFullscreen) return
    val primary = state.primary ?: return

    val context = LocalContext.current
    val density = LocalDensity.current
    val cal = state.calibration
    val baseTopDp: Dp = with(density) { (state.cutout.topY.coerceAtLeast(10)).toDp() }
    val topOffsetDp: Dp = (baseTopDp + cal.offsetYDp.dp).coerceAtLeast(0.dp)
    val minPillHeightDp: Dp = cal.pillHeightDp.dp.coerceIn(28.dp, 46.dp)
    val cameraDeadZoneDp: Dp = cal.deadZoneDp.dp.coerceIn(28.dp, 56.dp)

    val cornerRadius by animateDpAsState(
        targetValue = if (state.mode == IslandMode.EXPANDED) 32.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "cornerRadius"
    )

    // Garante que o foco do teclado volte ao normal ao sair do modo expandido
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
    }
    val activeBorderColor = when {
        primary is IslandActivity.TorchActivity -> AppleOrange.copy(alpha = 0.6f)
        primary is IslandActivity.CallActivity -> AppleGreen.copy(alpha = 0.6f)
        primary is IslandActivity.NavigationActivity -> AppleGreen.copy(alpha = 0.6f)
        primary is IslandActivity.TransientAlert -> alertColor(primary.type).copy(alpha = 0.6f)
        cal.theme == IslandTheme.GLASS -> Color.White.copy(alpha = 0.24f)
        cal.theme == IslandTheme.SAMSUNG -> samsungAccent.copy(alpha = 0.65f)
        else -> IslandBorder
    }

    Box(
        modifier = Modifier
            .padding(top = topOffsetDp)
            .offset(x = cal.offsetXDp.dp)
            .wrapContentCenter(),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Espaçador invisível à esquerda no modo SPLIT para manter a pílula principal centralizada na câmera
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
                    .border(1.2.dp, activeBorderColor, RoundedCornerShape(cornerRadius))
                    .pointerInput(state.mode, primary.id, isSplit) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                            onDragEnd = {
                                if (abs(totalDrag) > 65f) {
                                    IslandStateManager.swipeHorizontal()
                                }
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = {
                            // Estilo One UI 9.5: toque simples expande/recolhe
                            IslandStateManager.toggleExpanded()
                        },
                        onLongClick = {
                            // Segurar abre o aplicativo de origem diretamente
                            primary.contentIntent?.let { runCatching { it.send() } }
                        }
                    )
                    .padding(
                        horizontal = if (state.mode == IslandMode.EXPANDED) 16.dp else 12.dp,
                        vertical = if (state.mode == IslandMode.EXPANDED) 14.dp else 6.dp
                    )
            ) {
                when (state.mode) {
                    IslandMode.EXPANDED -> ExpandedContent(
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

            // BOLINHA LATERAL (MODO SPLIT — 2 ATIVIDADES AO MESMO TEMPO)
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
                                .background(IslandBlack)
                                .border(1.dp, IslandBorder, CircleShape)
                                .clickable { IslandStateManager.swapPrimaryAndSecondary() },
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
private fun Modifier.wrapContentCenter(): Modifier = this

@Composable
private fun PrivacyOnlyPill(camera: Boolean, mic: Boolean, minHeight: Dp) {
    Row(
        modifier = Modifier.height(minHeight - 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Spacer(modifier = Modifier.width(34.dp))
        if (camera) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppleGreen))
        }
        if (mic) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppleOrange))
        }
    }
}

@Composable
private fun CompactContent(
    activity: IslandActivity,
    minHeight: Dp,
    cameraDeadZoneDp: Dp,
    cameraDot: Boolean,
    micDot: Boolean
) {
    // Largura simétrica nos dois lados garante que o furo da câmera fique exatamente no meio
    val sideSlotWidth = when (activity) {
        is IslandActivity.NotificationBanner -> 80.dp
        is IslandActivity.TransientAlert -> 68.dp
        else -> 62.dp
    }

    Row(
        modifier = Modifier.height(minHeight - 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // LADO ESQUERDO (largura fixa = sideSlotWidth)
        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (activity) {
                    is IslandActivity.MediaActivity -> {
                        AlbumArtThumb(activity.albumArt, 22.dp)
                    }
                    is IslandActivity.CallActivity -> {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = AppleGreen, modifier = Modifier.size(16.dp))
                    }
                    is IslandActivity.TimerActivity -> {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = AppleOrange, modifier = Modifier.size(16.dp))
                    }
                    is IslandActivity.LiveUpdateActivity -> {
                        IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, AppleBlue, 18.dp)
                    }
                    is IslandActivity.NotificationBanner -> {
                        IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, Color.White, 18.dp)
                    }
                    is IslandActivity.TransientAlert -> {
                        AlertIcon(activity.type, 18.dp)
                    }
                    is IslandActivity.NavigationActivity -> {
                        IconThumbOrFallback(activity.icon, Icons.Rounded.Navigation, AppleGreen, 18.dp)
                    }
                    is IslandActivity.TorchActivity -> {
                        Icon(Icons.Rounded.FlashlightOn, contentDescription = null, tint = AppleOrange, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // ZONA MORTA CENTRAL (exatamente sobre a câmera frontal)
        Spacer(modifier = Modifier.width(cameraDeadZoneDp))

        // LADO DIREITO (mesma largura = sideSlotWidth)
        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when (activity) {
                    is IslandActivity.MediaActivity -> {
                        AudioWaveform(isPlaying = activity.isPlaying)
                    }
                    is IslandActivity.CallActivity -> {
                        LiveChronometerText(activity.startTimeMs, isCountDown = false, color = AppleGreen)
                    }
                    is IslandActivity.TimerActivity -> {
                        LiveChronometerText(activity.baseTimeMs, isCountDown = activity.isCountDown, color = AppleOrange)
                    }
                    is IslandActivity.LiveUpdateActivity -> {
                        val pct = if (activity.maxProgress > 0) "${(activity.progress * 100) / activity.maxProgress}%" else "•"
                        Text(pct, color = AppleBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    is IslandActivity.NotificationBanner -> {
                        Text(
                            activity.title,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    is IslandActivity.TransientAlert -> {
                        Text(
                            activity.levelPercent?.let { "$it%" } ?: activity.title,
                            color = alertColor(activity.type),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    is IslandActivity.NavigationActivity -> {
                        Text(
                            activity.distanceOrEta.ifBlank { activity.instruction },
                            color = AppleGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    is IslandActivity.TorchActivity -> {
                        Text("Ativa", color = AppleOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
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
        is IslandActivity.TimerActivity -> Icon(Icons.Rounded.Timer, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
        is IslandActivity.NavigationActivity -> Icon(Icons.Rounded.Navigation, null, tint = AppleGreen, modifier = Modifier.size(16.dp))
        is IslandActivity.LiveUpdateActivity -> IconThumbOrFallback(activity.icon, Icons.Rounded.Notifications, AppleBlue, 18.dp)
        is IslandActivity.TorchActivity -> Icon(Icons.Rounded.FlashlightOn, null, tint = AppleOrange, modifier = Modifier.size(16.dp))
        else -> Icon(Icons.Rounded.Notifications, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ExpandedContent(
    activity: IslandActivity,
    cameraClearanceDp: Dp,
    onRequestKeyboardFocus: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .width(332.dp)
            .padding(top = cameraClearanceDp)
    ) {
        when (activity) {
            is IslandActivity.MediaActivity -> ExpandedMedia(activity)
            is IslandActivity.CallActivity -> ExpandedCall(activity)
            is IslandActivity.TimerActivity -> ExpandedTimer(activity)
            is IslandActivity.NavigationActivity -> ExpandedNavigation(activity)
            is IslandActivity.LiveUpdateActivity -> ExpandedLiveUpdate(activity)
            is IslandActivity.NotificationBanner -> ExpandedNotification(activity, onRequestKeyboardFocus)
            is IslandActivity.TransientAlert -> ExpandedAlert(activity)
            is IslandActivity.TorchActivity -> ExpandedTorch(activity)
        }

        // Barra inferior discreta para abrir o app ou dispensar o card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
private fun ExpandedMedia(media: IslandActivity.MediaActivity) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtThumb(media.albumArt, 52.dp, corner = 12.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist,
                    color = Color(0xFFA1A1AA),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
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
                Icon(
                    if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(onClick = { IslandStateManager.mediaActionHandler?.next() }) {
                Icon(Icons.Rounded.SkipNext, "Próxima", tint = Color.White, modifier = Modifier.size(28.dp))
            }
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
                IconButton(
                    onClick = { runCatching { intent.send() } },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleGreen)
                ) {
                    Icon(Icons.Rounded.Call, "Atender", tint = Color.White)
                }
            }
            call.hangupIntent?.let { intent ->
                IconButton(
                    onClick = { runCatching { intent.send() } },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleRed)
                ) {
                    Icon(Icons.Rounded.CallEnd, "Desligar", tint = Color.White)
                }
            }
        }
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
                IconButton(
                    onClick = { runCatching { intent.send() } },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleOrange.copy(alpha = 0.25f))
                ) {
                    Icon(Icons.Rounded.Pause, "Pausar", tint = AppleOrange)
                }
            }
            timer.cancelIntent?.let { intent ->
                IconButton(
                    onClick = { runCatching { intent.send() } },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF2C2C32))
                ) {
                    Icon(Icons.Rounded.Close, "Cancelar", tint = Color.White)
                }
            }
        }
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
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = AppleBlue,
                trackColor = Color(0xFF2C2C32)
            )
        } else if (live.maxProgress > 0) {
            val pct = (live.progress.toFloat() / live.maxProgress.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { pct },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = AppleBlue,
                trackColor = Color(0xFF2C2C32)
            )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
private fun ExpandedNavigation(nav: IslandActivity.NavigationActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AppleGreen.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            IconThumbOrFallback(nav.icon, Icons.Rounded.Navigation, AppleGreen, 26.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(nav.appName, color = AppleGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(
                nav.instruction,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (nav.distanceOrEta.isNotBlank()) {
                Text(nav.distanceOrEta, color = Color(0xFFA1A1AA), fontSize = 12.sp, maxLines = 1)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = Color(0xFF2C2C32)
            )
        }
    }
}

@Composable
private fun AlbumArtThumb(bitmap: Bitmap?, size: Dp, corner: Dp = 6.dp) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(RoundedCornerShape(corner))
        )
    } else {
        Box(
            modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(Color(0xFF27272A)),
            contentAlignment = Alignment.Center
        ) {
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
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.size(size).clip(CircleShape)
        )
    } else {
        Icon(fallback, null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun AlertIcon(type: IslandActivity.TransientAlert.AlertType, size: Dp) {
    val (icon, color) = when (type) {
        IslandActivity.TransientAlert.AlertType.CHARGING -> Icons.Rounded.BatteryChargingFull to AppleGreen
        IslandActivity.TransientAlert.AlertType.LOW_BATTERY -> Icons.Rounded.BatteryAlert to AppleRed
        IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED -> Icons.Rounded.BluetoothConnected to AppleBlue
        IslandActivity.TransientAlert.AlertType.RINGER_SILENT -> Icons.AutoMirrored.Rounded.VolumeOff to AppleRed
        IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE -> Icons.Rounded.Vibration to AppleOrange
        IslandActivity.TransientAlert.AlertType.RINGER_NORMAL -> Icons.AutoMirrored.Rounded.VolumeUp to AppleGreen
    }
    Icon(icon, null, tint = color, modifier = Modifier.size(size))
}

private fun alertColor(type: IslandActivity.TransientAlert.AlertType): Color = when (type) {
    IslandActivity.TransientAlert.AlertType.CHARGING,
    IslandActivity.TransientAlert.AlertType.RINGER_NORMAL -> AppleGreen
    IslandActivity.TransientAlert.AlertType.LOW_BATTERY,
    IslandActivity.TransientAlert.AlertType.RINGER_SILENT -> AppleRed
    IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED -> AppleBlue
    IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE -> AppleOrange
}

@Composable
private fun AudioWaveform(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { factor ->
            val h = if (isPlaying) (14f * factor).dp else 4.dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(CircleShape)
                    .background(AppleGreen)
            )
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
    val diffSec = if (isCountDown) {
        ((baseTimeMs - nowMs).coerceAtLeast(0L) / 1000L)
    } else {
        ((nowMs - baseTimeMs).coerceAtLeast(0L) / 1000L)
    }
    val min = diffSec / 60
    val sec = diffSec % 60
    Text(
        text = "%02d:%02d".format(min, sec),
        color = color,
        fontSize = fontSizeSp.sp,
        fontWeight = FontWeight.SemiBold
    )
}
