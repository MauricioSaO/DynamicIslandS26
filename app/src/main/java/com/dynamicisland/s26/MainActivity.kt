package com.dynamicisland.s26

import com.dynamicisland.s26.util.CrashLog
import androidx.compose.ui.text.font.FontFamily
import android.content.ClipboardManager
import android.content.ClipData
import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dynamicisland.s26.animation.MotionPreset
import com.dynamicisland.s26.blend.OneUiBlend
import com.dynamicisland.s26.model.CalibrationConfig
import com.dynamicisland.s26.model.IdleStyle
import com.dynamicisland.s26.model.BluetoothKind
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.model.IslandTheme
import com.dynamicisland.s26.monitor.TimerManager
import com.dynamicisland.s26.service.IslandNotificationListener
import com.dynamicisland.s26.service.IslandOverlayService
import com.dynamicisland.s26.state.IslandStateManager
import com.dynamicisland.s26.storage.CalibrationStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IslandStateManager.updateCalibration(CalibrationStore.load(this))
        TimerManager.init(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0A0C)) {
                    SetupScreen()
                }
            }
        }
    }
}

@Composable
private fun SetupScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by IslandStateManager.uiState.collectAsState()

    val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotifAccess by remember { mutableStateOf(isNotificationServiceEnabled(context)) }
    var hasRuntimePerms by remember { mutableStateOf(checkRuntimePermissions(context)) }
    var hasCalendarPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMediaPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, mediaPerm) == PackageManager.PERMISSION_GRANTED
        )
    }
    var lastCrash by remember { mutableStateOf(CrashLog.read(context)) }
    var showCalibration by remember { mutableStateOf(false) }
    var showAppFilter by remember { mutableStateOf(false) }
    val installedApps = remember(showAppFilter) {
        if (!showAppFilter) emptyList()
        else {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .filter { it.first != context.packageName }
                .sortedBy { it.second.lowercase() }
        }
    }

    LaunchedEffect(Unit) {
        IslandStateManager.updateCalibration(CalibrationStore.load(context))
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasRuntimePerms = checkRuntimePermissions(context)
        hasCalendarPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
        hasMediaPerm = ContextCompat.checkSelfPermission(context, mediaPerm) == PackageManager.PERMISSION_GRANTED
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlay = Settings.canDrawOverlays(context)
                hasNotifAccess = isNotificationServiceEnabled(context)
                hasRuntimePerms = checkRuntimePermissions(context)
                hasCalendarPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                    PackageManager.PERMISSION_GRANTED
                hasMediaPerm = ContextCompat.checkSelfPermission(context, mediaPerm) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Dynamic Island S26+",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        lastCrash?.let { crash ->
            // Mostra o último erro fatal para o usuário poder copiar e enviar.
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1518))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("O app fechou com um erro", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        crash.lines().take(14).joinToString("\n"),
                        color = Color(0xFFFFB4B4),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Erro Dynamic Island", crash))
                        }) { Text("Copiar erro") }
                        OutlinedButton(onClick = {
                            CrashLog.clear(context)
                            lastCrash = null
                        }) { Text("Limpar") }
                    }
                }
            }
        }
        Text(
            text = "Configure as permissões abaixo para ativar a ilha ao redor da câmera frontal.",
            fontSize = 14.sp,
            color = Color(0xFFA1A1AA)
        )

        PermissionCard(
            title = "1. Sobrepor a outros apps",
            subtitle = "Necessário para desenhar a ilha sobre a barra de status.",
            granted = hasOverlay,
            onClick = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )

        PermissionCard(
            title = "2. Acesso às Notificações e Mídia",
            subtitle = "Captura Spotify, chamadas, timers, Maps/Waze e respostas rápidas.",
            granted = hasNotifAccess,
            onClick = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        )

        PermissionCard(
            title = "3. Bluetooth e Notificações",
            subtitle = "Detecta fones conectados e mantém o serviço ativo.",
            granted = hasRuntimePerms,
            onClick = {
                val perms = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    add(Manifest.permission.READ_PHONE_STATE)
                }.toTypedArray()
                permLauncher.launch(perms)
            }
        )

        PermissionCard(
            title = "4. Calendário (Opcional)",
            subtitle = "Mostra reuniões e eventos próximos na ilha e no Glance.",
            granted = hasCalendarPerm,
            onClick = {
                permLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
            }
        )

        PermissionCard(
            title = "5. Capturas de Tela (Opcional)",
            subtitle = "Mostra miniatura do print na ilha para compartilhar/abrir.",
            granted = hasMediaPerm,
            onClick = {
                permLauncher.launch(arrayOf(mediaPerm))
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        val ready = hasOverlay && hasNotifAccess
        Button(
            onClick = {
                val intent = Intent(context, IslandOverlayService::class.java)
                if (uiState.isServiceRunning) {
                    intent.action = IslandOverlayService.ACTION_STOP
                    context.startService(intent)
                } else {
                    ContextCompat.startForegroundService(context, intent)
                }
            },
            enabled = ready,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.isServiceRunning) Color(0xFFFF453A) else Color(0xFF30D158),
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = if (uiState.isServiceRunning) "Desativar Dynamic Island" else "Ativar Dynamic Island",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        // TEMA, REPOUSO, COMPORTAMENTO E CALIBRAÇÃO
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF16161A)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val cal = uiState.calibration
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tema da Ilha", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IslandTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = cal.theme == theme,
                            onClick = {
                                val updated = cal.copy(theme = theme)
                                IslandStateManager.updateCalibration(updated)
                                CalibrationStore.save(context, updated)
                            },
                            label = { Text(theme.label) }
                        )
                    }
                }

                Text("Modo em repouso (sem atividade)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IdleStyle.entries.forEach { style ->
                        FilterChip(
                            selected = cal.idleStyle == style,
                            onClick = {
                                val updated = cal.copy(idleStyle = style)
                                IslandStateManager.updateCalibration(updated)
                                CalibrationStore.save(context, updated)
                            },
                            label = { Text(style.label) }
                        )
                    }
                }

                Text("Animação (molas)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MotionPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = cal.motionPreset == preset,
                            onClick = {
                                val updated = cal.copy(motionPreset = preset)
                                IslandStateManager.updateCalibration(updated)
                                CalibrationStore.save(context, updated)
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
                ToggleRow("Seguir velocidade de animação do sistema", cal.matchSystemAnimationSpeed) {
                    val updated = cal.copy(matchSystemAnimationSpeed = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }

                ToggleRow("Vibração háptica nos gestos", cal.hapticsEnabled) {
                    val updated = cal.copy(hapticsEnabled = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                ToggleRow("Ativar ao ligar o celular", cal.autoStartOnBoot) {
                    val updated = cal.copy(autoStartOnBoot = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                ToggleRow("Privacidade (ocultar texto de msgs)", cal.privacyHideBody) {
                    val updated = cal.copy(privacyHideBody = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                ToggleRow("Monitor de Sistema (Rede / RAM / °C)", cal.showSystemStats) {
                    val updated = cal.copy(showSystemStats = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                ToggleRow("Ocultar com a tela bloqueada", cal.hideWhenLocked) {
                    val updated = cal.copy(hideWhenLocked = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                // Toque direto na pílula exige a janela acima da barra de status (acessibilidade).
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tocar direto na ilha", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        if (uiState.aboveStatusBar) {
                            "Ativo: a ilha fica acima da barra de status e recebe o toque na própria pílula."
                        } else {
                            "A barra de status do sistema fica por cima da ilha e recebe os toques ao lado da câmera. " +
                                "Sem este modo, toque logo abaixo da ilha. Para tocar na pílula, ative " +
                                "\"Dynamic Island S26 (toque na ilha)\" em Acessibilidade > Apps instalados."
                        },
                        color = Color(0xFFA1A1AA),
                        fontSize = 12.sp
                    )
                    if (!uiState.aboveStatusBar) {
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) { Text("Abrir Acessibilidade") }
                    }
                }
                ToggleRow("Diagnóstico de toque (mostra faixa e toques)", cal.touchDebug) {
                    val updated = cal.copy(touchDebug = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                ToggleRow("API local (outros apps postam na ilha)", cal.localApiEnabled) {
                    val updated = cal.copy(localApiEnabled = it)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }

                Text("Blend com One UI", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                val blendGranted = remember { OneUiBlend.hasPermission(context) }
                if (!blendGranted) {
                    Text(
                        "Precisa de uma permissão concedida uma vez pelo computador (ADB):\n${OneUiBlend.ADB_GRANT_COMMAND}",
                        color = Color(0xFFA1A1AA),
                        fontSize = 12.sp
                    )
                }
                ToggleRow("Barra de status contínua (oculta ícones com card aberto)", cal.blendSeamlessStatusBar && blendGranted) {
                    val updated = cal.copy(blendSeamlessStatusBar = it && blendGranted)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }
                ToggleRow("Substituir pop-ups do One UI", cal.blendReplacePopups && blendGranted) {
                    val updated = cal.copy(blendReplacePopups = it && blendGranted)
                    IslandStateManager.updateCalibration(updated)
                    CalibrationStore.save(context, updated)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filtro de Apps (${cal.mutedPackages.size} silenciados)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    TextButton(onClick = { showAppFilter = !showAppFilter }) {
                        Text(if (showAppFilter) "Ocultar" else "Gerenciar")
                    }
                }

                if (showAppFilter) {
                    installedApps.take(40).forEach { (pkg, label) ->
                        val enabled = pkg !in cal.mutedPackages
                        ToggleRow(label, enabled) { allow ->
                            val nextMuted = if (allow) cal.mutedPackages - pkg else cal.mutedPackages + pkg
                            val updated = cal.copy(mutedPackages = nextMuted)
                            IslandStateManager.updateCalibration(updated)
                            CalibrationStore.save(context, updated)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Calibração da Câmera", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    TextButton(onClick = { showCalibration = !showCalibration }) {
                        Text(if (showCalibration) "Ocultar" else "Ajustar")
                    }
                }

                if (showCalibration) {
                    CalibrationSlider(
                        label = "Posição horizontal (X): ${cal.offsetXDp.toInt()} dp",
                        value = cal.offsetXDp,
                        range = -30f..30f
                    ) {
                        val updated = cal.copy(offsetXDp = it)
                        IslandStateManager.updateCalibration(updated)
                        CalibrationStore.save(context, updated)
                    }
                    CalibrationSlider(
                        label = "Posição vertical (Y): ${cal.offsetYDp.toInt()} dp",
                        value = cal.offsetYDp,
                        range = -15f..25f
                    ) {
                        val updated = cal.copy(offsetYDp = it)
                        IslandStateManager.updateCalibration(updated)
                        CalibrationStore.save(context, updated)
                    }
                    CalibrationSlider(
                        label = "Largura da câmera: ${cal.deadZoneDp.toInt()} dp",
                        value = cal.deadZoneDp,
                        range = 28f..54f
                    ) {
                        val updated = cal.copy(deadZoneDp = it)
                        IslandStateManager.updateCalibration(updated)
                        CalibrationStore.save(context, updated)
                    }
                    CalibrationSlider(
                        label = "Altura da pílula: ${cal.pillHeightDp.toInt()} dp",
                        value = cal.pillHeightDp,
                        range = 28f..44f
                    ) {
                        val updated = cal.copy(pillHeightDp = it)
                        IslandStateManager.updateCalibration(updated)
                        CalibrationStore.save(context, updated)
                    }
                    TextButton(
                        onClick = {
                            val reset = CalibrationConfig(theme = cal.theme)
                            IslandStateManager.updateCalibration(reset)
                            CalibrationStore.save(context, reset)
                        }
                    ) {
                        Text("Resetar calibração")
                    }
                }
            }
        }

        if (uiState.isServiceRunning) {
            Text(
                text = "Timers e Cronômetro próprios",
                fontSize = 13.sp,
                color = Color(0xFFA1A1AA),
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { TimerManager.startTimer("Timer 1m", 60_000L) },
                    modifier = Modifier.weight(1f)
                ) { Text("Timer 1m") }
                OutlinedButton(
                    onClick = { TimerManager.startTimer("Timer 5m", 300_000L) },
                    modifier = Modifier.weight(1f)
                ) { Text("Timer 5m") }
                OutlinedButton(
                    onClick = { TimerManager.startStopwatch() },
                    modifier = Modifier.weight(1f)
                ) { Text("Cronômetro") }
            }

            Text(
                text = "Testes rápidos e Now Bar",
                fontSize = 13.sp,
                color = Color(0xFFA1A1AA),
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.TransientAlert(
                                id = "demo_charge",
                                type = IslandActivity.TransientAlert.AlertType.CHARGING,
                                title = "Super Fast Charging",
                                subtitle = "72%",
                                levelPercent = 72,
                                watts = 25.4f,
                                temperatureC = 32.8f,
                                timeToFullMin = 18L,
                                powerHistory = listOf(10f, 16f, 22f, 25.4f, 24.8f, 25.2f)
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Carga 25W") }

                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.LiveUpdateActivity(
                                id = "demo_live",
                                appName = "iFood",
                                title = "Pedido a caminho",
                                subtitle = "Entregador • 2 itens",
                                etaText = "11 min",
                                progress = 42,
                                maxProgress = 100,
                                isIndeterminate = false
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Entrega 11m") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.SportsActivity(
                                id = "demo_sports",
                                league = "Brasileirão • Ao vivo",
                                teamA = "Flamengo",
                                teamB = "Palmeiras",
                                scoreA = "2",
                                scoreB = "1",
                                statusText = "2º Tempo • 78'"
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Esportes") }

                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.HealthActivity(
                                id = "demo_health",
                                title = "Corrida ao ar livre",
                                metricsText = "4.2 km • 142 bpm",
                                startTimeMs = System.currentTimeMillis() - 920_000L
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Saúde") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { IslandStateManager.triggerGlance() },
                    modifier = Modifier.weight(1f)
                ) { Text("Glance") }

                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.CalendarActivity(
                                id = "demo_cal",
                                title = "Daily ZeloHora",
                                location = "Google Meet",
                                beginMs = System.currentTimeMillis() + 600_000L,
                                endMs = System.currentTimeMillis() + 2400_000L,
                                joinUrl = "https://meet.google.com/abc-defg-hij",
                                joinLabel = "Meet"
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Reunião") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.TransientAlert(
                                id = "task_done",
                                type = IslandActivity.TransientAlert.AlertType.TASK_DONE,
                                title = "Concluído",
                                subtitle = "relatorio.pdf",
                                expiresAtMs = System.currentTimeMillis() + 3000L
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Download ✓") }

                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.TransientAlert(
                                id = "bt_connected",
                                type = IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED,
                                title = "Galaxy Buds3 Pro",
                                subtitle = "${BluetoothKind.EARBUDS.label} conectado",
                                levelPercent = 84,
                                bluetoothKind = BluetoothKind.EARBUDS,
                                expiresAtMs = System.currentTimeMillis() + 3500L
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Buds") }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFD4D4D8), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(label, color = Color(0xFFD4D4D8), fontSize = 12.sp)
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF16161A)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(subtitle, color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
            if (granted) {
                Text(
                    text = "OK",
                    color = Color(0xFF30D158),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0xFF30D158).copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            } else {
                OutlinedButton(onClick = onClick) {
                    Text("Permitir")
                }
            }
        }
    }
}

private fun isNotificationServiceEnabled(context: android.content.Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    val cn = ComponentName(context, IslandNotificationListener::class.java)
    return flat.contains(cn.flattenToString()) || flat.contains(cn.shortClassName)
}

private fun checkRuntimePermissions(context: android.content.Context): Boolean {
    val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

    val btOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    } else true

    return notifOk && btOk
}
