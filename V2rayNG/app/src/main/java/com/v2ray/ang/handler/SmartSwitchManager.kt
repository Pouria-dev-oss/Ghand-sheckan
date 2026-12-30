package com.v2ray.ang.handler

import android.app.Service
import com.v2ray.ang.AppConfig
import com.v2ray.ang.helper.MessageHelper
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ghand Sheckan: re-tests the servers of the running profile's group every
 * [SWITCH_INTERVAL_MS] while the core is up, and moves the connection to the
 * fastest server when one is meaningfully quicker, or when the current one
 * stopped answering.
 *
 * The loop lives in the daemon process next to [com.v2ray.ang.core.CoreServiceManager],
 * so it keeps working when the screen is closed. A switch stores the new selection
 * and asks the service to restart, the same path the screen uses for a manual switch.
 */
object SmartSwitchManager {

    /** How often every server of the group is re-tested. */
    private const val SWITCH_INTERVAL_MS = 10 * 60 * 1000L

    /**
     * A switch needs the best server to beat the running one by at least this much,
     * so two servers of nearly equal speed do not make the tunnel hop all day.
     */
    private const val SWITCH_MARGIN_MS = 100L

    /** How many servers are pinged at once. */
    private const val PING_CONCURRENCY = 12

    /** TCP ping timeout per server, in milliseconds. */
    private const val PING_TIMEOUT_MS = 3000

    /** The loop of the current run, a child of the scope the core run owns. */
    private var job: Job? = null

    /** Starts, or restarts, the periodic re-test loop for an up and running core, in the core run's [scope]. */
    fun start(service: Service, scope: CoroutineScope) {
        stop()
        job = scope.launch {
            LogUtil.i(AppConfig.TAG, "SmartSwitch: loop started, interval=${SWITCH_INTERVAL_MS / 60000}min")
            while (isActive) {
                delay(SWITCH_INTERVAL_MS)
                try {
                    checkAndSwitch(service)
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "SmartSwitch: check failed: ${e.message}")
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
     * One re-test: TCP pings every usable profile of the running profile's group,
     * and switches to the fastest one when [SWITCH_MARGIN_MS] says so.
     */
    private suspend fun checkAndSwitch(service: Service) {
        val currentGuid = MmkvManager.getSelectServer() ?: return
        val current = MmkvManager.decodeServerConfig(currentGuid) ?: return
        val groupId = current.subscriptionId

        val guids = MmkvManager.decodeServerList(groupId)
        if (guids.size < 2) return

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

        LogUtil.i(AppConfig.TAG, "SmartSwitch: ${results.size}/${guids.size} servers reachable")

        val best = results.minByOrNull { it.second } ?: run {
            LogUtil.i(AppConfig.TAG, "SmartSwitch: no server reachable, keeping the current one")
            return
        }
        val bestGuid = best.first
        if (bestGuid == currentGuid) return

        val currentDelay = results.firstOrNull { it.first == currentGuid }?.second
        if (!shouldSwitch(currentDelay, best.second, SWITCH_MARGIN_MS)) {
            LogUtil.i(
                AppConfig.TAG,
                "SmartSwitch: current ${currentDelay}ms, best ${best.second}ms, within margin, no switch"
            )
            return
        }

        LogUtil.i(
            AppConfig.TAG,
            "SmartSwitch: switching from ${currentDelay ?: -1}ms to ${best.second}ms (${bestGuid.takeLast(8)})"
        )
        MmkvManager.setSelectServer(bestGuid)
        MessageHelper.sendMsg2UI(service, AppConfig.MSG_SERVERS_CHANGED, "")
        // The restart picks the newly selected profile up, just like a manual switch on the screen.
        MessageHelper.sendMsg2Service(service, AppConfig.MSG_STATE_RESTART, "")
    }

    /**
     * Whether the connection moves to the best server: when the running one stopped answering
     * ([currentDelay] null), or when the best one beats it by more than [marginMs].
     */
    internal fun shouldSwitch(currentDelay: Long?, bestDelay: Long, marginMs: Long = SWITCH_MARGIN_MS): Boolean =
        currentDelay == null || bestDelay + marginMs < currentDelay
}
