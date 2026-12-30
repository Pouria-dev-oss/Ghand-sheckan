package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.OutboundTrafficStat
import com.v2ray.ang.dto.TrafficSpeed
import kotlin.math.roundToLong

/**
 * Ghand Sheckan: turns one reading of the core's outbound traffic counters into the speeds the
 * screen shows. Pure, so the sums and the per-second math are a JVM test away from the daemon.
 */
object TrafficSpeedCalculator {

    /** The counter values of every outbound since the last reading, by tag and direction. */
    fun fromStats(stats: List<OutboundTrafficStat>, seconds: Double): TrafficSpeed {
        if (seconds <= 0.0) return TrafficSpeed()
        var up = 0L
        var down = 0L
        stats.forEach { stat ->
            if (stat.tag == AppConfig.TAG_EXIT_NODE) return@forEach
            when (stat.direction) {
                AppConfig.UPLINK -> up += stat.value
                AppConfig.DOWNLINK -> down += stat.value
            }
        }
        return TrafficSpeed(
            upBytesPerSecond = (up / seconds).roundToLong(),
            downBytesPerSecond = (down / seconds).roundToLong(),
        )
    }

    /** Megabits per second, one decimal, of a bytes-per-second rate; what the screen prints. */
    fun mbps(bytesPerSecond: Long): Double = bytesPerSecond * 8 / 1_000_000.0

    /** The on-screen text of a rate: "48.2 Mbps", or "—" before anything moved. */
    fun format(bytesPerSecond: Long): String {
        if (bytesPerSecond <= 0L) return "—"
        val mbps = mbps(bytesPerSecond)
        return if (mbps >= 100.0) "${mbps.toInt()} Mbps" else "${"%.1f".format(mbps)} Mbps"
    }
}
