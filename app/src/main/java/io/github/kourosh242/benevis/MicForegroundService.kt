package io.github.kourosh242.benevis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Path B: foreground microphone service. Must be started while the app is
 * visible (Android 14+ forbids starting microphone FGS from the background).
 * Stage 1 uses it only for the Diagnostics microphone-level probe.
 */
/** Receives audio from the foreground service while a dictation is active. */
interface AudioSink {
    fun onSamples(samples: FloatArray)
    fun onLevel(level: Float)
    fun onBlocked()
}

class MicForegroundService : Service() {

    private var recorder: AudioRecorder? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.mic_service_notification))
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
        if (recorder == null) {
            val rec = AudioRecorder()
            rec.onLevel = { level ->
                levelListener?.invoke(level)
                sink?.onLevel(level)
            }
            rec.onSamples = { samples -> sink?.onSamples(samples) }
            rec.onAllZero = { sink?.onBlocked() }
            try {
                rec.start()
                recorder = rec
                isRunning = true
            } catch (e: Exception) {
                EventLog.add("mic service: path B failed to start capture")
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        recorder?.stop()
        recorder = null
        isRunning = false
        sink = null
        levelListener = null
        super.onDestroy()
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.mic_service_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }

    companion object {
        private const val CHANNEL_ID = "benevis_recording"
        private const val NOTIFICATION_ID = 1

        @Volatile
        private var levelListener: ((Float) -> Unit)? = null

        @Volatile
        private var sink: AudioSink? = null

        /** True while the foreground service is capturing. */
        @Volatile
        var isRunning: Boolean = false

        /** Receives the service audio while a dictation is active. Called on the capture thread. */
        fun attachSink(newSink: AudioSink?) {
            sink = newSink
        }

        fun startForLevelTest(context: Context, onLevel: (Float) -> Unit) {
            levelListener = onLevel
            ContextCompat.startForegroundService(
                context,
                Intent(context, MicForegroundService::class.java),
            )
            EventLog.add("mic service: start requested")
        }

        fun stop(context: Context) {
            levelListener = null
            context.stopService(Intent(context, MicForegroundService::class.java))
        }
    }
}
