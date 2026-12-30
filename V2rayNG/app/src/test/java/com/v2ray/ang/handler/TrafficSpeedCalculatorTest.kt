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
    fun `a reading splits into proxy and direct bytes as the speed notification shows them`() {
        val stats = listOf(
            OutboundTrafficStat(tag = "proxy", direction = AppConfig.UPLINK, value = 100),
            OutboundTrafficStat(tag = "proxy", direction = AppConfig.DOWNLINK, value = 700),
            OutboundTrafficStat(tag = AppConfig.TAG_DIRECT, direction = AppConfig.UPLINK, value = 20),
            OutboundTrafficStat(tag = AppConfig.TAG_DIRECT, direction = AppConfig.DOWNLINK, value = 30),
            OutboundTrafficStat(tag = AppConfig.TAG_EXIT_NODE, direction = AppConfig.DOWNLINK, value = 5_000),
            OutboundTrafficStat(tag = AppConfig.TAG_BLOCKED, direction = AppConfig.DOWNLINK, value = 5_000),
        )
        val totals = TrafficSpeedCalculator.split(stats)
        assertEquals(TrafficSpeedCalculator.Totals(proxyUplink = 100, proxyDownlink = 700, directUplink = 20, directDownlink = 30), totals)
    }

    @Test
    fun `readings add up for the notification and turn into speeds per second`() {
        val first = TrafficSpeedCalculator.Totals(proxyUplink = 100, proxyDownlink = 300)
        val second = TrafficSpeedCalculator.Totals(directDownlink = 100)
        val sum = first + second
        assertEquals(300, sum.proxyDownlink)
        assertEquals(100, sum.directDownlink)
        val speed = TrafficSpeedCalculator.fromTotals(sum, seconds = 2.0)
        assertEquals(200, speed.downBytesPerSecond)
        assertEquals(50, speed.upBytesPerSecond)
    }

    @Test
    fun `megabits per second and the on-screen text`() {
        assertEquals(8.0, TrafficSpeedCalculator.mbps(1_000_000), 1e-9)
        assertEquals("—", TrafficSpeedCalculator.format(0))
        assertEquals("8.0 Mbps", TrafficSpeedCalculator.format(1_000_000))
        assertEquals("120 Mbps", TrafficSpeedCalculator.format(15_000_000))
    }
}
