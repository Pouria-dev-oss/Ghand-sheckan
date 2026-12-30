package com.v2ray.ang.handler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SpeedTestManagerTest {

    @Test
    fun `megabits per second from bytes and elapsed milliseconds`() {
        // 25 MB in 10 s is 20 Mbit/s.
        assertEquals(20.0, SpeedTestManager.mbps(25_000_000, 10_000), 1e-9)
    }

    @Test
    fun `no elapsed time reads as no speed`() {
        assertEquals(0.0, SpeedTestManager.mbps(1_000_000, 0), 1e-9)
    }
}
