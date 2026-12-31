package com.v2ray.ang.ui.tv.scanner

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.UUID

private const val ScanResultExtra = "SCAN_RESULT"

internal class TvQrScanContract : ActivityResultContract<Unit, String?>() {
    override fun createIntent(context: Context, input: Unit) = Intent(context, TvScannerActivity::class.java)
    override fun parseResult(resultCode: Int, intent: Intent?): String? =
        if (resultCode == Activity.RESULT_OK) intent?.getStringExtra(ScanResultExtra) else null
}

/** TV displays a one-time pairing QR; the phone opens a local page and sends the config to this TV. */
class TvScannerActivity : BaseComponentActivity() {
    private var qrBitmap by mutableStateOf<Bitmap?>(null)
    private var address by mutableStateOf("")
    private var status by mutableStateOf("Preparing secure local connection…")
    private var server: ServerSocket? = null
    private var sessionToken = ""

    private val localNetworkPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startPairingServer()
        else status = "Allow local network access so your phone can send a configuration to this TV."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            status = "Allow local network access to enable phone pairing."
            localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            startPairingServer()
        }
    }

    private fun startPairingServer() {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { runPairingServer() }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (e: Exception) {
                status = "Could not start phone connection. Check that the TV is connected to Wi-Fi and local network access is allowed."
            }
        }
    }

    @Composable
    override fun ScreenContent() {
        TvPhoneImportScreen(qrBitmap, address, status, onBack = ::finish)
    }

    private suspend fun runPairingServer() = withContext(Dispatchers.IO) {
        val ip = findLocalIpv4() ?: error("No local network address")
        val socket = ServerSocket(0, 4, InetAddress.getByName("0.0.0.0"))
        server = socket
        sessionToken = UUID.randomUUID().toString()
        val url = "http://$ip:${socket.localPort}/?token=$sessionToken"
        val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 520, 520)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
        qrBitmap = bitmap
        address = url
        status = "Scan this QR code with your phone"
        while (!socket.isClosed) {
            val client = socket.accept()
            client.use { handleRequest(it) }
        }
    }

    private fun handleRequest(client: Socket) {
        client.soTimeout = 15000
        val input = BufferedInputStream(client.getInputStream())
        val header = ByteArrayOutputStream()
        var matched = 0
        val marker = byteArrayOf(13, 10, 13, 10)
        while (matched < marker.size) {
            val b = input.read()
            if (b < 0 || header.size() > 16384) return
            header.write(b)
            matched = if (b.toByte() == marker[matched]) matched + 1 else if (b.toByte() == marker[0]) 1 else 0
        }
        val request = header.toString(StandardCharsets.ISO_8859_1.name())
        val firstLine = request.lineSequence().firstOrNull().orEmpty()
        val method = firstLine.substringBefore(' ')
        val path = firstLine.substringAfter(' ', "").substringBefore(' ')
        val contentLength = request.lineSequence().firstOrNull { it.startsWith("Content-Length:", true) }
            ?.substringAfter(':')?.trim()?.toIntOrNull()?.coerceIn(0, 200_000) ?: 0
        if (method == "GET" && path.substringBefore('?') == "/") {
            val token = path.substringAfter("?", "").split("&").firstOrNull { it.startsWith("token=") }?.substringAfter("=") ?: ""
            if (token != sessionToken) {
                respond(client, 403, "Invalid or expired pairing code.")
                return
            }
            respond(client, 200, phonePage(), "text/html; charset=utf-8")
        } else if (method == "POST" && path == "/import?token=$sessionToken") {
            val body = ByteArray(contentLength)
            var offset = 0
            while (offset < contentLength) {
                val count = input.read(body, offset, contentLength - offset)
                if (count < 0) break
                offset += count
            }
            val config = String(body, 0, offset, StandardCharsets.UTF_8).trim()
            if (offset != contentLength || config.isBlank() || config.length > 200_000) {
                respond(client, 400, "Please enter a valid configuration.")
            } else {
                respond(client, 200, "Configuration sent. You can return to your TV.")
                runOnUiThread {
                    setResult(RESULT_OK, Intent().putExtra(ScanResultExtra, config))
                    finish()
                }
            }
        } else {
            respond(client, 404, "Not found.")
        }
    }

    private fun respond(client: Socket, code: Int, body: String, type: String = "text/plain; charset=utf-8") {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val reason = if (code == 200) "OK" else if (code == 403) "Forbidden" else if (code == 400) "Bad Request" else "Not Found"
        val headers = "HTTP/1.1 $code $reason\r\nContent-Type: $type\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\nCache-Control: no-store\r\n\r\n"
        client.getOutputStream().apply { write(headers.toByteArray(StandardCharsets.US_ASCII)); write(bytes); flush() }
    }

    private fun phonePage() = """
        <!doctype html><html lang="fa" dir="rtl"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>ارسال کانفیگ به تلویزیون</title>
        <style>
        body{font:17px system-ui;background:#0b1422;color:#f4f8ff;margin:0;padding:24px}
        main{max-width:560px;margin:8vh auto;background:#17263a;padding:24px;border-radius:22px}
        textarea{box-sizing:border-box;width:100%;height:190px;border-radius:14px;padding:14px;font:15px monospace}
        button{width:100%;padding:15px;border:0;border-radius:14px;background:#48c8e8;color:#071521;font-weight:700;font-size:17px;margin-top:14px}
        p{color:#b9c9d9;line-height:1.8}
        </style><main><h2>افزودن کانفیگ به تلویزیون</h2>
        <p>لینک اشتراک یا کانفیگ خود را در کادر وارد کنید. اطلاعات فقط به تلویزیونی که این کد را نمایش داده ارسال می‌شود.</p>
        <textarea id="c" placeholder="vless://… یا لینک اشتراک"></textarea>
        <button onclick="send()">ارسال به تلویزیون</button><p id="s"></p></main>
        <script>async function send(){let c=document.getElementById('c').value.trim(),s=document.getElementById('s');if(!c){s.textContent='ابتدا کانفیگ را وارد کنید.';return}
        s.textContent='در حال ارسال…';try{let r=await fetch('/import?token=$sessionToken',{method:'POST',headers:{'Content-Type':'text/plain'},body:c});s.textContent=await r.text()}catch(e){s.textContent='ارسال انجام نشد؛ اتصال Wi-Fi را بررسی کنید.'}}</script>
        </html>
    """.trimIndent()

    private fun findLocalIpv4(): String? {
        val connectivity = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val candidates = connectivity.allNetworks.mapNotNull { network ->
            val caps = connectivity.getNetworkCapabilities(network) ?: return@mapNotNull null
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return@mapNotNull null
            val priority = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> 0
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> 1
                else -> 2
            }
            val props = connectivity.getLinkProperties(network) ?: return@mapNotNull null
            props.linkAddresses.mapNotNull { link ->
                val ip = link.address
                if (ip is Inet4Address && !ip.isLoopbackAddress && ip.isSiteLocalAddress) priority to ip.hostAddress else null
            }
        }.flatten()
        return candidates.minByOrNull { it.first }?.second
    }

    override fun onDestroy() {
        runCatching { server?.close() }
        super.onDestroy()
    }
}
