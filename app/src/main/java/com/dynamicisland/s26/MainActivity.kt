package com.dynamicisland.s26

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.service.IslandNotificationListener
import com.dynamicisland.s26.service.IslandOverlayService
import com.dynamicisland.s26.state.IslandStateManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotifAccess by remember { mutableStateOf(isNotificationServiceEnabled(context)) }
    var hasRuntimePerms by remember { mutableStateOf(checkRuntimePermissions(context)) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasRuntimePerms = checkRuntimePermissions(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlay = Settings.canDrawOverlays(context)
                hasNotifAccess = isNotificationServiceEnabled(context)
                hasRuntimePerms = checkRuntimePermissions(context)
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
            subtitle = "Captura Spotify, chamadas, timers, Uber/iFood e respostas rápidas.",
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

        if (uiState.isServiceRunning) {
            Text(
                text = "Testes rápidos (toque para simular na ilha)",
                fontSize = 13.sp,
                color = Color(0xFFA1A1AA),
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.TimerActivity(
                                id = "demo_timer",
                                label = "Timer Demo",
                                baseTimeMs = System.currentTimeMillis() + 90_000L,
                                isCountDown = true
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Timer 1:30")
                }

                OutlinedButton(
                    onClick = {
                        IslandStateManager.upsertActivity(
                            IslandActivity.TransientAlert(
                                id = "demo_charge",
                                type = IslandActivity.TransientAlert.AlertType.CHARGING,
                                title = "Super Fast Charging",
                                subtitle = "84%",
                                levelPercent = 84
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Carga 84%")
                }
            }

            OutlinedButton(
                onClick = {
                    IslandStateManager.upsertActivity(
                        IslandActivity.LiveUpdateActivity(
                            id = "demo_live",
                            appName = "iFood",
                            title = "Pedido a caminho",
                            subtitle = "Chega em 6 min • Entregador próximo",
                            progress = 72,
                            maxProgress = 100,
                            isIndeterminate = false
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simular Live Activity (Entrega 72%)")
            }
        }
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
