import Foundation

/// User-selectable sync audio export format, aligned 1:1 with SDK `AudioExportFormat`.
enum AudioExportFormatOption: String, CaseIterable, Equatable {
    case mp3 = "mp3"
    case wav = "wav"
    case opus = "opus"
    case pcm = "pcm"

    static let defaultFormat: AudioExportFormatOption = .mp3
    static let storageKey = "audioExportFormat"

    /// Parse a stored raw preference value, falling back to `.mp3` for nil, empty, or unknown values.
    static func from(rawValue: String?) -> AudioExportFormatOption {
        guard let normalized = rawValue?
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .lowercased()
            .trimmingCharacters(in: CharacterSet(charactersIn: ".")),
            let option = AudioExportFormatOption(rawValue: normalized) else {
            return defaultFormat
        }
        return option
    }

    /// Read persisted format from `UserDefaults` (defaults to `.mp3`).
    static func load(from defaults: UserDefaults = .standard, key: String = storageKey) -> AudioExportFormatOption {
        from(rawValue: defaults.string(forKey: key))
    }

    /// Persist selected format to `UserDefaults`.
    func save(to defaults: UserDefaults = .standard, key: String = storageKey) {
        defaults.set(rawValue, forKey: key)
    }

    /// Short uppercase format name ("MP3", "WAV", "OPUS", "PCM").
    var displayName: String {
        rawValue.uppercased()
    }

    /// File extension produced by the SDK exporter.
    var fileExtension: String {
        rawValue
    }

    /// Option label shown in the Settings format picker.
    var pickerTitle: String {
        switch self {
        case .mp3: return "MP3 (Recommended)"
        case .wav: return "WAV"
        case .opus: return "OPUS"
        case .pcm: return "PCM"
        }
    }

    /// Concise guidance shown on the Settings card subtitle.
    var cardSummary: String {
        switch self {
        case .mp3: return "MP3 (Recommended) · Playback & cloud transcription"
        case .wav: return "WAV · Playback only (not supported for cloud transcription)"
        case .opus: return "OPUS · Export only (not playable in built-in player)"
        case .pcm: return "PCM · Export only (no built-in playback or transcription)"
        }
    }

    /// MIME type for sharing exported audio files.
    var mimeType: String {
        Self.mimeType(forPathOrExtension: rawValue)
    }

    /// Normalize a path or extension string into a bare lowercase extension without leading dot.
    static func normalizedExtension(from pathOrExtension: String) -> String {
        let trimmed = pathOrExtension.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return "" }
        let ext: String
        if trimmed.contains("/") || trimmed.contains(".") {
            let pathExt = (trimmed as NSString).pathExtension
            ext = pathExt.isEmpty ? trimmed.trimmingCharacters(in: CharacterSet(charactersIn: ".")) : pathExt
        } else {
            ext = trimmed
        }
        return ext.lowercased()
    }

    /// MIME type for an audio file path or extension.
    static func mimeType(forPathOrExtension value: String) -> String {
        switch normalizedExtension(from: value) {
        case "mp3": return "audio/mpeg"
        case "wav": return "audio/wav"
        case "opus": return "audio/opus"
        case "ogg": return "audio/ogg"
        case "pcm": return "application/octet-stream"
        default: return "audio/*"
        }
    }

    /// Whether the built-in player supports playing a file with this extension (`.mp3` and `.wav`).
    static func isBuiltInPlaybackSupported(forPathOrExtension value: String) -> Bool {
        let ext = normalizedExtension(from: value)
        return ext == "mp3" || ext == "wav"
    }

    /// User-facing English message explaining why built-in playback is unavailable for the given file.
    static func unsupportedPlaybackMessage(forPathOrExtension value: String) -> String {
        let ext = normalizedExtension(from: value)
        if ext == "opus" || ext == "pcm" {
            return "In-app playback is not supported for \(ext.uppercased()) files. Use Export Audio to share, or switch Audio Export Format to MP3 in Settings."
        }
        return "Unable to play this audio file in the built-in player. Use Export Audio to share it."
    }

    /// Whether the cloud transcription upload API accepts a file with this extension.
    static func isTranscriptionSupported(forPathOrExtension value: String) -> Bool {
        let ext = normalizedExtension(from: value)
        return ext != "wav" && ext != "pcm"
    }

    /// Non-nil English error message when a file extension is rejected by the cloud transcription API.
    static func unsupportedTranscriptionMessage(forPathOrExtension value: String) -> String? {
        let ext = normalizedExtension(from: value)
        guard ext == "wav" || ext == "pcm" else { return nil }
        return "\(ext.uppercased()) is not supported by the cloud transcription API. MP3 is required for cloud transcription — switch Audio Export Format to MP3 in Settings and re-sync."
    }

    /// Guidance shown in the Settings picker.
    static let pickerMessage =
        "Applies to future BLE and WiFi syncs.\nMP3 supports in-app playback and cloud transcription. WAV cannot be transcribed by the cloud API. OPUS and PCM cannot be played in the built-in player."
}
