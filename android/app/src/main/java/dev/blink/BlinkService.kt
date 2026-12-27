package dev.blink

import android.app.*
import android.content.Intent
import android.os.*
import android.util.Log
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Locale
import kotlin.concurrent.thread

// Set by the build (-PgifsUrl=...): public folder with the layout of assets/status
private const val GIFS = BuildConfig.GIFS

object Rpc {
    init { System.loadLibrary("blink") }
    external fun update(details: String, state: String, image: String, start: Long)
    external fun pump()
    external fun clear()
}

class BlinkService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var server: ServerSocket? = null
    private var title = "OpenCode"
    private var state = "idle"
    private var tokens = 0L
    private var workedMs = 0L
    private var idleSince = System.currentTimeMillis()
    private var last = ""

    private val tick = object : Runnable {
        override fun run() {
            Rpc.pump()
            if (state == "idle") publish() // moves through the idle GIFs
            main.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("blink", "Blink", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "blink")
            .setContentTitle("Blink is running")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .build())
        main.post(tick)
        thread { listen() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_NOT_STICKY

    private fun listen() {
        try {
            val socket = ServerSocket(47800, 10, InetAddress.getByName("127.0.0.1"))
            server = socket
            while (!socket.isClosed) {
                val client = socket.accept()
                try { client.use { handle(it) } } catch (e: Exception) { Log.w("Blink", e) }
            }
        } catch (e: Exception) {
            Log.w("Blink", e)
        }
    }

    private fun readLine(input: InputStream): String {
        val line = StringBuilder()
        while (true) {
            val c = input.read()
            if (c == -1 || c == '\n'.code) return line.toString().trimEnd('\r')
            check(line.length < 8192) { "header too long" }
            line.append(c.toChar())
        }
    }

    private fun handle(socket: Socket) {
        socket.soTimeout = 2000
        val input = BufferedInputStream(socket.getInputStream())
        val request = readLine(input)
        var length = 0
        while (true) {
            val header = readLine(input)
            if (header.isEmpty()) break
            if (header.startsWith("content-length:", ignoreCase = true))
                length = header.substringAfter(':').trim().toInt()
        }
        val ok = request.startsWith("POST /state ") && length in 1..65536
        if (ok) {
            val body = ByteArray(length)
            var read = 0
            while (read < length) {
                val n = input.read(body, read, length - read)
                check(n > 0) { "short body" }
                read += n
            }
            val json = JSONObject(String(body, Charsets.UTF_8))
            main.post { apply(json) }
        }
        val status = if (ok) "204 No Content" else "404 Not Found"
        socket.getOutputStream().write(
            "HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
    }

    private fun apply(json: JSONObject) {
        val next = json.optString("state", "idle")
        if (next == "idle" && state != "idle") idleSince = System.currentTimeMillis()
        state = next
        title = json.optString("title", "OpenCode")
        tokens = json.optLong("tokens")
        workedMs = json.optLong("workedMs")
        publish()
    }

    private fun publish() {
        val idleFor = System.currentTimeMillis() - idleSince
        val gif = when {
            state == "working" -> "blink-working.gif"
            state == "error" -> "blink-error.gif"
            idleFor < 60_000 -> "idle/blink-standing.gif"
            idleFor < 300_000 -> "idle/blink-drinking.gif"
            else -> "idle/blink-sleeping.gif"
        }
        val count = if (tokens < 1000) "$tokens" else String.format(Locale.US, "%.1fk", tokens / 1000.0)
        val line = "${state.replaceFirstChar { it.uppercase() }} · $count tokens"
        val key = "$title|$line|$gif|$workedMs"
        if (key == last) return
        last = key
        // Discord counts up from this time, so the timer ticks between events
        val start = if (state == "working") (System.currentTimeMillis() - workedMs) / 1000 else 0L
        Rpc.update(title.take(128).padEnd(2), line, "$GIFS/$gif", start)
    }

    override fun onDestroy() {
        main.removeCallbacks(tick)
        server?.close()
        Rpc.clear()
        super.onDestroy()
    }
}
