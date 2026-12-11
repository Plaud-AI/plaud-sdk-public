import Foundation

/// Pure display-name resolution helpers shared by scan and device presentation flows.
enum DeviceDisplayHelper {

    /// Strips BLE control characters, default-ignorable code points, and UTF-8 replacement
    /// characters, returning the trimmed name or nil when nothing displayable remains.
    static func sanitizeRawName(_ rawName: String?) -> String? {
        guard let rawName else { return nil }
        let cleaned = String(rawName.unicodeScalars.filter {
            !$0.properties.isDefaultIgnorableCodePoint
                && !CharacterSet.controlCharacters.contains($0)
                && $0 != "\u{FFFD}"
        }).trimmingCharacters(in: .whitespacesAndNewlines)
        return cleaned.isEmpty ? nil : cleaned
    }

    /// Pick-list label for a scan hit: sanitized BLE local name when present, otherwise the
    /// SDK model display name or a generic fallback.
    static func resolveScanDisplayName(rawName: String?, modelDisplayName: String?) -> String {
        if let cleaned = sanitizeRawName(rawName) { return cleaned }
        if let modelDisplayName, !modelDisplayName.isEmpty { return modelDisplayName }
        return "Plaud Device"
    }

    /// UI label for a connected or paired device: stored/BLE name when non-empty, otherwise
    /// the SDK model display name, serial number, or generic fallback.
    static func resolveDeviceDisplayName(name: String, serialNumber: String, modelDisplayName: String?) -> String {
        if !name.isEmpty { return name }
        if let modelDisplayName, !modelDisplayName.isEmpty { return modelDisplayName }
        return serialNumber.isEmpty ? "Plaud Device" : serialNumber
    }
}
