package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.OutboundTrafficStat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TrafficSpeedCalculatorTest {

    @Test
    fun `sums up and down over every outbound but the exit node, per second`() {
        val stats = listOf(
            OutboundTrafficStat(tag = "proxy", direction = AppConfig.DOWNLINK, value = 3_000),
            OutboundTrafficStat(tag = "proxy", direction = AppConfig.UPLINK, value = 1_000),
            OutboundTrafficStat(tag = AppConfig.TAG_DIRECT, direction = AppConfig.DOWNLINK, value = 1_000),
            // The Aether core's second dial: counted nowhere, as the notification does.
            OutboundTrafficStat(tag = AppConfig.TAG_EXIT_NODE, direction = AppConfig.DOWNLINK, value = 9_999),
        )
        val speed = TrafficSpeedCalculator.fromStats(stats, seconds = 2.0)
        assertEquals(2_000, speed.downBytesPerSecond)
        assertEquals(500, speed.upBytesPerSecond)
    }

    @Test
    fun `a non-positive interval reads as no speed`() {
        val stats = listOf(OutboundTrafficStat(tag = "proxy", direction = AppConfig.DOWNLINK, value = 5_000))
        assertEquals(0, TrafficSpeedCalculator.fromStats(stats, seconds = 0.0).downBytesPerSecond)
    }

    @Test
    fun `megabits per second and the on-screen text`() {
        assertEquals(8.0, TrafficSpeedCalculator.mbps(1_000_000), 1e-9)
        assertEquals("—", TrafficSpeedCalculator.format(0))
        assertEquals("8.0 Mbps", TrafficSpeedCalculator.format(1_000_000))
        assertEquals("120 Mbps", TrafficSpeedCalculator.format(15_000_000))
    }
}
