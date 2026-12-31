package com.plaud.template

import com.plaud.template.managers.BatteryRead
import com.plaud.template.managers.BleSession
import com.plaud.template.models.DeviceConnectionState as Link
import com.plaud.template.models.FirmwareUpdateUiState.Phase
import com.plaud.template.models.RecordingState as Rec
import com.plaud.template.models.ScannedDevice
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RecoveryRegressionTest {
    private val link = BleSession()
    private fun allowed(state: Link = Link.Disconnected, held: Boolean = false,
                        paired: Boolean = true, phase: Phase? = null, recovery: Boolean = false) =
        link.mayRescan(state, held, paired, phase, recovery)

    @Test fun radioCycleOnlyStartsOneRetry() {
        val old = link.generation
        assertTrue(link.powerDown())
        assertFalse(link.powerDown())
        assertEquals(old + 1, link.generation)
        assertFalse(allowed())
        assertTrue(link.powerUp() && allowed())
        assertFalse(link.powerUp() && allowed())
    }

    @Test fun offWithoutTurningOffAlsoInvalidatesWork() {
        link.powerDown()
        assertFalse(allowed(Link.Failed("off")))
        link.powerUp()
        val atRetry = link.generation
        link.invalidate()
        assertNotEquals(atRetry, link.generation)
        assertTrue(allowed(Link.Failed("previous attempt")))
    }

    @Test fun powerOnRespectsUserDisconnectAndUnpair() {
        link.powerDown(); link.powerUp()
        assertFalse(allowed(held = true))
        assertFalse(allowed(paired = false))
        assertTrue(allowed())
    }

    @Test fun noOverlapWithScanConnectOrActiveLink() {
        assertFalse(allowed(Link.Scanning))
        assertFalse(allowed(Link.Connecting(ScannedDevice(name = "Test", serialNumber = "test", rssi = -50))))
        assertFalse(allowed(Link.Connected))
    }

    @Test fun noScanDuringOtaOrRecovery() {
        for (phase in listOf(Phase.DOWNLOADING, Phase.INSTALLING, Phase.RESTARTING)) {
            assertFalse(allowed(phase = phase))
        }
        assertFalse(allowed(recovery = true))
    }

    @Test fun resumeUsesOnlyAccumulatedTimeNotEpoch() {
        val id = 1798602353L
        val paused = Rec.Recording(id, 1000L).pause(id, 15000L)
        assertEquals(14000L, paused.elapsedMs(55000L))
        val resumed = paused.resume(id, 0, 55000L)
        assertEquals(15000L, resumed.elapsedMs(56000L))
        assertEquals("00:00:15", resumed.timerText(56000L).map { if (it.isDigit()) it.digitToInt().digitToChar() else it }.joinToString(""))
    }

    @Test fun multiplePausesKeepFractionalSeconds() {
        val state = Rec.Recording(8, 0).pause(8, 650).resume(8, 0, 3000)
            .pause(8, 3700).resume(8, 0, 10500)
        assertEquals(1350L, state.elapsedMs(10500))
        assertEquals(1850L, state.elapsedMs(11000))
    }

    @Test fun foreignFailedAndDuplicateCallbacksCannotResetTheClock() {
        val active = Rec.Recording(12, 1000)
        assertSame(active, active.pause(13, 4000))
        val paused = active.pause(12, 4000)
        assertSame(paused, paused.pause(12, 4100))
        assertSame(paused, paused.resume(12, 1, 4200))
        assertSame(paused, paused.resume(13, 0, 4300))
        val resumed = paused.resume(12, 0, 4400)
        assertSame(resumed, resumed.resume(12, 0, 6000))
        assertSame(Rec.Idle, Rec.Idle.resume(12, 0, 7000))
    }

    @Test fun restoreRejectsZeroFutureAndImplausibleSessionAnchors() {
        val wall = 1798602385000L
        for (id in listOf(0L, -1L, 15L, wall / 1000 + 10, wall, Long.MAX_VALUE)) {
            assertEquals(0L, Rec.restored(id, wall, 200).elapsedMs(200))
        }
        assertEquals(33000L, Rec.restored(1798602353L, wall, 200).elapsedMs(1200))
    }

    @Test fun realZeroIsNotUnknown() {
        assertFalse(BatteryRead.valid(BatteryRead.UNKNOWN))
        assertFalse(BatteryRead.valid(101))
        assertTrue(BatteryRead.valid(0))
        assertTrue(BatteryRead.valid(100))
    }

    @Test fun batteryRetriesBoundedWhenCacheRemainsEmpty() = runBlocking {
        var reads = 0
        var elapsed = 0L
        BatteryRead.retry({ elapsed += it }, { true }, { reads++ })
        assertEquals(5, reads)
        assertEquals(15500L, elapsed)
    }

    @Test fun batteryCallbackWinsEvenWhileWaiting() = runBlocking {
        var level = BatteryRead.UNKNOWN
        BatteryRead.retry({ level = 0 }, { !BatteryRead.valid(level) }, { fail("read after callback") })
        BatteryRead.retry({ fail("already known") }, { !BatteryRead.valid(level) }, { fail("already known") })
    }

    @Test fun batteryRetriesStopOnFirstValidReading() = runBlocking {
        var level = BatteryRead.UNKNOWN
        var reads = 0
        BatteryRead.retry({}, { !BatteryRead.valid(level) }, { if (++reads == 2) level = 27 })
        assertEquals(2, reads)
        assertEquals(27, level)
    }

    @Test fun switchOrDisconnectCancelsPendingReadEvenForSameDevice() = runBlocking {
        val before = link.generation
        BatteryRead.retry({ link.invalidate() }, { before == link.generation }, { fail("stale read") })
        val next = link.generation
        BatteryRead.retry({ link.powerDown() }, { next == link.generation }, { fail("read while off") })
    }
}
