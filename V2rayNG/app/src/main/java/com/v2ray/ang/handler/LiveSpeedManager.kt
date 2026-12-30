package com.v2ray.ang.handler

import android.app.Service
import com.v2ray.ang.AppConfig
import com.v2ray.ang.helper.MessageHelper
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference

/**
 * Ghand Sheckan: samples the running core's traffic counters once a second and tells the screen
 * the live up and down speeds, whatever the speed-notification setting says, see [start].
 *
 * Every reading resets the counters, so this loop is the one reader of them while the core runs:
 * the speed notification takes what the readings added up since its last round, see
 * [drainForNotification], instead of reading the core again and taking bytes from the screen.
 *
 * The loop runs in the daemon next to [com.v2ray.ang.core.CoreServiceManager], as a child of the
 * scope that manager owns for the core's run, so it ends with the core and never outlives it.
 */
object LiveSpeedManager {

    /** How often the counters are read. */
    private const val SAMPLE_INTERVAL_MS = 1_000L

    @Volatile
    private var job: Job? = null

    /** What the readings added up since the speed notification last took it. */
    private val forNotification = AtomicReference(TrafficSpeedCalculator.Totals())

    /** Starts, or restarts, the sampling loop in [scope], the core run's own scope. */
    fun start(service: Service, scope: CoroutineScope) {
        stop()
        forNotification.set(TrafficSpeedCalculator.Totals())
        job = scope.launch {
            var lastSampleAt = System.currentTimeMillis()
            while (isActive) {
                delay(SAMPLE_INTERVAL_MS)
                val now = System.currentTimeMillis()
                val seconds = (now - lastSampleAt) / 1000.0
                lastSampleAt = now
                try {
                    val stats = withContext(Dispatchers.IO) {
                        com.v2ray.ang.core.CoreServiceManager.queryAllOutboundTrafficStats()
                    }
                    val totals = TrafficSpeedCalculator.split(stats)
                    forNotification.updateAndGet { it + totals }
                    val speed = TrafficSpeedCalculator.fromTotals(totals, seconds)
                    MessageHelper.sendMsg2UI(service, AppConfig.MSG_TRAFFIC_SPEED, speed)
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "LiveSpeed: sampling failed: ${e.message}")
                }
            }
        }
    }

    /** Stops the loop; called when the core stops, so a dead tunnel reports no speed. */
    fun stop() {
        job?.cancel()
        job = null
    }

    /**
     * The bytes read since the speed notification last asked, and gone from here; null when the
     * loop is not running, so that the notification reads the core itself, as it always did.
     */
    fun drainForNotification(): TrafficSpeedCalculator.Totals? {
        if (job == null) return null
        return forNotification.getAndSet(TrafficSpeedCalculator.Totals())
    }
}
