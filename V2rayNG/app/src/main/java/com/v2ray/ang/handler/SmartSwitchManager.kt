package com.v2ray.ang.handler

import android.app.Service
import com.v2ray.ang.AppConfig
import com.v2ray.ang.core.CoreServiceManager
import com.v2ray.ang.helper.MessageHelper
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ghand Sheckan: watches the running connection and moves it off a server that stopped working.
 *
 * Every [SWITCH_INTERVAL_MS] the tunnel itself is asked for the delay of the current server, the
 * test URL fetched through the core, see [CoreServiceManager.measureRunningDelay]. A tunnel that
 * answers is left alone: it works, and a server that only looks faster would cost a restart to
 * try. One that fails the measurement [FAILURES_BEFORE_SWITCH] checks in a row is given up, and the
 * connection moves to the best reachable server of the same group, by a TCP connect, the same path
 * the screen uses for a manual switch. A server given up is not returned to until the connection
 * works again, so a dead one is not tried over and over.
 *
 * The loop lives in the daemon process next to [CoreServiceManager], so it keeps working when the
 * screen is closed.
 */
object SmartSwitchManager {

    /** How often the running tunnel is asked whether it still answers. */
    private const val SWITCH_INTERVAL_MS = 10 * 60 * 1000L

    /** How soon the tunnel is asked again when the last check said nothing or failed. */
    private const val RECHECK_SOON_MS = 60 * 1000L

    /** A tunnel must fail this many checks in a row before the connection leaves its server. */
    private const val FAILURES_BEFORE_SWITCH = 2

    /** How many servers are pinged at once. */
    private const val PING_CONCURRENCY = 12

    /** TCP ping timeout per server, in milliseconds. */
    private const val PING_TIMEOUT_MS = 3000

    /** The loop of the current run, a child of the scope the core run owns. */
    private var job: Job? = null

    /** What the loop does after one check: the failures counted so far, the wait before the next one, and whether to switch. */
    internal data class CheckState(val failures: Int, val nextDelayMs: Long, val switchNow: Boolean = false)

    /** Starts, or restarts, the watch for an up and running core, in the core run's [scope]. */
    fun start(service: Service, scope: CoroutineScope) {
        stop()
        job = scope.launch {
            LogUtil.i(AppConfig.TAG, "SmartSwitch: loop started, interval=${SWITCH_INTERVAL_MS / 60000}min")
            var failures = 0
            val givenUp = LinkedHashSet<String>()
            var waitMs = RECHECK_SOON_MS
            while (isActive) {
                delay(waitMs)
                try {
                    val state = checkAndSwitch(service, failures, givenUp)
                    failures = state.failures
                    waitMs = state.nextDelayMs
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "SmartSwitch: check failed: ${e.message}")
                    waitMs = RECHECK_SOON_MS
                }
            }
        }
    }

    /** Stops the loop; called when the core stops, so a dead tunnel tests nothing. */
    fun stop() {
        job?.cancel()
        job = null
    }

    /**
     * What follows one measurement of the running tunnel.
     *
     * @param alive Its delay in milliseconds, negative when the tunnel did not answer, null when nothing could be said.
     * @param failuresSoFar The failed checks in a row before this one.
     */
    internal fun evaluate(alive: Long?, failuresSoFar: Int): CheckState = when {
        alive == null -> CheckState(failuresSoFar, RECHECK_SOON_MS)
        alive >= 0 -> CheckState(0, SWITCH_INTERVAL_MS)
        failuresSoFar + 1 >= FAILURES_BEFORE_SWITCH -> CheckState(0, RECHECK_SOON_MS, switchNow = true)
        else -> CheckState(failuresSoFar + 1, RECHECK_SOON_MS)
    }

    /**
     * The server the connection moves to: the fastest of the reachable ones that was not given up
     * in this outage, null when there is none.
     *
     * @param pinged The reachable servers with their TCP connect time in milliseconds.
     * @param givenUp The servers that failed the running tunnel in this outage.
     */
    internal fun pickReplacement(pinged: Map<String, Long>, givenUp: Set<String>): String? =
        pinged.filterKeys { it !in givenUp }.minByOrNull { it.value }?.key

    /** One check of the running tunnel, and a switch when [evaluate] says so. */
    private suspend fun checkAndSwitch(service: Service, failuresSoFar: Int, givenUp: MutableSet<String>): CheckState {
        val currentGuid = MmkvManager.getSelectServer() ?: return CheckState(0, SWITCH_INTERVAL_MS)
        val current = MmkvManager.decodeServerConfig(currentGuid) ?: return CheckState(0, SWITCH_INTERVAL_MS)

        val alive = CoreServiceManager.measureRunningDelay()
        if (alive != null && alive >= 0) {
            // The connection works; the servers given up before are candidates again.
            givenUp.clear()
            MmkvManager.encodeServerTestDelayMillis(currentGuid, alive)
        }
        val state = evaluate(alive, failuresSoFar)
        if (!state.switchNow) {
            LogUtil.i(AppConfig.TAG, "SmartSwitch: running tunnel ${alive ?: "unknown"}ms, keeping the current server")
            return state
        }

        givenUp += currentGuid
        val group = current.subscriptionId.orEmpty()
        val replacement = pickReplacement(pingGroup(group), givenUp)
        if (replacement == null) {
            LogUtil.i(AppConfig.TAG, "SmartSwitch: no other server reachable, keeping the current one")
            givenUp.clear()
            return CheckState(0, SWITCH_INTERVAL_MS)
        }

        LogUtil.i(
            AppConfig.TAG,
            "SmartSwitch: the running tunnel stopped answering, switching to ${replacement.takeLast(8)}"
        )
        MmkvManager.setSelectServer(replacement)
        MessageHelper.sendMsg2UI(service, AppConfig.MSG_SERVERS_CHANGED, "")
        // The restart picks the newly selected profile up, just like a manual switch on the screen.
        MessageHelper.sendMsg2Service(service, AppConfig.MSG_STATE_RESTART, "")
        return CheckState(0, RECHECK_SOON_MS)
    }

    /** TCP pings every profile of the group; the ones that answered, with their connect time in milliseconds. */
    private suspend fun pingGroup(groupId: String): Map<String, Long> {
        val guids = MmkvManager.decodeServerList(groupId)
        if (guids.isEmpty()) return emptyMap()
        val pingDispatcher = Dispatchers.IO.limitedParallelism(PING_CONCURRENCY)
        val results: List<Pair<String, Long>> = coroutineScope {
            guids.map { guid ->
                async(pingDispatcher) {
                    val profile = MmkvManager.decodeServerConfig(guid) ?: return@async null
                    val host = profile.server.orEmpty()
                    val port = profile.serverPort.orEmpty().toIntOrNull() ?: return@async null
                    if (host.isEmpty() || port <= 0) return@async null
                    val delay = withContext(Dispatchers.IO) {
                        SpeedtestManager.socketConnectTime(host, port, PING_TIMEOUT_MS)
                    }
                    if (delay > 0) guid to delay else null
                }
            }.awaitAll().filterNotNull()
        }
        LogUtil.i(AppConfig.TAG, "SmartSwitch: ${results.size}/${guids.size} servers of the group reachable")
        return results.toMap()
    }
}
