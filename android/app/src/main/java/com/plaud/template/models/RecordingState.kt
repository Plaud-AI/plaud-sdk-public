package com.plaud.template.models

/** All running intervals use SystemClock.elapsedRealtime(), never the wall clock. */
sealed class RecordingState {
    object Idle : RecordingState()
    data class Recording(val sessionId: Long, val runningSinceMs: Long, val carriedMs: Long = 0L) : RecordingState()
    data class Paused(val sessionId: Long, val carriedMs: Long) : RecordingState()

    val isActive: Boolean get() = this !is Idle
    val currentSessionId: Long?
        get() = when (this) {
            is Recording -> sessionId
            is Paused -> sessionId
            is Idle -> null
        }

    fun elapsedMs(now: Long): Long = when (this) {
        is Recording -> carriedMs + (now - runningSinceMs).coerceAtLeast(0L)
        is Paused -> carriedMs
        is Idle -> 0L
    }

    fun timerText(now: Long): String {
        val seconds = elapsedMs(now) / 1000
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    }

    fun pause(id: Long, now: Long): RecordingState =
        if (this is Recording && sessionId == id) Paused(id, elapsedMs(now)) else this

    // RecordResumeRsp.startTime is optional, with no guaranteed units. Only use saved time.
    fun resume(id: Long, status: Int, now: Long): RecordingState =
        if (this is Paused && sessionId == id && status == 0) Recording(id, now, carriedMs) else this

    companion object {
        /** Only approximate a session already running when the app first attaches. */
        fun restored(id: Long, wallMs: Long, now: Long): Recording {
            val wallSeconds = wallMs / 1000
            val estimate = if (id > 0 && id in (wallSeconds - 86_400)..wallSeconds) wallMs - id * 1000 else 0L
            return Recording(id, now, estimate)
        }
    }
}
