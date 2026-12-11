package com.plaud.template.common

import android.content.SharedPreferences
import sdk.audio.AudioExportFormat

/**
 * User-selectable sync audio export format, aligned 1:1 with SDK [AudioExportFormat] and iOS
 * `AudioExportFormatOption`.
 */
enum class AudioExportFormatOption(
    val rawValue: String,
    val displayName: String,
    val pickerTitle: String,
    val pickerLabel: String,
    val cardSummary: String
) {
    MP3(
        rawValue = "mp3",
        displayName = "MP3",
        pickerTitle = "MP3 (Recommended)",
        pickerLabel = "MP3 (Recommended) · Playback & cloud transcription",
        cardSummary = "MP3 (Recommended) · Playback & cloud transcription"
    ),
    WAV(
        rawValue = "wav",
        displayName = "WAV",
        pickerTitle = "WAV",
        pickerLabel = "WAV · Playback only (no cloud transcription)",
        cardSummary = "WAV · Playback only (not supported for cloud transcription)"
    ),
    OPUS(
        rawValue = "opus",
        displayName = "OPUS",
        pickerTitle = "OPUS",
        pickerLabel = "OPUS · Export only (not playable in built-in player)",
        cardSummary = "OPUS · Export only (not playable in built-in player)"
    ),
    PCM(
        rawValue = "pcm",
        displayName = "PCM",
        pickerTitle = "PCM",
        pickerLabel = "PCM · Export only (no playback or transcription)",
        cardSummary = "PCM · Export only (no built-in playback or transcription)"
    );

    val fileExtension: String
        get() = rawValue

    val mimeType: String
        get() = mimeTypeForPathOrExtension(rawValue)

    fun toSdkFormat(): AudioExportFormat = when (this) {
        MP3 -> AudioExportFormat.MP3
        WAV -> AudioExportFormat.WAV
        OPUS -> AudioExportFormat.OPUS
        PCM -> AudioExportFormat.PCM
    }

    /** Persist selected format to [SharedPreferences]. */
    fun save(prefs: SharedPreferences, key: String = STORAGE_KEY) {
        prefs.edit().putString(key, rawValue).apply()
    }

    companion object {
        val DEFAULT: AudioExportFormatOption = MP3
        const val STORAGE_KEY = "audio_export_format"

        /** Read persisted format from [SharedPreferences] (defaults to [MP3]). */
        fun load(prefs: SharedPreferences, key: String = STORAGE_KEY): AudioExportFormatOption =
            fromRawValue(prefs.getString(key, null))

        /**
         * Parse a stored raw preference value, falling back to [MP3] for null, empty, or unknown values.
         */
        fun fromRawValue(rawValue: String?): AudioExportFormatOption {
            val normalized = rawValue?.trim()?.lowercase()?.removePrefix(".") ?: return DEFAULT
            return values().firstOrNull { it.rawValue == normalized } ?: DEFAULT
        }

        /** Normalize a file path or extension into a bare lowercase extension without leading dot. */
        fun normalizedExtension(pathOrExtension: String): String {
            val trimmed = pathOrExtension.trim()
            if (trimmed.isEmpty()) return ""
            val fileName = trimmed.substringAfterLast('/')
            val ext = if (fileName.contains('.')) {
                fileName.substringAfterLast('.')
            } else {
                fileName
            }
            return ext.lowercase()
        }

        /** Appropriate MIME type for sharing exported audio files via FileProvider. */
        fun mimeTypeForPathOrExtension(pathOrExtension: String): String =
            when (normalizedExtension(pathOrExtension)) {
                "mp3" -> "audio/mpeg"
                "wav" -> "audio/wav"
                "opus" -> "audio/opus"
                "ogg" -> "audio/ogg"
                "pcm" -> "application/octet-stream"
                else -> "audio/*"
            }

        /** Whether the built-in player supports playing a file with this extension (`.mp3` and `.wav`). */
        fun isBuiltInPlaybackSupported(pathOrExtension: String): Boolean {
            val ext = normalizedExtension(pathOrExtension)
            return ext == "mp3" || ext == "wav"
        }

        /** Clear English message shown when built-in playback cannot play a synced audio file. */
        fun unsupportedPlaybackMessage(pathOrExtension: String): String {
            val ext = normalizedExtension(pathOrExtension)
            return if (ext == "opus" || ext == "pcm") {
                "In-app playback is not supported for ${ext.uppercase()} files. Use Export Audio to share, or switch Audio Export Format to MP3 in Settings."
            } else {
                "Unable to play this audio file in the built-in player. Use Export Audio to share it."
            }
        }

        /** Whether the cloud transcription upload API accepts a file with this extension. */
        fun isTranscriptionSupported(pathOrExtension: String): Boolean {
            val ext = normalizedExtension(pathOrExtension)
            return ext != "wav" && ext != "pcm"
        }

        /** Non-null English error message when a file extension is rejected by the cloud transcription API. */
        fun unsupportedTranscriptionMessage(pathOrExtension: String): String? {
            val ext = normalizedExtension(pathOrExtension)
            return when (ext) {
                "wav", "pcm" ->
                    "${ext.uppercase()} is not supported by the cloud transcription API. MP3 is required for cloud transcription — switch Audio Export Format to MP3 in Settings and re-sync."
                else -> null
            }
        }
    }
}
