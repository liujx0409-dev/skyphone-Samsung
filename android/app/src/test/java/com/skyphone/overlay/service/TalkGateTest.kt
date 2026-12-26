package com.skyphone.overlay.service

import com.skyphone.overlay.service.TalkGate.Source.PANEL
import com.skyphone.overlay.service.TalkGate.Source.VOLUME
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TalkGateTest {
    private val gate = TalkGate()

    @Test fun unreadyPressCannotOpenMicOrArmStop() {
        assertFalse(gate.begin(VOLUME, false))
        assertFalse(gate.end())
        assertFalse(gate.shouldClose(stop = true, hangup = false))
    }

    @Test fun repeatsAndOtherInputDoNotStealKey() {
        assertTrue(gate.begin(VOLUME, true))
        assertFalse(gate.begin(VOLUME, true))
        assertFalse(gate.begin(PANEL, true))
        assertFalse(gate.end(PANEL))
        assertTrue(gate.end(VOLUME))
        assertFalse(gate.end(VOLUME))
    }

    @Test fun interruptionAndReconnectRequireNewPress() {
        assertTrue(gate.begin(PANEL, true))
        assertTrue(gate.end())
        assertFalse(gate.end(PANEL))
        assertFalse(gate.begin(VOLUME, false))
        assertTrue(gate.begin(VOLUME, true))
    }

    @Test fun releasePreservesTaskUntilTerminalSignal() {
        assertTrue(gate.begin(VOLUME, true))
        assertFalse(gate.shouldClose(stop = true, hangup = false))
        assertTrue(gate.end(VOLUME))
        assertFalse(gate.shouldClose(stop = false, hangup = false))
        assertTrue(gate.shouldClose(stop = true, hangup = false))
    }

    @Test fun hangupAlwaysStops() {
        assertTrue(gate.shouldClose(false, true))
        assertTrue(gate.begin(PANEL, true))
        assertTrue(gate.shouldClose(false, true))
    }

    @Test fun partialRecoveryCannotReopenMic() {
        assertTrue(gate.begin(VOLUME, true))
        gate.transport("PC", false)
        assertTrue(gate.end())
        gate.transport("ICE", false)
        gate.transport("ICE", true)
        gate.transport("ICE", true)
        assertTrue(gate.interrupted)
        assertFalse(gate.begin(PANEL, true))
        assertFalse(gate.begin(VOLUME, true))
        gate.transport("PC", true)
        assertFalse(gate.interrupted)
        assertFalse(gate.end())
        assertTrue(gate.begin(PANEL, true))
    }

    @Test fun systemKeepsVolumeWhenBusyOrUnready() {
        val key = VolumePress()
        assertFalse(key.down(1, false, { gate.begin(VOLUME, false) }, { error("no owner") }))
        assertFalse(key.down(1, true, { error("held during connect") }, { error("no owner") }))
        assertFalse(key.up(1))
        assertTrue(gate.begin(PANEL, true))
        assertFalse(key.down(2, false, { gate.begin(VOLUME, true) }, { error("panel owns mic") }))
        assertFalse(key.up(2))
        assertTrue(gate.end(PANEL))
    }

    @Test fun heldKeyStaysMutedAcrossTimeoutOrNetworkChange() {
        val key = VolumePress()
        assertTrue(key.down(3, false, { gate.begin(VOLUME, true) }, { error("no owner") }))
        assertTrue(gate.end())
        assertTrue(key.down(3, true, { error("no reopen") }, { error("no release") }))
        assertTrue(key.down(3, false, { error("duplicate down") }, { error("duplicate release") }))
        assertTrue(key.up(3))
        assertFalse(key.up(3))
        assertFalse(gate.end())
    }

    @Test fun staleReleaseCannotMuteNextPress() {
        val key = VolumePress()
        fun press(time: Long) = key.down(time, false,
            { gate.begin(VOLUME, true) }, { assertTrue(gate.end(VOLUME)) })
        assertTrue(press(10))
        assertTrue(press(11))
        assertFalse(key.up(10))
        assertFalse(gate.begin(PANEL, true))
        assertTrue(key.up(11))
        assertTrue(gate.end(VOLUME))
    }
}
