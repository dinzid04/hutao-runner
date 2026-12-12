package id.dinzid.hutaorunner.runtime

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

class MediaBridgeServer(private val port: Int = 47292) {
    @Volatile
    private var running = false
    private var serverSocket: ServerSocket? = null

    fun start() {
        if (running) return
        running = true
        thread(name = "HuTaoMediaBridge", isDaemon = true) {
            try {
                val ss = ServerSocket(port, 16, InetAddress.getByName("127.0.0.1"))
                serverSocket = ss
                while (running) {
                    val client = try {
                        ss.accept()
                    } catch (_: Exception) {
                        break
                    }
                    thread(isDaemon = true) { handleClient(client) }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        running = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 10000
            val input = BufferedInputStream(s.getInputStream())
            val out = s.getOutputStream()

            val headerBytes = ByteArrayOutputStream()
            var prev = 0
            var stage = 0
            while (headerBytes.size() < 8192) {
                val b = input.read()
                if (b == -1) return
                headerBytes.write(b)
                stage = when {
                    stage == 0 && b == '\r'.code -> 1
                    stage == 1 && b == '\n'.code -> 2
                    stage == 2 && b == '\r'.code -> 3
                    stage == 3 && b == '\n'.code -> 4
                    else -> if (b == '\r'.code) 1 else 0
                }
                prev = b
                if (stage == 4) break
            }
            if (prev < 0) return

            val headerText = headerBytes.toString("UTF-8")
            val lines = headerText.split("\r\n")
            val reqLine = lines.firstOrNull()?.split(" ") ?: return
            val method = reqLine.getOrNull(0) ?: return
            val target = reqLine.getOrNull(1) ?: "/"

            if (method == "GET" && target.startsWith("/health")) {
                val payload = """{"ok":true,"engine":"android-bitmap"}""".toByteArray()
                writeResponse(out, 200, "application/json", payload)
                return
            }

            if (method == "POST" && target.startsWith("/resize")) {
                val contentLength = lines.firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()?.toIntOrNull() ?: 0
                if (contentLength <= 0 || contentLength > 15 * 1024 * 1024) {
                    writeResponse(out, 400, "application/json", """{"ok":false}""".toByteArray())
                    return
                }
                val body = ByteArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val n = input.read(body, readTotal, contentLength - readTotal)
                    if (n <= 0) break
                    readTotal += n
                }
                val query = target.substringAfter("?", "")
                val params = query.split("&").mapNotNull { kv ->
                    val idx = kv.indexOf('=')
                    if (idx > 0) kv.substring(0, idx) to kv.substring(idx + 1) else null
                }.toMap()
                val reqW = params["w"]?.toIntOrNull()?.coerceIn(16, 2048) ?: 512
                val reqH = params["h"]?.toIntOrNull()?.coerceIn(16, 2048) ?: 512
                val quality = params["q"]?.toIntOrNull()?.coerceIn(20, 100) ?: 82
                val format = params["fmt"]?.lowercase() ?: "jpeg"

                val decoded = BitmapFactory.decodeByteArray(body, 0, readTotal)
                if (decoded == null) {
                    writeResponse(out, 422, "application/json", """{"ok":false}""".toByteArray())
                    return
                }
                val scaled = Bitmap.createScaledBitmap(decoded, reqW, reqH, true)
                val outBuf = ByteArrayOutputStream()
                val (fmt, mime) = when (format) {
                    "png" -> Bitmap.CompressFormat.PNG to "image/png"
                    "webp" -> {
                        val wf = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        wf to "image/webp"
                    }
                    else -> Bitmap.CompressFormat.JPEG to "image/jpeg"
                }
                scaled.compress(fmt, quality, outBuf)
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()
                writeResponse(out, 200, mime, outBuf.toByteArray())
                return
            }

            writeResponse(out, 404, "application/json", """{"ok":false}""".toByteArray())
        }
    }

    private fun writeResponse(
        out: java.io.OutputStream,
        status: Int,
        contentType: String,
        body: ByteArray
    ) {
        val head = "HTTP/1.1 $status OK\r\nContent-Type: $contentType\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        out.write(head.toByteArray())
        out.write(body)
        out.flush()
    }
}
