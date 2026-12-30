package io.github.kourosh242.benevis

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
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

/** Receives audio from the foreground service while a dictation is active. */
interface AudioSink {
    fun onSamples(samples: FloatArray)
    fun onLevel(level: Float)
    fun onBlocked()
}

/**
 * Path B: foreground microphone service. Must be started while the app is visible
 * (Android 14+ forbids starting a microphone service from the background). The
 * service stays up, but the microphone is open only while a dictation or the
 * Diagnostics level test is attached.
 */
class MicForegroundService : Service() {

    private var recorder: AudioRecorder? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .setContentTitle(getString(R.string.mic_service_notification))
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
        instance = this
        isRunning = true
        updateCapture()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        // A dictation still attached must not keep waiting for audio.
        sink?.onBlocked()
        stopCapture()
        instance = null
        isRunning = false
        sink = null
        super.onDestroy()
    }

    /** Opens the microphone if something listens, closes it otherwise. Main thread. */
    private fun updateCapture(): Boolean {
        if (sink == null && levelListener == null) {
            stopCapture()
            return true
        }
        if (recorder != null) return true
        val rec = AudioRecorder()
        rec.onLevel = { level ->
            levelListener?.invoke(level)
            sink?.onLevel(level)
        }
        rec.onSamples = { samples -> sink?.onSamples(samples) }
        rec.onAllZero = { sink?.onBlocked() }
        return try {
            rec.start()
            recorder = rec
            true
        } catch (e: Exception) {
            EventLog.add("mic service: path B failed to start capture")
            false
        }
    }

    private fun stopCapture(onStopped: (() -> Unit)? = null) {
        val rec = recorder
        recorder = null
        if (rec == null) {
            onStopped?.invoke()
        } else {
            rec.stop(onStopped)
        }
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

        @SuppressLint("StaticFieldLeak") // cleared in onDestroy
        private var instance: MicForegroundService? = null

        /** True while the foreground service is up (not necessarily capturing). */
        @Volatile
        var isRunning: Boolean = false

        /**
         * Receives the service audio while a dictation is active (called on the capture
         * thread). Pass null to detach. Returns false if capture could not start.
         */
        fun attachSink(newSink: AudioSink?, onDetached: (() -> Unit)? = null): Boolean {
            val service = instance
            if (newSink == null) {
                // Stop first so the last chunk still reaches the old sink. The wait happens off
                // the main thread; onDetached runs once the old sink can receive nothing more.
                if (levelListener == null && service != null) {
                    service.stopCapture {
                        sink = null
                        onDetached?.invoke()
                    }
                } else {
                    sink = null
                    onDetached?.invoke()
                }
                return true
            }
            sink = newSink
            return service?.updateCapture() ?: false
        }

        fun startForLevelTest(context: Context, onLevel: (Float) -> Unit) {
            levelListener = onLevel
            ContextCompat.startForegroundService(
                context,
                Intent(context, MicForegroundService::class.java),
            )
            EventLog.add("mic service: start requested")
        }

        /** Ends the level test. The service stays up if path B is selected for dictation. */
        fun stopLevelTest(context: Context) {
            levelListener = null
            if (Settings(context).recordingPath == 1) {
                instance?.updateCapture()
            } else {
                context.stopService(Intent(context, MicForegroundService::class.java))
            }
        }
    }
}
