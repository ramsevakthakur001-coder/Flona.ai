package com.flona.ai.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.flona.ai.MainActivity
import com.flona.ai.data.SecureKeyStore
import ai.picovoice.porcupine.PorcupineManager
import java.io.File

/**
 * Listens on-device for the wake word "Hey Flona" using Picovoice Porcupine.
 * Requires a Picovoice AccessKey (Settings) and a trained keyword file at
 * app/src/main/assets/hey_flona_android.ppn (train it free in the Picovoice Console).
 */
class WakeWordService : Service() {
    private var porcupine: PorcupineManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, ongoingNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val accessKey = SecureKeyStore(this).get(SecureKeyStore.PICOVOICE)
        if (accessKey.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val keyword = copyAsset("hey_flona_android.ppn")
            porcupine = PorcupineManager.Builder()
                .setAccessKey(accessKey)
                .setKeywordPath(keyword.absolutePath)
                .setSensitivity(0.6f)
                .build(this) { _ -> onWake() }
            porcupine?.start()
        } catch (e: Exception) {
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        porcupine?.stop()
        porcupine?.delete()
        porcupine = null
        super.onDestroy()
    }

    private fun onWake() {
        val open = Intent(this, MainActivity::class.java)
            .putExtra("voice", true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = PendingIntent.getActivity(
            this, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(this, CH_ALERT)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Haan, bolo! 💜")
            .setContentText("FLONA sun rahi hai")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(ALERT_ID, n)
    }

    private fun copyAsset(name: String): File {
        val out = File(filesDir, name)
        if (!out.exists()) assets.open(name).use { input -> out.outputStream().use { input.copyTo(it) } }
        return out
    }

    private fun createChannel() {
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.createNotificationChannel(NotificationChannel(CH_ONGOING, "Wake word", NotificationManager.IMPORTANCE_LOW))
        mgr.createNotificationChannel(NotificationChannel(CH_ALERT, "FLONA alerts", NotificationManager.IMPORTANCE_HIGH))
    }

    private fun ongoingNotification(): Notification =
        NotificationCompat.Builder(this, CH_ONGOING)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("FLONA AI")
            .setContentText("Say \"Hey Flona\" anytime")
            .setOngoing(true)
            .build()

    companion object {
        private const val CH_ONGOING = "flona_wake_ongoing"
        private const val CH_ALERT = "flona_alerts"
        private const val NOTIF_ID = 42
        private const val ALERT_ID = 43

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, WakeWordService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, WakeWordService::class.java))
        }
    }
}
