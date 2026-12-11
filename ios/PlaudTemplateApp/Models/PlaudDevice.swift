import Foundation
import PlaudDeviceBasicSDK

/// Connected device state
struct PlaudDevice {
    let serialNumber: String           // Device SN (unique identifier)
    var name: String                   // Device name (mutable)
    var batteryLevel: Int              // Battery level 0-100
    var isCharging: Bool               // Whether charging
    var storageUsed: Int64             // Used storage (bytes)
    var storageTotal: Int64            // Total storage (bytes)
    var firmwareVersion: String        // Firmware version for display (e.g. "V1.4.7")
    var latestFirmwareVersion: String? // Latest cloud version (nil = not checked or up to date)
    var latestFirmwareVersionCode: Int? // Cloud version code (integer for OTA)
    var supportWiFi: Bool              // Whether device supports WiFi fast transfer

    /// Storage usage ratio 0.0 - 1.0
    var storageUsageRatio: Float {
        guard storageTotal > 0 else { return 0 }
        return Float(storageUsed) / Float(storageTotal)
    }

    /// Display name for the UI: the SDK's BLE name when present, otherwise the model name from
    /// PlaudDeviceModel. SDK 1.0.9 can report an empty name, which left the device card showing
    /// only the "Connected" status with a blank title.
    var displayName: String {
        DeviceDisplayHelper.resolveDeviceDisplayName(
            name: name,
            serialNumber: serialNumber,
            modelDisplayName: PlaudDeviceModel.from(serialNumber: serialNumber)?.displayName
        )
    }

    /// Cloud API device type derived from PlaudDeviceModel.
    /// Must match the SDK's internal mapping — the cloud device registry is keyed by (type, sn).
    var deviceType: String {
        PairedDeviceInfo.deviceType(for: serialNumber)
    }
}

/// Paired device summary info (read from local storage, no BLE connection required)
struct PairedDeviceInfo {
    let serialNumber: String
    let name: String
    let type: String  // notepro / notepins / notepin / note / plaudone

    /// Display name for the paired-device list; same empty-name fallback as PlaudDevice.
    var displayName: String {
        DeviceDisplayHelper.resolveDeviceDisplayName(
            name: name,
            serialNumber: serialNumber,
            modelDisplayName: PlaudDeviceModel.from(serialNumber: serialNumber)?.displayName
        )
    }

    /// Cloud API device type derived from the SDK's PlaudDeviceModel.
    /// Must match the SDK's internal resolveDeviceType (see PlaudDevice.deviceType above).
    static func deviceType(for sn: String) -> String {
        deviceType(for: PlaudDeviceModel.from(serialNumber: sn))
    }

    static func deviceType(for model: PlaudDeviceModel?) -> String {
        switch model {
        case .notePro: return "notepro"
        case .notePinS: return "notepins"
        case .notePin: return "notepin"
        case .plaudOne: return "plaudone"
        case .note, .none: return "note"
        @unknown default: return "note"
        }
    }
}
