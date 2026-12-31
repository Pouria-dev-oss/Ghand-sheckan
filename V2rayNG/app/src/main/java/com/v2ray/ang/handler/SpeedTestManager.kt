package com.v2ray.ang.handler

import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Ghand Sheckan: a real throughput test. It streams from and to Cloudflare's speed-test
 * endpoints over whichever route the device has — through the tunnel when the VPN is up — on
 * several connections at once, and reports megabits per second from the bytes moved.
 *
 * The caller owns the coroutine the run lives in; this object holds no scope of its own.
 */
object SpeedTestManager {

    /** The phases of one run, in order, for the screen to show. */
    sealed interface Phase {
        data object Idle : Phase
        data class Downloading(val bytesSoFar: Long) : Phase
        data class Uploading(val bytesSoFar: Long) : Phase
        data class Done(val downloadMbps: Double, val uploadMbps: Double, val pingMs: Long) : Phase
        data class Failed(val reason: String) : Phase
    }

    private const val HOST = "https://speed.cloudflare.com"
    private const val DOWNLOAD_BYTES_PER_STREAM = 25_000_000L
    private const val UPLOAD_BYTES_PER_STREAM = 8_000_000L
    private const val STREAMS = 3
    private const val PHASE_CAP_MS = 12_000L
    private const val PING_ROUNDS = 3

    @Volatile
    private var activeClient: OkHttpClient? = null

    /** Immediately aborts the in-flight OkHttp calls as well as the owning coroutine. */
    fun cancel() {
        activeClient?.dispatcher?.cancelAll()
    }

    /** Megabits per second from bytes and elapsed milliseconds; the test's whole arithmetic. */
    internal fun mbps(bytes: Long, elapsedMs: Long): Double =
        if (elapsedMs <= 0L) 0.0 else bytes * 8 / 1_000_000.0 / (elapsedMs / 1000.0)

    /**
     * Runs the whole test: a ping round, then the download streams, then the upload streams,
     * telling [onPhase] as it goes. A failure of any step ends the run as [Phase.Failed].
     */
    suspend fun run(onPhase: (Phase) -> Unit): Phase = withContext(Dispatchers.IO) {
        val client = HttpUtil.getSpeedTestClient()
        activeClient = client
        try {
            val ping = ping(client)
            val down = measure(client, isDownload = true, onPhase)
            val up = measure(client, isDownload = false, onPhase)
            Phase.Done(
                downloadMbps = mbps(down.first, down.second),
                uploadMbps = mbps(up.first, up.second),
                pingMs = ping
            ).also { onPhase(it) }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "SpeedTest: run failed: ${e.message}")
            Phase.Failed(e.message ?: e.javaClass.simpleName).also { onPhase(it) }
        } finally {
            if (activeClient === client) activeClient = null
        }
    }

    /** The smallest of a few round trips to the speed host, in milliseconds. */
    private fun ping(client: OkHttpClient): Long {
        var best = Long.MAX_VALUE
        repeat(PING_ROUNDS) {
            val request = Request.Builder().url("$HOST/__down?bytes=0").build()
            val start = System.currentTimeMillis()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                response.body?.bytes()
            }
            best = minOf(best, System.currentTimeMillis() - start)
        }
        return if (best == Long.MAX_VALUE) 0L else best
    }

    /** Streams [STREAMS] transfers at once under a time cap; returns the bytes moved and the milliseconds taken. */
    private suspend fun measure(
        client: OkHttpClient,
        isDownload: Boolean,
        onPhase: (Phase) -> Unit,
    ): Pair<Long, Long> = coroutineScope {
        val start = System.currentTimeMillis()
        val moved = java.util.concurrent.atomic.AtomicLong(0)
        val jobs = (1..STREAMS).map {
            async {
                if (isDownload) downloadStream(client, moved)
                else uploadStream(client, moved)
            }
        }
        // Report progress while the streams run; the cap ends a phase that would otherwise hang on a slow link.
        val reporter = async {
            while (jobs.any { it.isActive }) {
                val elapsed = System.currentTimeMillis() - start
                val bytes = moved.get()
                onPhase(if (isDownload) Phase.Downloading(bytes) else Phase.Uploading(bytes))
                if (elapsed >= PHASE_CAP_MS) {
                    jobs.forEach { it.cancel() }
                    break
                }
                kotlinx.coroutines.delay(250)
            }
        }
        jobs.forEach { runCatching { it.await() } }
        reporter.cancel()
        moved.get() to (System.currentTimeMillis() - start).coerceAtLeast(1L)
    }

    private fun downloadStream(client: OkHttpClient, moved: java.util.concurrent.atomic.AtomicLong) {
        val request = Request.Builder().url("$HOST/__down?bytes=$DOWNLOAD_BYTES_PER_STREAM").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: return
            val buffer = ByteArray(64 * 1024)
            val input = body.byteStream()
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                moved.addAndGet(read.toLong())
            }
        }
    }

    private fun uploadStream(client: OkHttpClient, moved: java.util.concurrent.atomic.AtomicLong) {
        val payload = ByteArray(UPLOAD_BYTES_PER_STREAM.toInt()) { (it * 31).toByte() }
        val body = payload.toRequestBody("application/octet-stream".toMediaType())
        val request = Request.Builder().url("$HOST/__up").post(body).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            moved.addAndGet(UPLOAD_BYTES_PER_STREAM)
        }
    }
}
