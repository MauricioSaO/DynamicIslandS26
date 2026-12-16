package com.dynamicisland.s26.monitor

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.dynamicisland.s26.model.BluetoothKind
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.util.BluetoothKinds
import com.dynamicisland.s26.state.IslandStateManager
import java.util.function.Consumer

class SystemEventsMonitor(
    private val context: Context,
    private val calendarMonitor: CalendarMonitor
) {

    private var isRegistered = false
    private var lastChargingState: Boolean? = null
    private var lastRingerMode: Int? = null
    private var lowBatteryWarned = false
    private var fullBatteryWarned = false
    private var lastBatteryPercent = 100
    private var lastHeadsetState: Int? = null
    private var lastBluetoothAddress: String? = null
    private var lastBluetoothName: String? = null
    private var lastBluetoothKind: BluetoothKind? = null
    private var lastBluetoothConnectedAt = 0L
    @Volatile
    var lastBatteryTempC: Float? = null
        private set
    private var screenRecordCallback: Consumer<Int>? = null
    private val powerHistory = ArrayDeque<Float>()
    private val activeTorchIds = mutableSetOf<String>()

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerChanged()
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothConnected(intent)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> handlePowerSaveChanged()
                AudioManager.ACTION_HEADSET_PLUG -> handleHeadsetPlug(intent, isInitialStickyBroadcast)
                ACTION_BT_BATTERY_LEVEL_CHANGED -> handleBluetoothBattery(intent)
            }
        }
    }

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            IslandStateManager.updatePrivacy(cameraActive = true)
        }

        override fun onCameraAvailable(cameraId: String) {
            IslandStateManager.updatePrivacy(cameraActive = false)
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (enabled) {
                activeTorchIds.add(cameraId)
                val (level, maxLevel, supported) = queryTorchStrength(cameraId)
                IslandStateManager.upsertActivity(
                    IslandActivity.TorchActivity(
                        cameraId = cameraId,
                        strengthLevel = level,
                        maxStrengthLevel = maxLevel,
                        supportsStrength = supported
                    )
                )
            } else {
                activeTorchIds.remove(cameraId)
                if (activeTorchIds.isEmpty()) {
                    IslandStateManager.removeActivity("torch_active")
                }
            }
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId in activeTorchIds) {
                val (_, maxLevel, supported) = queryTorchStrength(cameraId)
                IslandStateManager.upsertActivity(
                    IslandActivity.TorchActivity(
                        cameraId = cameraId,
                        strengthLevel = newStrengthLevel,
                        maxStrengthLevel = maxLevel,
                        supportsStrength = supported
                    )
                )
            }
        }
    }

    private fun queryTorchStrength(cameraId: String): Triple<Int, Int, Boolean> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return Triple(1, 1, false)
        }
        return runCatching {
            val chars = cameraManager.getCameraCharacteristics(cameraId)
            val max = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            val current = cameraManager.getTorchStrengthLevel(cameraId)
            Triple(current, max.coerceAtLeast(1), max > 1)
        }.getOrDefault(Triple(1, 1, false))
    }

    private val audioRecordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<android.media.AudioRecordingConfiguration>?) {
            IslandStateManager.updatePrivacy(micActive = !configs.isNullOrEmpty())
        }
    }

    fun start() {
        if (isRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(ACTION_BT_BATTERY_LEVEL_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        lastRingerMode = audioManager.ringerMode
        cameraManager.registerAvailabilityCallback(cameraCallback, mainHandler)
        cameraManager.registerTorchCallback(torchCallback, mainHandler)
        audioManager.registerAudioRecordingCallback(audioRecordingCallback, mainHandler)

        if (Build.VERSION.SDK_INT >= 35) {
            registerScreenRecordingApi35()
        }

        IslandStateManager.torchOffHandler = { camId ->
            runCatching { cameraManager.setTorchMode(camId, false) }
        }
        IslandStateManager.torchStrengthHandler = { camId, level ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching { cameraManager.turnOnTorchWithStrengthLevel(camId, level) }
            }
        }
        IslandStateManager.glanceProvider = {
            val next = calendarMonitor.latestNextEvent
            IslandActivity.GlanceActivity(
                batteryPercent = lastBatteryPercent,
                isCharging = lastChargingState == true,
                nextEventTitle = next?.title,
                nextEventBeginMs = next?.beginMs
            )
        }
        isRegistered = true
    }

    fun stop() {
        if (!isRegistered) return
        runCatching { context.unregisterReceiver(systemReceiver) }
        runCatching { cameraManager.unregisterAvailabilityCallback(cameraCallback) }
        runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
        runCatching { audioManager.unregisterAudioRecordingCallback(audioRecordingCallback) }
        if (Build.VERSION.SDK_INT >= 35) {
            unregisterScreenRecordingApi35()
        }
        IslandStateManager.torchOffHandler = null
        IslandStateManager.glanceProvider = null
        isRegistered = false
    }

    @RequiresApi(35)
    private fun registerScreenRecordingApi35() {
        if (screenRecordCallback != null) return
        val cb = Consumer<Int> { state ->
            if (state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE) {
                IslandStateManager.upsertActivity(IslandActivity.ScreenRecordingActivity())
            } else {
                IslandStateManager.removeActivity("screen_recording")
            }
        }
        screenRecordCallback = cb
        runCatching {
            val initial = windowManager.addScreenRecordingCallback(context.mainExecutor, cb)
            if (initial == WindowManager.SCREEN_RECORDING_STATE_VISIBLE) {
                IslandStateManager.upsertActivity(IslandActivity.ScreenRecordingActivity())
            }
        }
    }

    @RequiresApi(35)
    private fun unregisterScreenRecordingApi35() {
        screenRecordCallback?.let { cb ->
            runCatching { windowManager.removeScreenRecordingCallback(cb) }
        }
        screenRecordCallback = null
    }

    private fun handleBatteryChanged(intent: Intent) {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else return
        lastBatteryPercent = percent

        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val chargeType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Carregamento sem fio"
            BatteryManager.BATTERY_PLUGGED_AC -> "Carregando (Cabo)"
            BatteryManager.BATTERY_PLUGGED_USB -> "Carregando (USB)"
            else -> "Carregando"
        }

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val currentMicroA = kotlin.math.abs(
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        )
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val watts = if (currentMicroA > 0 && voltageMv > 0) {
            ((currentMicroA / 1_000_000f) * (voltageMv / 1_000f)).takeIf { it in 0.5f..100f }
        } else null
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val tempC = if (tempTenths > 0) tempTenths / 10f else null
        if (tempC != null) lastBatteryTempC = tempC
        val remainingMs = runCatching { batteryManager.computeChargeTimeRemaining() }.getOrDefault(-1L)
        val remainingMin = if (remainingMs > 0L) (remainingMs / 60_000L).coerceAtLeast(1L) else null

        if (isCharging && watts != null) {
            powerHistory.addLast(watts)
            while (powerHistory.size > 16) powerHistory.removeFirst()
        } else if (!isCharging) {
            powerHistory.clear()
        }

        if (lastChargingState != null && isCharging && lastChargingState == false) {
            IslandStateManager.upsertActivity(
                IslandActivity.TransientAlert(
                    id = "battery_charging",
                    type = IslandActivity.TransientAlert.AlertType.CHARGING,
                    title = chargeType,
                    subtitle = remainingMin?.let { "$percent% • ~${it}min" } ?: "$percent%",
                    levelPercent = percent,
                    watts = watts,
                    temperatureC = tempC,
                    timeToFullMin = remainingMin,
                    powerHistory = powerHistory.toList(),
                    expiresAtMs = System.currentTimeMillis() + 4200L
                )
            )
            lowBatteryWarned = false
            fullBatteryWarned = false
        } else if (isFull && percent >= 100 && !fullBatteryWarned) {
            fullBatteryWarned = true
            IslandStateManager.upsertActivity(
                IslandActivity.TransientAlert(
                    id = "battery_full",
                    type = IslandActivity.TransientAlert.AlertType.FULL_BATTERY,
                    title = "Bateria carregada",
                    subtitle = "100%",
                    levelPercent = 100,
                    expiresAtMs = System.currentTimeMillis() + 4000L
                )
            )
        } else if (!isCharging && percent <= 15 && !lowBatteryWarned) {
            lowBatteryWarned = true
            IslandStateManager.upsertActivity(
                IslandActivity.TransientAlert(
                    id = "battery_low",
                    type = IslandActivity.TransientAlert.AlertType.LOW_BATTERY,
                    title = "Bateria fraca",
                    subtitle = "$percent% restante",
                    levelPercent = percent,
                    expiresAtMs = System.currentTimeMillis() + 4000L
                )
            )
        }
        lastChargingState = isCharging
    }

    private fun handlePowerSaveChanged() {
        val enabled = powerManager.isPowerSaveMode
        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "power_save",
                type = IslandActivity.TransientAlert.AlertType.POWER_SAVING,
                title = if (enabled) "Economia de energia" else "Modo normal",
                subtitle = if (enabled) "Ativada" else "Desativada",
                expiresAtMs = System.currentTimeMillis() + 2800L
            )
        )
    }

    private fun handleRingerChanged() {
        val current = audioManager.ringerMode
        if (lastRingerMode == current) return
        lastRingerMode = current

        val (type, title) = when (current) {
            AudioManager.RINGER_MODE_SILENT ->
                IslandActivity.TransientAlert.AlertType.RINGER_SILENT to "Silencioso"
            AudioManager.RINGER_MODE_VIBRATE ->
                IslandActivity.TransientAlert.AlertType.RINGER_VIBRATE to "Vibrar"
            else ->
                IslandActivity.TransientAlert.AlertType.RINGER_NORMAL to "Som ativado"
        }

        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "ringer_mode",
                type = type,
                title = title,
                expiresAtMs = System.currentTimeMillis() + 2400L
            )
        )
    }

    @Suppress("DEPRECATION")
    private fun handleBluetoothConnected(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return

        val name = runCatching { device?.name }.getOrNull() ?: "Dispositivo Bluetooth"
        val btClass = runCatching { device?.bluetoothClass }.getOrNull()
        val kind = BluetoothKinds.classify(btClass?.majorDeviceClass, btClass?.deviceClass, name)
        lastBluetoothAddress = device?.address
        lastBluetoothConnectedAt = System.currentTimeMillis()
        showBluetoothAlert(name, kind, levelPercent = null)
    }

    private fun showBluetoothAlert(name: String, kind: BluetoothKind, levelPercent: Int?) {
        lastBluetoothName = name
        lastBluetoothKind = kind
        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "bt_connected",
                type = IslandActivity.TransientAlert.AlertType.BLUETOOTH_CONNECTED,
                title = name,
                subtitle = "${kind.label} conectado",
                levelPercent = levelPercent,
                bluetoothKind = kind,
                expiresAtMs = System.currentTimeMillis() + 3500L
            )
        )
    }

    /**
     * O Android anuncia a bateria de fones e relógios (quando o aparelho reporta) logo após a
     * conexão. Se chegar poucos segundos depois, completamos o aviso de conexão com a porcentagem.
     */
    @Suppress("DEPRECATION")
    private fun handleBluetoothBattery(intent: Intent) {
        val level = intent.getIntExtra(EXTRA_BT_BATTERY_LEVEL, -1)
        if (level !in 0..100) return
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val address = device?.address ?: return
        if (address != lastBluetoothAddress) return
        if (System.currentTimeMillis() - lastBluetoothConnectedAt > 15_000L) return
        showBluetoothAlert(lastBluetoothName ?: "Dispositivo Bluetooth", lastBluetoothKind ?: BluetoothKind.OTHER, level)
    }

    private fun handleHeadsetPlug(intent: Intent, initialSticky: Boolean) {
        // O sticky broadcast inicial descreve o estado atual, não uma mudança.
        if (initialSticky) {
            lastHeadsetState = intent.getIntExtra("state", 0)
            return
        }
        val state = intent.getIntExtra("state", 0)
        if (state == lastHeadsetState) return
        lastHeadsetState = state
        val plugged = state == 1
        val hasMic = intent.getIntExtra("microphone", 0) == 1
        IslandStateManager.upsertActivity(
            IslandActivity.TransientAlert(
                id = "wired_headset",
                type = if (plugged) IslandActivity.TransientAlert.AlertType.HEADSET_CONNECTED
                else IslandActivity.TransientAlert.AlertType.HEADSET_DISCONNECTED,
                title = if (plugged) "Fone com fio conectado" else "Fone com fio desconectado",
                subtitle = if (plugged && hasMic) "Com microfone" else "",
                expiresAtMs = System.currentTimeMillis() + 2600L
            )
        )
    }

    private companion object {
        // Broadcast do sistema com a bateria reportada pelo aparelho Bluetooth (HFP/BLE).
        const val ACTION_BT_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BT_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }
}
