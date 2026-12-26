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
}
