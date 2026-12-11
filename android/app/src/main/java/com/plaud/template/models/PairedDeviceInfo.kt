package com.plaud.template.models

import sdk.PlaudDeviceModel

/**
 * Paired device summary read from local storage (no BLE connection required).
 * Mirrors iOS PairedDeviceInfo.
 */
data class PairedDeviceInfo(
    val serialNumber: String,
    val name: String,
    val type: String // notepro / notepins / notepin / note / plaudone
) {
    /** Display name for the paired-device list; same empty-name fallback as [PlaudDevice]. */
    val displayName: String
        get() = name.ifEmpty {
            PlaudDeviceModel.fromSerialNumber(serialNumber)?.displayName
                ?: serialNumber.ifEmpty { "Plaud Device" }
        }

    companion object {
        /** Cloud API device type derived from the SDK's [PlaudDeviceModel]. */
        fun deviceType(sn: String): String = deviceType(PlaudDeviceModel.fromSerialNumber(sn))

        fun deviceType(model: PlaudDeviceModel?): String = when (model) {
            PlaudDeviceModel.NOTE_PRO -> "notepro"
            PlaudDeviceModel.NOTE_PIN_S -> "notepins"
            PlaudDeviceModel.NOTE_PIN -> "notepin"
            PlaudDeviceModel.PLAUD_ONE -> "plaudone"
            PlaudDeviceModel.NOTE, null -> "note"
        }
    }
}
