package dev.pvppresence.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Listens on 127.0.0.1:38271 (this phone only) for the mod's status updates.
 * Anything else on the phone could also talk to this port; it only ever changes the presence text.
 */
class RelayService : Service() {

    private var server: ServerSocket? = null
    @Volatile private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdown()
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(1, buildNotification())
        DiscordBridge.start(this)
        if (!running) {
            running = true
            thread(name = "relay", isDaemon = true) { serve() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    private fun shutdown() {
        running = false
        Status.serverRunning = false
        try { server?.close() } catch (_: Exception) {}
        Backends.active.clear()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Presence relay", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return Notification.Builder(this, CHANNEL)
            .setContentTitle("Launcher Presence is running")
            .setContentText("Waiting for the game")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }

    private fun serve() {
        try {
            val ss = ServerSocket(PORT, 8, InetAddress.getByName("127.0.0.1"))
            server = ss
            Status.serverRunning = true
            Status.error = null
            while (running) {
                val s = ss.accept()
                try { handle(s) } catch (_: Exception) { /* bad request: ignore */ } finally { s.close() }
            }
        } catch (e: Exception) {
            if (running) Status.error = "Could not listen on port $PORT: ${e.message}"
        } finally {
            Status.serverRunning = false
        }
    }

    private fun handle(s: Socket) {
        s.soTimeout = 2000
        val input = BufferedInputStream(s.getInputStream())

        fun readLine(): String? {
            val sb = StringBuilder()
            while (true) {
                val c = input.read()
                if (c == -1) return if (sb.isEmpty()) null else sb.toString()
                if (c == '\n'.code) return sb.toString().trimEnd('\r')
                sb.append(c.toChar())
                if (sb.length > 4096) return null
            }
        }

        val request = readLine() ?: return
        var length = 0
        while (true) {
            val h = readLine() ?: break
            if (h.isEmpty()) break
            if (h.startsWith("content-length:", ignoreCase = true)) {
                length = h.substringAfter(':').trim().toIntOrNull() ?: 0
            }
        }
        length = length.coerceIn(0, 4096)
        val body = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(body, read, length - read)
            if (n < 0) break
            read += n
        }

        val path = request.split(' ').getOrNull(1) ?: ""
        when (path) {
            "/presence" -> {
                val o = JSONObject(String(body, 0, read, Charsets.UTF_8))
                Backends.active.set(
                    PresenceData(
                        state = o.optString("state", "menu"),
                        server = o.optString("server", ""),
                        sinceMs = o.optLong("since", System.currentTimeMillis()),
                        launcher = o.optString("launcher", "unknown"),
                        launcherName = o.optString("launcherName", "Minecraft")
                    )
                )
            }
            "/clear" -> Backends.active.clear()
        }
        s.getOutputStream().apply {
            write("HTTP/1.1 200 OK\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
            flush()
        }
    }

    companion object {
        const val PORT = 38271
        const val ACTION_STOP = "dev.pvppresence.app.STOP"
        private const val CHANNEL = "relay"
    }
}
