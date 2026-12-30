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

    /** The bytes of one reading, split as the speed notification shows them: through the proxy, or direct. */
    data class Totals(
        val proxyUplink: Long = 0,
        val proxyDownlink: Long = 0,
        val directUplink: Long = 0,
        val directDownlink: Long = 0,
    ) {
        operator fun plus(other: Totals) = Totals(
            proxyUplink = proxyUplink + other.proxyUplink,
            proxyDownlink = proxyDownlink + other.proxyDownlink,
            directUplink = directUplink + other.directUplink,
            directDownlink = directDownlink + other.directDownlink,
        )
    }

    /**
     * The counter values of every outbound since the last reading, by tag and direction, as the
     * speeds of one interval: everything that moved counts, proxy or direct; the exit node of an
     * Aether session is the same bytes dialled a second time and counts nowhere.
     */
    fun fromStats(stats: List<OutboundTrafficStat>, seconds: Double): TrafficSpeed =
        fromTotals(split(stats), seconds)

    /** The speeds of one interval from the bytes that moved in it; nothing for an empty interval. */
    fun fromTotals(totals: Totals, seconds: Double): TrafficSpeed {
        if (seconds <= 0.0) return TrafficSpeed()
        return TrafficSpeed(
            upBytesPerSecond = ((totals.proxyUplink + totals.directUplink) / seconds).roundToLong(),
            downBytesPerSecond = ((totals.proxyDownlink + totals.directDownlink) / seconds).roundToLong(),
        )
    }

    /**
     * One reading split by where its bytes went, the split of the speed notification: the direct
     * outbound, and every other outbound as proxy traffic. The exit node is left out, and so is the
     * blocked outbound, whose counters never move.
     */
    fun split(stats: List<OutboundTrafficStat>): Totals {
        var proxyUplink = 0L
        var proxyDownlink = 0L
        var directUplink = 0L
        var directDownlink = 0L
        stats.forEach { stat ->
            if (stat.tag == AppConfig.TAG_EXIT_NODE || stat.tag == AppConfig.TAG_BLOCKED) return@forEach
            val uplink = stat.direction == AppConfig.UPLINK
            val downlink = stat.direction == AppConfig.DOWNLINK
            if (stat.tag == AppConfig.TAG_DIRECT) {
                if (uplink) directUplink += stat.value
                if (downlink) directDownlink += stat.value
            } else {
                if (uplink) proxyUplink += stat.value
                if (downlink) proxyDownlink += stat.value
            }
        }
        return Totals(proxyUplink, proxyDownlink, directUplink, directDownlink)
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
