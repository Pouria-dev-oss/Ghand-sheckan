package com.v2ray.ang.handler

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreServiceManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.delay
import com.v2ray.ang.extension.toSpeedString
import com.v2ray.ang.helper.NotificationHelper
import com.v2ray.ang.ui.mobile.main.MainActivity
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object NotificationManager {
    private const val NOTIFICATION_ID = 1
    private const val NOTIFICATION_PENDING_INTENT_CONTENT = 0
    private const val NOTIFICATION_PENDING_INTENT_STOP_V2RAY = 1
    private const val NOTIFICATION_PENDING_INTENT_RESTART_V2RAY = 2
    private const val QUERY_INTERVAL_MS = 3000L

    private var lastQueryTime = 0L
    private var mBuilder: NotificationCompat.Builder? = null
    private var speedNotificationJob: Job? = null
    private var mNotificationManager: NotificationManager? = null
    private var statusLine: String? = null
    private var lastSpeedLine: String? = null
    private var connectionIconRes: Int = R.drawable.ic_stat_direct
    private var serverName: String? = null

    /**
     * Ghand Sheckan: what the notification says about the connection. The status-bar glyph the
     * service picks stands for one of these, so the title, the text and the color always agree
     * with the icon, and the first word of the title tells the state from across the room.
     */
    internal enum class State(@StringRes val titleRes: Int, @StringRes val textRes: Int, val color: Int) {
        Connected(R.string.notification_title_connected, R.string.notification_text_connected, 0xFF7CE4B7.toInt()),
        Connecting(R.string.notification_title_connecting, R.string.notification_text_connecting, 0xFFE8D3A4.toInt()),
        NoInternet(R.string.notification_title_no_internet, R.string.notification_text_no_internet, 0xFFFF7A90.toInt()),
        Stopped(R.string.notification_title_stopped, R.string.notification_text_stopped, 0xFFB9CBE0.toInt()),
    }

    /** The state the status-bar glyph stands for; any other glyph is the stopped state. */
    internal fun stateFor(iconRes: Int): State = when (iconRes) {
        R.drawable.ic_stat_proxy -> State.Connected
        R.drawable.ic_stat_name -> State.Connecting
        R.drawable.ic_stat_name_black -> State.NoInternet
        else -> State.Stopped
    }

    /** Updates the persistent status-bar glyph, and the words and color that go with it. */
    fun setConnectionState(iconRes: Int) {
        connectionIconRes = iconRes
        refresh()
    }

    /**
     * Shows a line in place of the state's text while the running profile cannot carry traffic
     * yet; pass null once it can. The Aether warm-up uses it, since Xray is up before the tunnel
     * behind it is.
     */
    fun setStatusLine(text: String?) {
        statusLine = text
        refresh()
    }

    /** Writes the state, the server and the speed onto the notification and shows it again. */
    private fun refresh() {
        val builder = mBuilder ?: return
        val service = getService() ?: return
        val state = stateFor(connectionIconRes)
        val server = serverName ?: service.getString(R.string.app_name)
        val text = statusLine ?: service.getString(state.textRes)
        val speed = lastSpeedLine
        builder.setSmallIcon(connectionIconRes)
            .setContentTitle(service.getString(state.titleRes, server))
            .setContentText(if (speed == null) text else "$text  $speed")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(listOfNotNull(text, speed).joinToString("\n"))
                    .setSummaryText(service.getString(R.string.notification_summary))
            )
            .setSubText(service.getString(R.string.notification_summary))
            .setColor(state.color)
            .setColorized(true)
        getNotificationManager()?.notify(NOTIFICATION_ID, builder.build())
    }

    /**
     * Starts the speed notification.
     * @param currentConfig The current profile configuration.
     */
    fun startSpeedNotification() {
        if (MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) != true) return
        if (speedNotificationJob != null || CoreServiceManager.isRunning() == false) return

        var lastZeroSpeed = false

        speedNotificationJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                lastZeroSpeed = updateSpeedNotificationOnce(lastZeroSpeed)
                delay(QUERY_INTERVAL_MS)
            }
        }
    }

    /**
     * Shows the notification.
     * @param currentConfig The current profile configuration.
     */
    fun showNotification(currentConfig: ProfileItem?) {
        val service = getService() ?: return

        connectionIconRes = R.drawable.ic_stat_name
        serverName = currentConfig?.remarks
        statusLine = null
        lastSpeedLine = null
        // Reset last query time to avoid querying stats too soon after showing the notification
        lastQueryTime = System.currentTimeMillis()

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        val startMainIntent = Intent(service, MainActivity::class.java)
        val contentPendingIntent = PendingIntent.getActivity(service, NOTIFICATION_PENDING_INTENT_CONTENT, startMainIntent, flags)

        val stopV2RayIntent = Intent(AppConfig.BROADCAST_ACTION_SERVICE)
        stopV2RayIntent.`package` = AppConfig.ANG_PACKAGE
        stopV2RayIntent.putExtra("key", AppConfig.MSG_STATE_STOP)
        val stopV2RayPendingIntent = PendingIntent.getBroadcast(service, NOTIFICATION_PENDING_INTENT_STOP_V2RAY, stopV2RayIntent, flags)

        val restartV2RayIntent = Intent(AppConfig.BROADCAST_ACTION_SERVICE)
        restartV2RayIntent.`package` = AppConfig.ANG_PACKAGE
        restartV2RayIntent.putExtra("key", AppConfig.MSG_STATE_RESTART)
        val restartV2RayPendingIntent = PendingIntent.getBroadcast(service, NOTIFICATION_PENDING_INTENT_RESTART_V2RAY, restartV2RayIntent, flags)

        val channelId = createNotificationChannel()

        mBuilder = NotificationCompat.Builder(service, channelId)
            .setSmallIcon(connectionIconRes)
            // Ghand Sheckan: the emblem, the crystal cube and the golden G, on the expanded notification;
            // an Icon loaded by the system, so no bitmap is decoded on the service's main thread.
            .setLargeIcon(androidx.core.graphics.drawable.IconCompat.createWithResource(service, R.drawable.ic_emblem).toIcon())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            // Shown at once, not held back for a few seconds as foreground notifications may be.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_delete_24dp,
                service.getString(R.string.notification_action_stop_v2ray),
                stopV2RayPendingIntent
            )
            .addAction(
                R.drawable.ic_restore_24dp,
                service.getString(R.string.title_service_restart),
                restartV2RayPendingIntent
            )

        //mBuilder?.setDefaults(NotificationCompat.FLAG_ONLY_ALERT_ONCE)

        service.startForeground(NOTIFICATION_ID, mBuilder?.build())
    }

    /**
     * Fulfills or refreshes the foreground-service contract before a start command can
     * return early. A duplicate startForegroundService call still requires the service
     * to enter foreground state promptly, even when the core is already running.
     */
    fun ensureForeground() {
        val service = getService() ?: return
        val notification = mBuilder?.build()
        if (notification == null) showNotification(null) else service.startForeground(NOTIFICATION_ID, notification)
    }

    /**
     * Cancels the notification. Leaving the foreground removes the notification a service holds
     * there, but the proxy-only and the root service tear down in onDestroy, when stopSelf() has
     * already taken them out of the foreground: whatever was posted since is an ordinary
     * notification, and it is cancelled by its id.
     */
    fun cancelNotification() {
        val service = getService() ?: return
        speedNotificationJob?.cancel()
        speedNotificationJob = null
        service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
        getNotificationManager()?.cancel(NOTIFICATION_ID)

        mBuilder = null
        statusLine = null
        lastSpeedLine = null
        serverName = null
        connectionIconRes = R.drawable.ic_stat_direct
        mNotificationManager = null
    }

    /**
     * Stops the speed notification.
     */
    fun stopSpeedNotification() {
        speedNotificationJob?.let {
            it.cancel()
            speedNotificationJob = null
            updateNotification(null)
        }
    }

    /**
     * Creates the notification channel.
     * @return The channel ID.
     */
    private fun createNotificationChannel(): String {
        val channelId = AppConfig.RAY_NG_CHANNEL_ID
        val service = getService() ?: return channelId
        NotificationHelper.ensureNotificationChannel(
            context = service,
            channelId = channelId,
            channelNameRes = R.string.notification_channel_service,
            // Foreground-service notifications must remain visible; LOW is silent but valid.
            importance = NotificationManager.IMPORTANCE_LOW,
        ) {
            lightColor = Color.DKGRAY
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        return channelId
    }

    /**
     * Puts the given speed line on the notification, or takes it off with null.
     * @param contentText The speed line.
     */
    private fun updateNotification(contentText: String?) {
        // Taken once: the speed job runs on its own thread, and a stop clears the builder meanwhile.
        if (mBuilder == null) return
        lastSpeedLine = contentText
        refresh()
    }

    /**
     * Gets the notification manager.
     * @return The notification manager.
     */
    private fun getNotificationManager(): NotificationManager? {
        if (mNotificationManager == null) {
            val service = getService() ?: return null
            mNotificationManager = service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        }
        return mNotificationManager
    }

    /**
     * Updates the speed notification once.
     * Queries traffic stats, separates proxy and direct, and updates the notification.
     * @param lastZeroSpeed The previous zero speed state.
     * @return The current zero speed state.
     */
    private fun updateSpeedNotificationOnce(lastZeroSpeed: Boolean): Boolean {
        val queryTime = System.currentTimeMillis()
        val sinceLastQueryIn = (queryTime - lastQueryTime)

        // If the query interval is too short, skip this round to avoid excessive CPU usage
        if (sinceLastQueryIn < QUERY_INTERVAL_MS) {
            LogUtil.w(AppConfig.TAG, "Query interval too short: ${sinceLastQueryIn}ms, skipping")
            lastQueryTime = queryTime
            return lastZeroSpeed
        }
        val sinceLastQueryInSeconds = sinceLastQueryIn / 1000.0

        var proxyUplink = 0L
        var proxyDownlink = 0L
        var directUplink = 0L
        var directDownlink = 0L

        // Ghand Sheckan: every reading of the counters resets them. While the per-second sampler runs,
        // see LiveSpeedManager, it is the one reader, and the notification shows what it read since this
        // round's last one; a second reader here would take bytes from the screen's speeds.
        val sampled = LiveSpeedManager.drainForNotification()
        if (sampled != null) {
            proxyUplink = sampled.proxyUplink
            proxyDownlink = sampled.proxyDownlink
            directUplink = sampled.directUplink
            directDownlink = sampled.directDownlink
        } else {
            CoreServiceManager.queryAllOutboundTrafficStats().forEach { stat ->
                when {
                    // PattNG: the Aether core's tunnel, the traffic of the outbound that dials it a second time.
                    stat.tag == AppConfig.TAG_EXIT_NODE -> Unit

                    stat.tag == AppConfig.TAG_DIRECT -> {
                        when (stat.direction) {
                            AppConfig.UPLINK -> directUplink += stat.value
                            AppConfig.DOWNLINK -> directDownlink += stat.value
                        }
                    }

                    // Accumulate stats for all proxy outbounds (including custom subscription tags)
                    stat.tag != AppConfig.TAG_BLOCKED -> {
                        when (stat.direction) {
                            AppConfig.UPLINK -> proxyUplink += stat.value
                            AppConfig.DOWNLINK -> proxyDownlink += stat.value
                        }
                    }
                }
            }
        }

        val proxyTotal = proxyUplink + proxyDownlink
        val directTotal = directUplink + directDownlink
        val zeroSpeed = proxyTotal + directTotal == 0L
        if (!zeroSpeed || !lastZeroSpeed) {
            // One line anyone reads at a glance: everything that went down and up through the proxy.
            val down = (proxyDownlink + directDownlink) / sinceLastQueryInSeconds
            val up = (proxyUplink + directUplink) / sinceLastQueryInSeconds
            val line = getService()?.getString(R.string.notification_speed_line, down.toLong().toSpeedString(), up.toLong().toSpeedString())
            updateNotification(line)
        }
        lastQueryTime = queryTime
        return zeroSpeed
    }

    /**
     * Gets the service instance.
     * @return The service instance.
     */
    private fun getService(): Service? {
        return CoreServiceManager.serviceControl?.get()?.getService()
    }
}
