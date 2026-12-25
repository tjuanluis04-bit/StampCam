package com.stampcam.app.camera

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
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.stampcam.app.MainActivity
import com.stampcam.app.R
import com.stampcam.app.StampCamApp

/**
 * Servicio en primer plano que mantiene viva la grabación con la pantalla apagada.
 * Android exige una notificación visible mientras la cámara graba en segundo plano.
 */
class RecordingService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            (application as StampCamApp).engine.stopRecording()
            if (!running) stopSelf()
            return START_NOT_STICKY
        }
        val audio = intent?.getBooleanExtra(EXTRA_AUDIO, false) == true
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA or
                    (if (audio) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0)
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo iniciar el servicio de grabación", e)
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        if (stopPending) {
            // La grabación terminó antes de que el servicio alcanzara a arrancar.
            stopPending = false
            stopSelf()
        } else {
            holdCpu()
        }
        return START_NOT_STICKY
    }

    /** Si cierras la app desde "recientes", la grabación se detiene y se guarda. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        (application as StampCamApp).engine.stopRecording()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        running = false
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        super.onDestroy()
    }

    private fun holdCpu() {
        if (wakeLock?.isHeld == true) return
        val lock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "StampCam:recording")
        lock.setReferenceCounted(false)
        lock.acquire(MAX_WAKE_MS)
        wakeLock = lock
    }

    private fun buildNotification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Grabación", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, RecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_rec)
            .setContentTitle("StampCam está grabando")
            .setContentText("Puedes apagar la pantalla; la grabación continúa")
            .setContentIntent(open)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_stat_rec, "Detener", stop)
            .build()
    }

    companion object {
        private const val TAG = "StampCam"
        private const val CHANNEL_ID = "recording"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.stampcam.app.STOP_RECORDING"
        private const val EXTRA_AUDIO = "audio"
        private const val MAX_WAKE_MS = 4L * 60L * 60L * 1000L

        @Volatile
        private var running = false

        @Volatile
        private var stopPending = false

        fun start(context: Context, audio: Boolean) {
            stopPending = false
            val intent = Intent(context, RecordingService::class.java).putExtra(EXTRA_AUDIO, audio)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.w(TAG, "Android no permitió iniciar el servicio", e)
            }
        }

        fun stop(context: Context) {
            if (running) {
                context.stopService(Intent(context, RecordingService::class.java))
            } else {
                stopPending = true
            }
        }
    }
}
