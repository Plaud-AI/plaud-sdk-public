package com.plaud.template

import com.plaud.template.managers.DeviceManager
import com.plaud.template.models.PairedDeviceInfo
import com.plaud.template.models.PlaudDevice
import com.plaud.template.models.displayName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import sdk.PlaudDeviceAgent
import sdk.PlaudDeviceModel

class DeviceModelWhitelistTest {

    @Test
    fun sdkDeviceModelEnumAndSerialResolutionMatchContract() {
        assertEquals(
            setOf(
                PlaudDeviceModel.NOTE,
                PlaudDeviceModel.NOTE_PIN,
                PlaudDeviceModel.NOTE_PRO,
                PlaudDeviceModel.NOTE_PIN_S,
                PlaudDeviceModel.PLAUD_ONE
            ),
            PlaudDeviceModel.values().toSet()
        )

        assertEquals(PlaudDeviceModel.NOTE, PlaudDeviceModel.fromSerialNumber("888000123456"))
        assertEquals(PlaudDeviceModel.NOTE_PIN, PlaudDeviceModel.fromSerialNumber("880000123456"))
        assertEquals(PlaudDeviceModel.NOTE_PRO, PlaudDeviceModel.fromSerialNumber("881000123456"))
        assertEquals(PlaudDeviceModel.NOTE_PIN_S, PlaudDeviceModel.fromSerialNumber("882000123456"))
        assertEquals(PlaudDeviceModel.PLAUD_ONE, PlaudDeviceModel.fromSerialNumber("860000123456"))

        assertEquals("Plaud Note", PlaudDeviceModel.NOTE.displayName)
        assertEquals("Plaud NotePin", PlaudDeviceModel.NOTE_PIN.displayName)
        assertEquals("Plaud NotePro", PlaudDeviceModel.NOTE_PRO.displayName)
        assertEquals("Plaud NotePin S", PlaudDeviceModel.NOTE_PIN_S.displayName)
        assertEquals("Plaud One", PlaudDeviceModel.PLAUD_ONE.displayName)

        // Unreleased / unknown serial prefixes resolve to null
        assertNull(PlaudDeviceModel.fromSerialNumber("883000123456"))
        assertNull(PlaudDeviceModel.fromSerialNumber(null))
        assertNull(PlaudDeviceModel.fromSerialNumber(""))
        assertNull(PlaudDeviceModel.fromSerialNumber("88"))
        assertNull(PlaudDeviceModel.fromSerialNumber("999000123456"))
    }

    @Test
    fun sdkDefaultSupportedModelsAndIsSupportedDeviceMatchContract() {
        val expectedDefaults = setOf(PlaudDeviceModel.NOTE_PRO, PlaudDeviceModel.NOTE_PIN_S)
        assertEquals(expectedDefaults, PlaudDeviceAgent.DEFAULT_SUPPORTED_MODELS)
        assertEquals(expectedDefaults, PlaudDeviceAgent.supportedModels)

        // Default whitelist accepts NotePro (881) and NotePin S (882) only
        assertTrue(PlaudDeviceAgent.isSupportedDevice("881000123456"))
        assertTrue(PlaudDeviceAgent.isSupportedDevice("882000123456"))

        // Other released models and invalid SNs are rejected under the default whitelist
        assertFalse(PlaudDeviceAgent.isSupportedDevice("888000123456"))
        assertFalse(PlaudDeviceAgent.isSupportedDevice("880000123456"))
        assertFalse(PlaudDeviceAgent.isSupportedDevice("883000123456"))
        assertFalse(PlaudDeviceAgent.isSupportedDevice("860000123456"))
        assertFalse(PlaudDeviceAgent.isSupportedDevice("999000123456"))
        assertFalse(PlaudDeviceAgent.isSupportedDevice(""))
        assertFalse(PlaudDeviceAgent.isSupportedDevice(null as String?))
    }

    @Test
    fun scanDisplayNameSanitizesGarbageAndFallsBackToSdkModelDisplayName() {
        assertEquals("My NotePro", DeviceManager.scanDisplayName("  My NotePro \n", "881000123456"))
        assertEquals("Plaud NotePro", DeviceManager.scanDisplayName("\u0000\uFFFD  ", "881000123456"))
        assertEquals("Plaud NotePin S", DeviceManager.scanDisplayName(null, "882000123456"))
        assertEquals("Plaud Device", DeviceManager.scanDisplayName("", "883000123456"))
        assertEquals("Plaud NotePin", DeviceManager.scanDisplayName("", "880000123456"))
        assertEquals("Plaud Note", DeviceManager.scanDisplayName("", "888000123456"))
        assertEquals("Plaud One", DeviceManager.scanDisplayName("", "860000123456"))
        assertEquals("Plaud Device", DeviceManager.scanDisplayName("\u0007\uFFFD", "999000123456"))
    }

    @Test
    fun deviceAndPairedInfoDisplayNamesUseSdkModelFallback() {
        fun makeDevice(sn: String, name: String) = PlaudDevice(
            serialNumber = sn,
            name = name,
            batteryLevel = 80,
            isCharging = false,
            storageUsed = 0L,
            storageTotal = 100L,
            firmwareVersion = "V1.0.0"
        )

        assertEquals("Custom Name", makeDevice("881000123456", "Custom Name").displayName)
        assertEquals("Plaud NotePro", makeDevice("881000123456", "").displayName)
        assertEquals("Plaud NotePin S", makeDevice("882000123456", "").displayName)
        assertEquals("883000123456", makeDevice("883000123456", "").displayName)
        assertEquals("Plaud NotePin", makeDevice("880000123456", "").displayName)
        assertEquals("Plaud Note", makeDevice("888000123456", "").displayName)
        assertEquals("Plaud One", makeDevice("860000123456", "").displayName)
        assertEquals("999000123456", makeDevice("999000123456", "").displayName)
        assertEquals("Plaud Device", makeDevice("", "").displayName)

        assertEquals("Plaud NotePro", PairedDeviceInfo("881000123456", "", "notepro").displayName)
        assertEquals("Plaud NotePin S", PairedDeviceInfo("882000123456", "", "notepins").displayName)
        assertEquals("Work Pin", PairedDeviceInfo("882000123456", "Work Pin", "notepins").displayName)
        assertEquals("Plaud Device", PairedDeviceInfo("", "", "note").displayName)
    }

    @Test
    fun pairedDeviceTypeMapsAllSdkModelsAccurately() {
        assertEquals("notepro", PairedDeviceInfo.deviceType("881000123456"))
        assertEquals("notepins", PairedDeviceInfo.deviceType("882000123456"))
        assertEquals("note", PairedDeviceInfo.deviceType("883000123456"))
        assertEquals("notepin", PairedDeviceInfo.deviceType("880000123456"))
        assertEquals("note", PairedDeviceInfo.deviceType("888000123456"))
        assertEquals("plaudone", PairedDeviceInfo.deviceType("860000123456"))
        assertEquals("note", PairedDeviceInfo.deviceType("999000123456"))
        assertEquals("note", PairedDeviceInfo.deviceType(""))

        assertEquals("notepro", PairedDeviceInfo.deviceType(PlaudDeviceModel.NOTE_PRO))
        assertEquals("notepins", PairedDeviceInfo.deviceType(PlaudDeviceModel.NOTE_PIN_S))
        assertEquals("notepin", PairedDeviceInfo.deviceType(PlaudDeviceModel.NOTE_PIN))
        assertEquals("plaudone", PairedDeviceInfo.deviceType(PlaudDeviceModel.PLAUD_ONE))
        assertEquals("note", PairedDeviceInfo.deviceType(PlaudDeviceModel.NOTE))
        assertEquals("note", PairedDeviceInfo.deviceType(null as PlaudDeviceModel?))
    }
}
