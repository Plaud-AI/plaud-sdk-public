package com.plaud.template.managers

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.plaud.template.common.AppLog
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import sdk.PlaudDeviceAgent
import com.plaud.template.models.RecordingState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Recording state manager, built on the GA facade sdk.PlaudDeviceAgent.
 * Control commands go through the facade; state updates are driven by the facade's
 * bleRecordStart/Stop/Pause/Resume callbacks (forwarded by DeviceManager), with a
 * getState-based fallback in case a device response is missed.
 */
class RecordingManager private constructor() : RecordingManagerProtocol {

    companion object {
        private const val TAG = "RecordingManager"

        @Volatile
        private var instance: RecordingManager? = null

        val shared: RecordingManager
            get() = instance ?: synchronized(this) {
                instance ?: RecordingManager().also { instance = it }
            }
    }

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())

    // MARK: - StateFlow

    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    override val state: StateFlow<RecordingState> = _state.asStateFlow()

    private val _waveformLevel = MutableStateFlow(0f)
    override val waveformLevel: StateFlow<Float> = _waveformLevel.asStateFlow()

    private val currentSessionId get() = _state.value.currentSessionId ?: -1L

    @Volatile
    private var latestLevel: Float = 0f

    private var waveformRunnable: Runnable? = null

    // MARK: - Recording control commands

    /**
     * The facade routes device responses to bleRecordStart/Stop/Pause/Resume on the global
     * listener. If a response is missed (some firmware only answers the direct request), fall
     * back to a device state query so the UI never gets stuck.
     */
    private fun scheduleStateFallback(expectIdle: Boolean) {
        scope.launch {
            delay(1_500)
            val idle = _state.value is RecordingState.Idle
            if (idle != expectIdle) DeviceManager.shared.refreshRecordState()
        }
    }

    override fun startRecord() {
        try {
            PlaudDeviceAgent.startRecord(scene = 0)
            scheduleStateFallback(expectIdle = false)
        } catch (e: Exception) {
            AppLog.e(TAG, "startRecord failed", e)
        }
    }

    override fun stopRecord() {
        try {
            PlaudDeviceAgent.stopRecord(scene = 0)
            scheduleStateFallback(expectIdle = true)
        } catch (e: Exception) {
            AppLog.e(TAG, "stopRecord failed", e)
        }
    }

    override fun pauseRecord() {
        val sid = currentSessionId
        if (sid < 0) { AppLog.w(TAG, "pauseRecord: no active session"); return }
        try {
            PlaudDeviceAgent.pauseRecord(sid, scene = 0)
        } catch (e: Exception) {
            AppLog.e(TAG, "pauseRecord failed", e)
        }
    }

    override fun resumeRecord() {
        val sid = currentSessionId
        if (sid < 0) { AppLog.w(TAG, "resumeRecord: no active session"); return }
        try {
            PlaudDeviceAgent.resumeRecord(sid, scene = 0)
        } catch (e: Exception) {
            AppLog.e(TAG, "resumeRecord failed", e)
        }
    }

    // MARK: - Internal callbacks (forwarded by DeviceManager)

    fun handleRecordStart(sessionId: Long, restored: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        scope.launch {
            // A duplicate start must not reset the clock or unpause an existing session.
            if (_state.value.currentSessionId == sessionId) return@launch
            _state.value = if (restored) RecordingState.restored(sessionId, System.currentTimeMillis(), now)
                           else RecordingState.Recording(sessionId, now)
            startWaveformTimer()
        }
    }

    fun handleRecordStop(sessionId: Long) {
        scope.launch {
            val active = _state.value.currentSessionId ?: return@launch
            if (sessionId > 0 && sessionId != active) return@launch
            stopWaveformTimer()
            _state.value = RecordingState.Idle

            delay(1000)
            // Auto-sync when recording ends: download when Auto-Sync is on (showing the banner), otherwise just silently refresh the list
            // Mirrors iOS: trigger the sync flow after stopping recording
            if (com.plaud.template.storage.RecordingStore.isAutoSyncEnabled) {
                SyncManager.shared.startSync()
            } else {
                SyncManager.shared.fetchFileList()
            }
        }
    }

    fun handleRecordPause(sessionId: Long) {
        val now = SystemClock.elapsedRealtime()
        scope.launch {
            _state.value = _state.value.pause(sessionId, now)
        }
    }

    fun handleRecordResume(sessionId: Long, status: Int) {
        val now = SystemClock.elapsedRealtime()
        scope.launch {
            _state.value = _state.value.resume(sessionId, status, now)
        }
    }

    fun handlePcmData(pcmData: ByteArray) {
        if (pcmData.size < 2) return
        var sumSquares = 0.0
        val sampleCount = pcmData.size / 2
        for (i in 0 until sampleCount) {
            val low = pcmData[i * 2].toInt() and 0xFF
            val high = pcmData[i * 2 + 1].toInt()
            val sample = (high shl 8) or low
            sumSquares += (sample * sample).toDouble()
        }
        val rms = sqrt(sumSquares / sampleCount)
        latestLevel = min(1f, max(0f, (rms / 32768.0).toFloat() * 3f))
    }

    // MARK: - Waveform timer

    private fun startWaveformTimer() {
        stopWaveformTimer()
        val runnable = object : Runnable {
            override fun run() {
                _waveformLevel.value = latestLevel
                handler.postDelayed(this, 100)
            }
        }
        waveformRunnable = runnable
        handler.postDelayed(runnable, 100)
    }

    private fun stopWaveformTimer() {
        waveformRunnable?.let { handler.removeCallbacks(it) }
        waveformRunnable = null
        latestLevel = 0f
        _waveformLevel.value = 0f
    }
}
