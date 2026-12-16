package com.dynamicisland.s26

import android.bluetooth.BluetoothClass
import com.dynamicisland.s26.model.BluetoothKind
import com.dynamicisland.s26.util.BluetoothKinds
import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothKindsTest {

    @Test
    fun budsByNameAreEarbuds() {
        assertEquals(
            BluetoothKind.EARBUDS,
            BluetoothKinds.classify(BluetoothClass.Device.Major.AUDIO_VIDEO, BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES, "Galaxy Buds3 Pro")
        )
    }

    @Test
    fun classDecidesWhenNameIsGeneric() {
        assertEquals(BluetoothKind.HEADPHONES, BluetoothKinds.classify(null, BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES, "WH-1000XM5"))
        assertEquals(BluetoothKind.CAR, BluetoothKinds.classify(null, BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO, "MyCar"))
        assertEquals(BluetoothKind.SPEAKER, BluetoothKinds.classify(null, BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER, "Box"))
        assertEquals(BluetoothKind.WATCH, BluetoothKinds.classify(BluetoothClass.Device.Major.WEARABLE, null, "Galaxy Watch8"))
    }

    @Test
    fun fallsBackToName() {
        assertEquals(BluetoothKind.WATCH, BluetoothKinds.classify(null, null, "Galaxy Watch Ultra"))
        assertEquals(BluetoothKind.SPEAKER, BluetoothKinds.classify(null, null, "JBL Flip 6"))
        assertEquals(BluetoothKind.OTHER, BluetoothKinds.classify(null, null, "Teclado"))
    }
}
