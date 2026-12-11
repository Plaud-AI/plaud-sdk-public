import Foundation

/// Device connection state machine
enum DeviceConnectionState {
    case disconnected
    case scanning
    case connecting(ScannedDevice)
    case connected
    /// canRecover: looks like a firmware lock from a previous account, so offer device recovery.
    case failed(String, canRecover: Bool = false)
}
