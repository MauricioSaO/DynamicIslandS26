package com.dynamicisland.s26.util

import android.bluetooth.BluetoothClass
import com.dynamicisland.s26.model.BluetoothKind

/** Classifica um aparelho Bluetooth a partir da sua classe (BluetoothClass) e do nome. */
object BluetoothKinds {

    fun classify(majorClass: Int?, deviceClass: Int?, name: String?): BluetoothKind {
        val lower = name.orEmpty().lowercase()
        when (deviceClass) {
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE ->
                return if (looksLikeEarbuds(lower)) BluetoothKind.EARBUDS else BluetoothKind.HEADPHONES
            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> return BluetoothKind.SPEAKER
            BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> return BluetoothKind.CAR
            BluetoothClass.Device.WEARABLE_WRIST_WATCH -> return BluetoothKind.WATCH
        }
        when (majorClass) {
            BluetoothClass.Device.Major.WEARABLE -> return BluetoothKind.WATCH
            BluetoothClass.Device.Major.AUDIO_VIDEO ->
                return if (looksLikeEarbuds(lower)) BluetoothKind.EARBUDS else BluetoothKind.HEADPHONES
        }
        return when {
            looksLikeEarbuds(lower) -> BluetoothKind.EARBUDS
            "watch" in lower -> BluetoothKind.WATCH
            "car" in lower || "carro" in lower || "sync" in lower -> BluetoothKind.CAR
            "speaker" in lower || "jbl" in lower || "soundbar" in lower -> BluetoothKind.SPEAKER
            else -> BluetoothKind.OTHER
        }
    }

    private fun looksLikeEarbuds(lower: String): Boolean =
        listOf("buds", "airpods", "earbuds", "pods", "fone").any { it in lower }
}
