package com.plaud.template

import android.content.SharedPreferences
import com.plaud.template.common.AudioExportFormatOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import sdk.audio.AudioExportFormat

class AudioExportFormatTest {

    @Test
    fun defaultFormatIsMp3AndAllFourSdkFormatsAreMapped() {
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.DEFAULT)
        assertEquals("mp3", AudioExportFormatOption.DEFAULT.rawValue)

        assertEquals(
            listOf(
                AudioExportFormatOption.MP3,
                AudioExportFormatOption.WAV,
                AudioExportFormatOption.OPUS,
                AudioExportFormatOption.PCM
            ),
            AudioExportFormatOption.values().toList()
        )

        assertEquals(
            setOf(
                AudioExportFormat.MP3,
                AudioExportFormat.WAV,
                AudioExportFormat.OPUS,
                AudioExportFormat.PCM
            ),
            AudioExportFormat.values().toSet()
        )

        assertEquals(AudioExportFormat.MP3, AudioExportFormatOption.MP3.toSdkFormat())
        assertEquals(AudioExportFormat.WAV, AudioExportFormatOption.WAV.toSdkFormat())
        assertEquals(AudioExportFormat.OPUS, AudioExportFormatOption.OPUS.toSdkFormat())
        assertEquals(AudioExportFormat.PCM, AudioExportFormatOption.PCM.toSdkFormat())

        for (option in AudioExportFormatOption.values()) {
            val sdkFormat = option.toSdkFormat()
            assertEquals(option.fileExtension, sdkFormat.extension.lowercase().removePrefix("."))
        }
    }

    @Test
    fun parsingHandlesAllFormatsCaseSensitivityAndFallback() {
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.fromRawValue(null))
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.fromRawValue(""))
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.fromRawValue("unknown"))
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.fromRawValue("mp3"))
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.fromRawValue(" .MP3 "))
        assertEquals(AudioExportFormatOption.WAV, AudioExportFormatOption.fromRawValue("wav"))
        assertEquals(AudioExportFormatOption.WAV, AudioExportFormatOption.fromRawValue("WAV"))
        assertEquals(AudioExportFormatOption.OPUS, AudioExportFormatOption.fromRawValue("opus"))
        assertEquals(AudioExportFormatOption.OPUS, AudioExportFormatOption.fromRawValue(".OPUS"))
        assertEquals(AudioExportFormatOption.PCM, AudioExportFormatOption.fromRawValue("pcm"))
        assertEquals(AudioExportFormatOption.PCM, AudioExportFormatOption.fromRawValue(" PCM "))
    }

    @Test
    fun sharedPreferencesPersistenceRoundTripsAllFourFormats() {
        val prefs = InMemorySharedPreferences()

        // Default when preference is not set
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.load(prefs))

        for (option in AudioExportFormatOption.values()) {
            option.save(prefs)
            assertEquals(option.rawValue, prefs.getString(AudioExportFormatOption.STORAGE_KEY, null))
            assertEquals(option, AudioExportFormatOption.load(prefs))
        }

        // Invalid persisted value falls back safely to MP3
        prefs.edit().putString(AudioExportFormatOption.STORAGE_KEY, "flac").apply()
        assertEquals(AudioExportFormatOption.MP3, AudioExportFormatOption.load(prefs))
    }

    @Test
    fun transcriptionGuardRejectsWavAndPcmAndAllowsMp3() {
        assertTrue(AudioExportFormatOption.isTranscriptionSupported("mp3"))
        assertTrue(AudioExportFormatOption.isTranscriptionSupported("/data/cache/export/12345.mp3"))
        assertNull(AudioExportFormatOption.unsupportedTranscriptionMessage("mp3"))
        assertNull(AudioExportFormatOption.unsupportedTranscriptionMessage("/data/cache/export/12345.MP3"))

        assertTrue(AudioExportFormatOption.isTranscriptionSupported("opus"))
        assertNull(AudioExportFormatOption.unsupportedTranscriptionMessage("opus"))

        assertFalse(AudioExportFormatOption.isTranscriptionSupported("wav"))
        assertFalse(AudioExportFormatOption.isTranscriptionSupported("/data/cache/export/12345.WAV"))
        val wavMsg = AudioExportFormatOption.unsupportedTranscriptionMessage("wav")
        assertNotNull(wavMsg)
        assertTrue(wavMsg!!.contains("WAV"))
        assertTrue(wavMsg.contains("MP3"))

        assertFalse(AudioExportFormatOption.isTranscriptionSupported("pcm"))
        assertFalse(AudioExportFormatOption.isTranscriptionSupported("/data/cache/export/12345.pcm"))
        val pcmMsg = AudioExportFormatOption.unsupportedTranscriptionMessage("pcm")
        assertNotNull(pcmMsg)
        assertTrue(pcmMsg!!.contains("PCM"))
        assertTrue(pcmMsg.contains("MP3"))
    }

    @Test
    fun playbackSupportAndExportMimeTypesMatchAllFormats() {
        assertTrue(AudioExportFormatOption.isBuiltInPlaybackSupported("12345.mp3"))
        assertTrue(AudioExportFormatOption.isBuiltInPlaybackSupported("12345.wav"))
        assertFalse(AudioExportFormatOption.isBuiltInPlaybackSupported("12345.opus"))
        assertFalse(AudioExportFormatOption.isBuiltInPlaybackSupported("12345.pcm"))

        assertTrue(AudioExportFormatOption.unsupportedPlaybackMessage("12345.opus").contains("OPUS"))
        assertTrue(AudioExportFormatOption.unsupportedPlaybackMessage("12345.pcm").contains("PCM"))

        assertEquals("audio/mpeg", AudioExportFormatOption.mimeTypeForPathOrExtension("12345.mp3"))
        assertEquals("audio/wav", AudioExportFormatOption.mimeTypeForPathOrExtension("12345.wav"))
        assertEquals("audio/opus", AudioExportFormatOption.mimeTypeForPathOrExtension("12345.opus"))
        assertEquals("audio/ogg", AudioExportFormatOption.mimeTypeForPathOrExtension("12345.ogg"))
        assertEquals("application/octet-stream", AudioExportFormatOption.mimeTypeForPathOrExtension("12345.pcm"))
        assertEquals("audio/*", AudioExportFormatOption.mimeTypeForPathOrExtension("12345.unknown"))
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (map[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (map[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = values
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = null
            }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) map.clear()
                for ((k, v) in pending) {
                    if (v == null) map.remove(k) else map[k] = v
                }
            }
        }
    }
}
