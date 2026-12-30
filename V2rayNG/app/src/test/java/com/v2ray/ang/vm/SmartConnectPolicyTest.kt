package com.v2ray.ang.vm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SmartConnectPolicyTest {

    @Test
    fun `the subscriptions are fetched for a connect only when no update ran just now`() {
        assertTrue(SmartConnectPolicy.updateDue(now = 100_000, lastUpdate = 0, minGapMs = 60_000))
        assertFalse(SmartConnectPolicy.updateDue(now = 100_000, lastUpdate = 50_000, minGapMs = 60_000))
        assertTrue(SmartConnectPolicy.updateDue(now = 100_000, lastUpdate = 40_000, minGapMs = 60_000))
    }

    @Test
    fun `the fastest server is the one with the smallest measured delay`() {
        val delays = mapOf("near" to 180L, "far" to 640L, "mid" to 310L)
        assertEquals("near", SmartConnectPolicy.fastest(delays))
    }

    @Test
    fun `a server that failed its measurement or was never measured is never the fastest`() {
        val delays = mapOf("failed" to -1L, "untested" to 0L, "slow" to 2_000L)
        assertEquals("slow", SmartConnectPolicy.fastest(delays))
    }

    @Test
    fun `nothing is selected when no server answered`() {
        assertNull(SmartConnectPolicy.fastest(mapOf("failed" to -1L, "untested" to 0L)))
        assertNull(SmartConnectPolicy.fastest(emptyMap()))
    }
}
