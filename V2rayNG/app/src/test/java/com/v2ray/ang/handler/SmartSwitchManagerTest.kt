package com.v2ray.ang.handler

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SmartSwitchManagerTest {

    @Test
    fun `moves to the best server when the running one stopped answering`() {
        assertTrue(SmartSwitchManager.shouldSwitch(currentDelay = null, bestDelay = 900, marginMs = 100))
    }

    @Test
    fun `moves only when the best server beats the running one by more than the margin`() {
        assertFalse(SmartSwitchManager.shouldSwitch(currentDelay = 200, bestDelay = 150, marginMs = 100))
        assertTrue(SmartSwitchManager.shouldSwitch(currentDelay = 200, bestDelay = 50, marginMs = 100))
    }
}
