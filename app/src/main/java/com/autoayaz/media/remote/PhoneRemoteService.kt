package com.autoayaz.media.remote

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.autoayaz.media.AutoAyazApp
import com.autoayaz.media.R
import com.autoayaz.media.data.repository.LifestyleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * Aynı Wi-Fi / hotspot ağındaki başka bir telefondan AUTO-AYAZ'ı
 * tarayıcı üzerinden kontrol etmeyi sağlayan hafif yerel HTTP kumanda sunucusu.
 */
class PhoneRemoteService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val port = intent?.getIntExtra(EXTRA_PORT, DEFAULT_PORT) ?: DEFAULT_PORT
        startForeground(NOTIFICATION_ID, buildNotification(port))
        startServer(port)
        return START_STICKY
    }

    private fun startServer(port: Int) {
        if (serverJob?.isActive == true) return
        val app = application as AutoAyazApp
        serverJob = scope.launch {
            runCatching {
                val socket = ServerSocket(port)
                serverSocket = socket
                val url = "http://${resolveLocalIp()}:$port"
                app.container.setRemoteState(true, url)
                while (isActive && !socket.isClosed) {
                    val client = socket.accept()
                    launch { handleClient(client, app) }
                }
            }.onFailure {
                app.container.setRemoteState(false, null)
            }
        }
    }

    private fun handleClient(socket: Socket, app: AutoAyazApp) {
        socket.use { s ->
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val path = requestLine.split(" ").getOrNull(1) ?: "/"

            val bridge = app.container.playbackBridge
            val (contentType, body) = when {
                path.startsWith("/api/toggle") -> {
                    bridge.togglePlayPause()
                    "application/json" to """{"ok":true}"""
                }
                path.startsWith("/api/next") -> {
                    bridge.skipNext()
                    "application/json" to """{"ok":true}"""
                }
                path.startsWith("/api/prev") -> {
                    bridge.skipPrevious()
                    "application/json" to """{"ok":true}"""
                }
                path.startsWith("/api/status") -> {
                    val snap = bridge.snapshot.value
                    val weather = app.container.weather.value
                    val prayer = app.container.prayerTimes.value
                    val nextPrayer = prayer?.let { LifestyleRepository.calculateNextPrayer(it) }
                    val json = JSONObject().apply {
                        put("title", snap.current?.title ?: "Hazır")
                        put("subtitle", snap.current?.subtitle ?: "AUTO-AYAZ")
                        put("isPlaying", snap.isPlaying)
                        put("city", weather?.cityName ?: prayer?.cityName ?: "İstanbul")
                        put("temp", weather?.let { "${it.temperatureC.toInt()}°C ${it.descriptionTr}" } ?: "-")
                        put("nextPrayer", nextPrayer?.let { "${it.name} ${it.timeText} (${it.formattedRemaining()})" } ?: "-")
                    }.toString()
                    "application/json" to json
                }
                else -> "text/html; charset=utf-8" to REMOTE_HTML
            }

            val bytes = body.toByteArray(Charsets.UTF_8)
            val header = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: $contentType\r\n")
                append("Content-Length: ${bytes.size}\r\n")
                append("Connection: close\r\n\r\n")
            }.toByteArray(Charsets.UTF_8)
            s.getOutputStream().apply {
                write(header)
                write(bytes)
                flush()
            }
        }
    }

    private fun stopServer() {
        serverJob?.cancel()
        runCatching { serverSocket?.close() }
        serverSocket = null
        (application as AutoAyazApp).container.setRemoteState(false, null)
    }

    override fun onDestroy() {
        stopServer()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(port: Int): Notification =
        NotificationCompat.Builder(this, AutoAyazApp.CHANNEL_REMOTE)
            .setSmallIcon(R.drawable.ic_auto_ayaz_launcher)
            .setContentTitle("AUTO-AYAZ Telefon Kumandası")
            .setContentText("Yerel ağda etkin: http://${resolveLocalIp()}:$port")
            .setOngoing(true)
            .build()

    private fun resolveLocalIp(): String = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
            ?.hostAddress
            ?: "127.0.0.1"
    }.getOrDefault("127.0.0.1")

    companion object {
        private const val NOTIFICATION_ID = 2043
        const val DEFAULT_PORT = 8089
        const val EXTRA_PORT = "extra_port"
        const val ACTION_START = "com.autoayaz.media.remote.START"
        const val ACTION_STOP = "com.autoayaz.media.remote.STOP"

        fun start(context: Context, port: Int = DEFAULT_PORT) {
            val intent = Intent(context, PhoneRemoteService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, PhoneRemoteService::class.java).apply { action = ACTION_STOP }
            )
        }

        private const val REMOTE_HTML = """
<!DOCTYPE html>
<html lang="tr">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>AUTO-AYAZ Kumanda</title>
<style>
  body{margin:0;background:#090D16;color:#F8FAFC;font-family:system-ui,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:16px}
  .card{width:100%;max-width:420px;background:#111827;border:1px solid #283548;border-radius:20px;padding:24px;box-sizing:border-box}
  h1{margin:0 0 6px;color:#38BDF8;font-size:20px;letter-spacing:1px}
  .sub{color:#94A3B8;font-size:13px;margin-bottom:18px}
  .now{background:#1E293B;border-radius:14px;padding:16px;margin-bottom:16px}
  .title{font-size:18px;font-weight:700;margin-bottom:4px}
  .controls{display:grid;grid-template-columns:1fr 1.3fr 1fr;gap:10px;margin-bottom:16px}
  button{background:#1E293B;color:#F8FAFC;border:1px solid #283548;border-radius:14px;padding:16px 8px;font-size:16px;font-weight:600}
  button.primary{background:#38BDF8;color:#061523;border:none}
  .meta{display:flex;justify-content:space-between;font-size:13px;color:#CBD5E1;padding:8px 0;border-top:1px solid #1E293B}
</style>
</head>
<body>
<div class="card">
  <h1>AUTO-AYAZ</h1>
  <div class="sub">Kablosuz Telefon Kumandası</div>
  <div class="now">
    <div id="title" class="title">Yükleniyor...</div>
    <div id="subtitle" class="sub" style="margin:0">Bağlanıyor</div>
  </div>
  <div class="controls">
    <button onclick="cmd('prev')">◀ Önceki</button>
    <button id="playBtn" class="primary" onclick="cmd('toggle')">Oynat / Dur</button>
    <button onclick="cmd('next')">Sonraki ▶</button>
  </div>
  <div class="meta"><span>Hava Durumu</span><span id="weather">-</span></div>
  <div class="meta"><span>Sonraki Vakit</span><span id="prayer">-</span></div>
</div>
<script>
async function refresh(){
  try{
    const r = await fetch('/api/status');
    const d = await r.json();
    document.getElementById('title').textContent = d.title;
    document.getElementById('subtitle').textContent = d.subtitle;
    document.getElementById('playBtn').textContent = d.isPlaying ? 'Duraklat' : 'Oynat';
    document.getElementById('weather').textContent = d.city + ' • ' + d.temp;
    document.getElementById('prayer').textContent = d.nextPrayer;
  }catch(e){}
}
async function cmd(action){
  await fetch('/api/' + action);
  setTimeout(refresh, 250);
}
refresh();
setInterval(refresh, 2000);
</script>
</body>
</html>
"""
    }
}
