package id.dinzid.hutaorunner.runtime

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import androidx.core.app.NotificationCompat
import id.dinzid.hutaorunner.MainActivity
import id.dinzid.hutaorunner.data.BotPaths
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class BotRuntimeService : Service() {

    companion object {
        const val ACTION_START = "id.dinzid.hutaorunner.ACTION_START"
        const val ACTION_STOP = "id.dinzid.hutaorunner.ACTION_STOP"
        const val EXTRA_PAIRING_NUMBER = "pairing_number"
        const val CONTROL_PORT = 47291
        const val CHANNEL_ID = "hutao_runner_service"
        const val NOTIFICATION_ID = 1042

        fun start(context: Context, pairingNumber: String = "") {
            val intent = Intent(context, BotRuntimeService::class.java).apply {
                action = ACTION_START
                if (pairingNumber.isNotBlank()) {
                    putExtra(EXTRA_PAIRING_NUMBER, pairingNumber)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BotRuntimeService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaBridge: MediaBridgeServer? = null
    @Volatile
    private var nodeStarted = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdownAndKill()
            return START_NOT_STICKY
        }

        val notif = buildNotification("Runtime Node.js ARM64 berjalan di latar belakang")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }

        acquireWakeLock()

        if (!nodeStarted) {
            nodeStarted = true
            mediaBridge = MediaBridgeServer(47292).also { it.start() }
            val pairingNumber = intent?.getStringExtra(EXTRA_PAIRING_NUMBER).orEmpty()
            launchNodeRuntime(pairingNumber)
        }

        return START_STICKY
    }

    private fun launchNodeRuntime(pairingNumber: String) {
        val botDir = BotPaths.botDir(this).apply { mkdirs() }
        val tmpDir = BotPaths.tmpDir(this).apply { mkdirs() }
        val nativeDir = applicationInfo.nativeLibraryDir
        val bootstrapFile = File(filesDir, "runner-bootstrap.js")

        assets.open("runner-bootstrap.js").use { input ->
            bootstrapFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        thread(name = "HuTaoNodeMain", isDaemon = false) {
            try {
                NodeBridge.setEnv("HOME", filesDir.absolutePath)
                NodeBridge.setEnv("TMPDIR", tmpDir.absolutePath)
                NodeBridge.setEnv("NODE_ENV", "production")
                NodeBridge.setEnv("HUTAO_BOT_DIR", botDir.absolutePath)
                NodeBridge.setEnv("HUTAO_NATIVE_LIB_DIR", nativeDir)
                NodeBridge.setEnv("HUTAO_CONTROL_PORT", CONTROL_PORT.toString())
                NodeBridge.setEnv("HUTAO_BRIDGE_URL", "http://127.0.0.1:47292")
                NodeBridge.setEnv("FFMPEG_PATH", "$nativeDir/libffmpeg.so")
                if (pairingNumber.isNotBlank()) {
                    NodeBridge.setEnv("PAIRING_NUMBER", pairingNumber)
                }
                val existingPath = System.getenv("PATH") ?: "/system/bin"
                NodeBridge.setEnv("PATH", "$nativeDir:$existingPath")

                NodeBridge.startNodeWithArguments(
                    arrayOf("node", bootstrapFile.absolutePath, "--pairing-code")
                )
            } catch (_: Throwable) {
            } finally {
                releaseWakeLock()
                stopSelf()
                Process.killProcess(Process.myPid())
            }
        }
    }

    private fun shutdownAndKill() {
        thread(isDaemon = true) {
            try {
                val conn = URL("http://127.0.0.1:$CONTROL_PORT/shutdown").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 800
                conn.readTimeout = 800
                conn.responseCode
                conn.disconnect()
            } catch (_: Exception) {
            }
            mediaBridge?.stop()
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            Thread.sleep(150)
            Process.killProcess(Process.myPid())
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HuTaoRunner::BotRuntime").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Layanan Bot Lokal",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga bot HuTao-MD tetap aktif di latar belakang"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(content: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BotRuntimeService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("HuTao Runner")
            .setContentText(content)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Hentikan", stopIntent)
            .build()
    }

    override fun onDestroy() {
        mediaBridge?.stop()
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
