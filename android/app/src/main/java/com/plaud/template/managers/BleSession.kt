package com.plaud.template.managers

import com.plaud.template.models.DeviceConnectionState
import com.plaud.template.models.FirmwareUpdateUiState

/** Main-thread policy shared by the adapter receiver and foreground retry path. */
internal class BleSession {
    @Volatile var radioOff = false
        private set
    @Volatile var generation = 0L
        private set

    fun invalidate() { generation++ }

    // TURNING_OFF and OFF are a single transition, even if the SDK also reports a drop.
    fun powerDown(): Boolean {
        if (radioOff) return false
        radioOff = true
        invalidate()
        return true
    }

    fun powerUp(): Boolean {
        val changed = radioOff
        radioOff = false
        return changed
    }

    fun mayRescan(state: DeviceConnectionState, suppressed: Boolean, paired: Boolean,
                  ota: FirmwareUpdateUiState.Phase?, recovering: Boolean): Boolean {
        if (radioOff || suppressed || !paired || recovering) return false
        if (state !is DeviceConnectionState.Disconnected && state !is DeviceConnectionState.Failed) return false
        return when (ota) {
            FirmwareUpdateUiState.Phase.DOWNLOADING, FirmwareUpdateUiState.Phase.INSTALLING,
            FirmwareUpdateUiState.Phase.RESTARTING -> false
            else -> true
        }
    }
}

/** getChargingState reads a cache, not a fresh GATT value. Poll only while it is unknown. */
internal object BatteryRead {
    const val UNKNOWN = -1
    fun valid(level: Int) = level in 0..100

    suspend fun retry(wait: suspend (Long) -> Unit, stillUnknown: () -> Boolean, read: () -> Unit) {
        for (ms in longArrayOf(500, 1000, 2000, 4000, 8000)) {
            if (!stillUnknown()) return
            wait(ms)
            if (!stillUnknown()) return
            read()
        }
    }
}
