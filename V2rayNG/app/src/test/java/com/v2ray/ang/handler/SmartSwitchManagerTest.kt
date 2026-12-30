package com.v2ray.ang.handler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SmartSwitchManagerTest {

    @Test
    fun `a tunnel that answers keeps its server and is asked again in ten minutes`() {
        val state = SmartSwitchManager.evaluate(alive = 420, failuresSoFar = 1)
        assertEquals(0, state.failures)
        assertEquals(10 * 60 * 1000L, state.nextDelayMs)
        assertFalse(state.switchNow)
    }

    @Test
    fun `a tunnel nobody could measure says nothing and is asked again soon`() {
        val state = SmartSwitchManager.evaluate(alive = null, failuresSoFar = 1)
        assertEquals(1, state.failures)
        assertEquals(60 * 1000L, state.nextDelayMs)
        assertFalse(state.switchNow)
    }

    @Test
    fun `one failed check is not enough to leave a working-looking server`() {
        val state = SmartSwitchManager.evaluate(alive = -1, failuresSoFar = 0)
        assertEquals(1, state.failures)
        assertEquals(60 * 1000L, state.nextDelayMs)
        assertFalse(state.switchNow)
    }

    @Test
    fun `two failed checks in a row move the connection`() {
        val state = SmartSwitchManager.evaluate(alive = -1, failuresSoFar = 1)
        assertEquals(0, state.failures)
        assertEquals(60 * 1000L, state.nextDelayMs)
        assertTrue(state.switchNow)
    }

    @Test
    fun `the replacement is the fastest reachable server that was not given up`() {
        val pinged = mapOf("slow" to 900L, "given-up" to 40L, "quick" to 120L)
        assertEquals("quick", SmartSwitchManager.pickReplacement(pinged, givenUp = setOf("given-up")))
    }

    @Test
    fun `no replacement when every reachable server was given up`() {
        assertNull(SmartSwitchManager.pickReplacement(mapOf("a" to 10L, "b" to 20L), givenUp = setOf("a", "b")))
        assertNull(SmartSwitchManager.pickReplacement(emptyMap(), givenUp = emptySet()))
    }
}
