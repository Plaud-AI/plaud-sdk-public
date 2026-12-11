package com.plaud.template.models

sealed class DeviceConnectionState {
    object Disconnected : DeviceConnectionState()
    object Scanning : DeviceConnectionState()
    data class Connecting(val device: ScannedDevice) : DeviceConnectionState()
    object Connected : DeviceConnectionState()
    /** [canRecover]: looks like a firmware lock from a previous account, so offer device recovery. */
    data class Failed(val message: String, val canRecover: Boolean = false) : DeviceConnectionState()
}
