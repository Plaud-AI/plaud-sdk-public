import Foundation

// Lightweight macOS-runnable unit + SDK contract test suite for iOS DSI-10 adaptation.
// Because sdk/ios/*.framework binaries are arm64 iphoneos-only (cannot link on macOS/Simulator),
// this suite compiles DeviceDisplayHelper.swift directly and validates the shipped
// PlaudDeviceBasicSDK.swiftinterface and app integration files against the v1.0.16 contract.
//
// Run from repository root:
//   swiftc ios/PlaudTemplateApp/Common/DeviceDisplayHelper.swift \
//          ios/PlaudTemplateApp/Common/AudioExportFormatOption.swift \
//          ios/Tests/DeviceModelWhitelistContractTest.swift \
//          -o /tmp/plaud_ios_whitelist_test && /tmp/plaud_ios_whitelist_test

private var passedCount = 0
private var failedMessages: [String] = []

private func expect(_ condition: @autoclosure () -> Bool, _ message: String, line: UInt = #line) {
    if condition() {
        passedCount += 1
    } else {
        failedMessages.append("Line \(line): \(message)")
    }
}

private func expectEqual<T: Equatable>(_ actual: T, _ expected: T, _ label: String, line: UInt = #line) {
    if actual == expected {
        passedCount += 1
    } else {
        failedMessages.append("Line \(line): \(label) — expected '\(expected)', got '\(actual)'")
    }
}

// MARK: - 1. Pure Swift Unit Tests (DeviceDisplayHelper)

private func runDisplayHelperTests() {
    expectEqual(DeviceDisplayHelper.sanitizeRawName("  Plaud NotePro \n"), "Plaud NotePro", "trims whitespace")
    expectEqual(DeviceDisplayHelper.sanitizeRawName("\u{0000}\u{0007}\u{FFFD}\u{200B}  "), nil, "drops control/ignorable/replacement chars")
    expectEqual(DeviceDisplayHelper.sanitizeRawName(nil), nil, "nil input returns nil")
    expectEqual(DeviceDisplayHelper.sanitizeRawName("Note\u{0000}Pro\u{FFFD}"), "NotePro", "strips embedded invalid scalars")

    expectEqual(
        DeviceDisplayHelper.resolveScanDisplayName(rawName: "  My NotePro ", modelDisplayName: "Plaud NotePro"),
        "My NotePro",
        "prefers valid BLE scan name"
    )
    expectEqual(
        DeviceDisplayHelper.resolveScanDisplayName(rawName: "\u{0000}\u{FFFD}", modelDisplayName: "Plaud NotePro"),
        "Plaud NotePro",
        "falls back to SDK model displayName when scan name is corrupted"
    )
    expectEqual(
        DeviceDisplayHelper.resolveScanDisplayName(rawName: "", modelDisplayName: "Plaud NotePin S"),
        "Plaud NotePin S",
        "falls back to SDK model displayName when scan name is empty"
    )
    expectEqual(
        DeviceDisplayHelper.resolveScanDisplayName(rawName: "", modelDisplayName: nil),
        "Plaud Device",
        "falls back to generic label when both raw name and model are missing"
    )

    expectEqual(
        DeviceDisplayHelper.resolveDeviceDisplayName(name: "Work NotePro", serialNumber: "881000123456", modelDisplayName: "Plaud NotePro"),
        "Work NotePro",
        "prefers explicit device name"
    )
    expectEqual(
        DeviceDisplayHelper.resolveDeviceDisplayName(name: "", serialNumber: "881000123456", modelDisplayName: "Plaud NotePro"),
        "Plaud NotePro",
        "uses SDK model displayName when device name is empty"
    )
    expectEqual(
        DeviceDisplayHelper.resolveDeviceDisplayName(name: "", serialNumber: "999000123456", modelDisplayName: nil),
        "999000123456",
        "falls back to SN when model is unknown"
    )
    expectEqual(
        DeviceDisplayHelper.resolveDeviceDisplayName(name: "", serialNumber: "", modelDisplayName: nil),
        "Plaud Device",
        "falls back to generic label when name and SN are empty"
    )
}

// MARK: - 2. Shipped SDK swiftinterface Contract Tests

private func readFile(_ relativePath: String) -> String {
    let url = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
        .appendingPathComponent(relativePath)
    guard let content = try? String(contentsOf: url, encoding: .utf8) else {
        failedMessages.append("Could not read file at \(url.path)")
        return ""
    }
    return content
}

private func runSwiftInterfaceContractTests() {
    let swiftInterface = readFile(
        "sdk/ios/PlaudDeviceBasicSDK.framework/Modules/PlaudDeviceBasicSDK.swiftmodule/arm64-apple-ios.swiftinterface"
    )
    let requiredDeclarations = [
        "@objc public enum PlaudDeviceModel : Swift.Int, Swift.CaseIterable",
        "case note = 0",
        "case notePin = 1",
        "case notePro = 2",
        "case notePinS = 3",
        "case plaudOne = 4",
        "public var displayName: Swift.String",
        "public static func from(serialNumber sn: Swift.String?) -> PlaudDeviceBasicSDK.PlaudDeviceModel?",
        "public static let defaultSupportedModels: Swift.Set<PlaudDeviceBasicSDK.PlaudDeviceModel>",
        "public var supportedModels: Swift.Set<PlaudDeviceBasicSDK.PlaudDeviceModel>",
        "@objc public static func isSupportedDevice(sn: Swift.String?) -> Swift.Bool",
        "@objc public static func isSupportedDevice(_ bleDevice: PlaudBleSDK.BleDevice?) -> Swift.Bool",
        "public func initSDK(userAccessToken: Swift.String, customDomain: Swift.String, extra: [Swift.String : Swift.String] = [:], supportedModels: Swift.Set<PlaudDeviceBasicSDK.PlaudDeviceModel>)",
        "@objc public func initSDK(userAccessToken: Swift.String, customDomain: Swift.String, extra: [Swift.String : Swift.String] = [:])",
        "@objc public enum AudioExportFormat : Swift.Int",
        "case pcm = 0",
        "case mp3 = 1",
        "case wav = 2",
        "case opus = 3",
        "@objc public func exportAudio(sessionId: Swift.Int, outputDir: Swift.String, format: PlaudDeviceBasicSDK.AudioExportFormat, channels: Swift.Int = 1, callback: any PlaudDeviceBasicSDK.AudioExportCallback)",
        "public func exportAudioViaWiFi(sessionId: Swift.Int, outputDir: Swift.String, format: PlaudDeviceBasicSDK.AudioExportFormat, channels: Swift.Int = 1, callback: any PlaudDeviceBasicSDK.AudioExportCallback)"
    ]
    for decl in requiredDeclarations {
        expect(swiftInterface.contains(decl), "Missing SDK declaration in swiftinterface: \(decl)")
    }
}

// MARK: - 2b. Audio Export Format Unit Tests

private func runAudioExportFormatTests() {
    expectEqual(AudioExportFormatOption.defaultFormat, .mp3, "default audio export format is mp3")
    expectEqual(AudioExportFormatOption.allCases, [.mp3, .wav, .opus, .pcm], "allCases contains all 4 SDK formats")

    // Parsing & fallback
    expectEqual(AudioExportFormatOption.from(rawValue: nil), .mp3, "nil falls back to mp3")
    expectEqual(AudioExportFormatOption.from(rawValue: ""), .mp3, "empty falls back to mp3")
    expectEqual(AudioExportFormatOption.from(rawValue: "unknown"), .mp3, "unknown falls back to mp3")
    expectEqual(AudioExportFormatOption.from(rawValue: "mp3"), .mp3, "parses mp3")
    expectEqual(AudioExportFormatOption.from(rawValue: " .MP3 "), .mp3, "parses trimmed/dotted/uppercased mp3")
    expectEqual(AudioExportFormatOption.from(rawValue: "wav"), .wav, "parses wav")
    expectEqual(AudioExportFormatOption.from(rawValue: "OPUS"), .opus, "parses opus")
    expectEqual(AudioExportFormatOption.from(rawValue: ".pcm"), .pcm, "parses pcm")

    // UserDefaults persistence round-trip
    let suiteName = "com.plaud.template.tests.audioExportFormat.\(UUID().uuidString)"
    let defaults = UserDefaults(suiteName: suiteName)!
    defer { defaults.removePersistentDomain(forName: suiteName) }

    expectEqual(AudioExportFormatOption.load(from: defaults), .mp3, "unset UserDefaults returns mp3")
    for option in AudioExportFormatOption.allCases {
        option.save(to: defaults)
        expectEqual(defaults.string(forKey: AudioExportFormatOption.storageKey), option.rawValue, "persists raw value \(option.rawValue)")
        expectEqual(AudioExportFormatOption.load(from: defaults), option, "reloads \(option.rawValue) from UserDefaults")
    }
    defaults.set("flac", forKey: AudioExportFormatOption.storageKey)
    expectEqual(AudioExportFormatOption.load(from: defaults), .mp3, "invalid persisted value falls back to mp3")

    // Non-MP3 transcription guard
    expect(AudioExportFormatOption.isTranscriptionSupported(forPathOrExtension: "mp3"), "mp3 supports transcription")
    expect(AudioExportFormatOption.isTranscriptionSupported(forPathOrExtension: "/tmp/12345.mp3"), "mp3 path supports transcription")
    expectEqual(AudioExportFormatOption.unsupportedTranscriptionMessage(forPathOrExtension: "mp3"), nil, "mp3 has no unsupported transcription error")
    expect(AudioExportFormatOption.isTranscriptionSupported(forPathOrExtension: "opus"), "opus is not blocked by wav/pcm guard")

    expect(!AudioExportFormatOption.isTranscriptionSupported(forPathOrExtension: "wav"), "wav is rejected for transcription")
    expect(!AudioExportFormatOption.isTranscriptionSupported(forPathOrExtension: "/tmp/12345.WAV"), "WAV path is rejected for transcription")
    let wavMsg = AudioExportFormatOption.unsupportedTranscriptionMessage(forPathOrExtension: "wav") ?? ""
    expect(wavMsg.contains("WAV") && wavMsg.contains("MP3"), "wav transcription error explains MP3 is required")

    expect(!AudioExportFormatOption.isTranscriptionSupported(forPathOrExtension: "pcm"), "pcm is rejected for transcription")
    let pcmMsg = AudioExportFormatOption.unsupportedTranscriptionMessage(forPathOrExtension: "/tmp/12345.pcm") ?? ""
    expect(pcmMsg.contains("PCM") && pcmMsg.contains("MP3"), "pcm transcription error explains MP3 is required")

    // Playback support & MIME types
    expect(AudioExportFormatOption.isBuiltInPlaybackSupported(forPathOrExtension: "123.mp3"), "mp3 supports built-in playback")
    expect(AudioExportFormatOption.isBuiltInPlaybackSupported(forPathOrExtension: "123.wav"), "wav supports built-in playback")
    expect(!AudioExportFormatOption.isBuiltInPlaybackSupported(forPathOrExtension: "123.opus"), "opus is unsupported in built-in playback")
    expect(!AudioExportFormatOption.isBuiltInPlaybackSupported(forPathOrExtension: "123.pcm"), "pcm is unsupported in built-in playback")
    expect(AudioExportFormatOption.unsupportedPlaybackMessage(forPathOrExtension: "123.opus").contains("OPUS"), "opus playback error names OPUS")
    expect(AudioExportFormatOption.unsupportedPlaybackMessage(forPathOrExtension: "123.pcm").contains("PCM"), "pcm playback error names PCM")

    expectEqual(AudioExportFormatOption.mimeType(forPathOrExtension: "123.mp3"), "audio/mpeg", "mp3 MIME type")
    expectEqual(AudioExportFormatOption.mimeType(forPathOrExtension: "123.wav"), "audio/wav", "wav MIME type")
    expectEqual(AudioExportFormatOption.mimeType(forPathOrExtension: "123.opus"), "audio/opus", "opus MIME type")
    expectEqual(AudioExportFormatOption.mimeType(forPathOrExtension: "123.ogg"), "audio/ogg", "ogg MIME type")
    expectEqual(AudioExportFormatOption.mimeType(forPathOrExtension: "123.pcm"), "application/octet-stream", "pcm MIME type")
    expectEqual(AudioExportFormatOption.mimeType(forPathOrExtension: "123.unknown"), "audio/*", "fallback MIME type")
}

// MARK: - 3. App Adaptation Contract Tests

private func runAppAdaptationContractTests() {
    let deviceManager = readFile("ios/PlaudTemplateApp/Managers/DeviceManager.swift")
    expect(deviceManager.contains("supportedModels: [.notePro, .notePinS]"), "DeviceManager.swift should pass supportedModels to initSDK")
    expect(deviceManager.contains("PlaudDeviceModel.from(serialNumber: sn)?.displayName"), "DeviceManager.swift should resolve fallback display name via PlaudDeviceModel")
    expect(!deviceManager.contains("sn.hasPrefix(\"881\")"), "DeviceManager.swift must not hardcode 881 prefix check")
    expect(!deviceManager.contains("sn.hasPrefix(\"882\")"), "DeviceManager.swift must not hardcode 882 prefix check")
    expect(!deviceManager.contains("static func isSupportedDevice("), "DeviceManager.swift should not duplicate SDK isSupportedDevice")

    let plaudDevice = readFile("ios/PlaudTemplateApp/Models/PlaudDevice.swift")
    expect(plaudDevice.contains("import PlaudDeviceBasicSDK"), "PlaudDevice.swift should import PlaudDeviceBasicSDK")
    expect(plaudDevice.contains("PlaudDeviceModel.from(serialNumber:"), "PlaudDevice.swift should resolve models via PlaudDeviceModel")
    expect(!plaudDevice.contains("case \"881\""), "PlaudDevice.swift must not switch on hardcoded SN prefix 881")
    expect(!plaudDevice.contains("case \"882\""), "PlaudDevice.swift must not switch on hardcoded SN prefix 882")
    expect(!plaudDevice.contains("case \"883\""), "PlaudDevice.swift must not switch on hardcoded SN prefix 883")

    // Audio Export Format & local Export Audio contracts
    let recordingStore = readFile("ios/PlaudTemplateApp/Storage/RecordingStore.swift")
    expect(recordingStore.contains("var audioExportFormat: AudioExportFormatOption"), "RecordingStore.swift should persist audioExportFormat")

    let settingsVC = readFile("ios/PlaudTemplateApp/UI/Settings/SettingsViewController.swift")
    expect(settingsVC.contains("\"Audio Export Format\""), "SettingsViewController.swift should render Audio Export Format card")
    expect(settingsVC.contains("RecordingStore.shared.audioExportFormat = option"), "SettingsViewController.swift should persist format immediately")

    let syncManager = readFile("ios/PlaudTemplateApp/Managers/SyncManager.swift")
    expect(syncManager.contains("format: exportOption.sdkFormat"), "SyncManager.swift should wire selected AudioExportFormat to BLE and WiFi sync")
    expect(syncManager.contains("file.resolvedLocalURL"), "SyncManager.swift exportAudio should check file.resolvedLocalURL first")
    expect(syncManager.contains("completion(.failure(SyncError.fileNotSynced))"), "SyncManager.swift exportAudio should return SyncError.fileNotSynced when not synced")
    expect(syncManager.contains("case .mp3: return .mp3"), "SyncManager.swift should map mp3 to SDK AudioExportFormat")
    expect(syncManager.contains("case .wav: return .wav"), "SyncManager.swift should map wav to SDK AudioExportFormat")
    expect(syncManager.contains("case .opus: return .opus"), "SyncManager.swift should map opus to SDK AudioExportFormat")
    expect(syncManager.contains("case .pcm: return .pcm"), "SyncManager.swift should map pcm to SDK AudioExportFormat")

    let transcriptionManager = readFile("ios/PlaudTemplateApp/Managers/TranscriptionManager.swift")
    expect(transcriptionManager.contains("unsupportedTranscriptionMessage"), "TranscriptionManager.swift should fail fast on unsupported formats")

    let audioPlayer = readFile("ios/PlaudTemplateApp/UI/FileDetail/AudioPlayerView.swift")
    expect(audioPlayer.contains("isBuiltInPlaybackSupported"), "AudioPlayerView.swift should guard unsupported playback formats")
    expect(audioPlayer.contains("unsupportedPlaybackMessage"), "AudioPlayerView.swift should display clear English message on playback failure")

    let fileDetail = readFile("ios/PlaudTemplateApp/UI/FileDetail/FileDetailViewController.swift")
    expect(fileDetail.contains("activityVC.popoverPresentationController"), "FileDetailViewController.swift should configure popover for iPad share sheet")
}

// MARK: - Runner

@main
enum DeviceModelWhitelistContractTestRunner {
    static func main() {
        runDisplayHelperTests()
        runAudioExportFormatTests()
        runSwiftInterfaceContractTests()
        runAppAdaptationContractTests()

        if failedMessages.isEmpty {
            print("PASS: All \(passedCount) iOS whitelist unit & contract assertions passed.")
            exit(0)
        } else {
            fputs("FAIL: \(failedMessages.count) assertion(s) failed (\(passedCount) passed):\n", stderr)
            for msg in failedMessages {
                fputs("  - \(msg)\n", stderr)
            }
            exit(1)
        }
    }
}
