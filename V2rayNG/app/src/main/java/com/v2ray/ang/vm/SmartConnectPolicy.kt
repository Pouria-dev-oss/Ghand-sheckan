package com.v2ray.ang.vm

/**
 * Ghand Sheckan: the decisions of the smart connect, pure, so they are a JVM test away from the
 * screen; see MainViewModel.smartConnect.
 */
internal object SmartConnectPolicy {

    /**
     * Whether the subscriptions are fetched before a connect: not when an update ran within
     * [minGapMs] of [now], as one on the app's opening did.
     */
    fun updateDue(now: Long, lastUpdate: Long, minGapMs: Long): Boolean = now - lastUpdate >= minGapMs

    /**
     * The guid of the fastest server among the delays a test measured; a server the test failed,
     * zero or negative, is never the answer, and neither is one it did not reach.
     */
    fun fastest(delays: Map<String, Long>): String? =
        delays.filterValues { it > 0L }.minByOrNull { it.value }?.key
}
