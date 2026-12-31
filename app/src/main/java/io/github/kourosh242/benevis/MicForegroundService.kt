package io.github.kourosh242.benevis

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
 * service stays up, but the microphone is open only while a dictation is attached.
 */
class MicForegroundService : Service() {

    private var recorder: AudioRecorder? = null
    private var recorderSink: AudioSink? = null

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
        val target = sink
        if (target == null) {
            stopCapture()
            return true
        }
        if (recorder != null && recorderSink === target) return true
        stopCapture()
        // Each recorder keeps its own sink: its last chunk can never reach a newer dictation.
        val rec = AudioRecorder()
        rec.onLevel = { level -> target.onLevel(level) }
        rec.onSamples = { samples -> target.onSamples(samples) }
        rec.onAllZero = { target.onBlocked() }
        return try {
            rec.start()
            recorder = rec
            recorderSink = target
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun stopCapture(onStopped: (() -> Unit)? = null) {
        val rec = recorder
        recorder = null
        recorderSink = null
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
        private var sink: AudioSink? = null

        @SuppressLint("StaticFieldLeak") // cleared in onDestroy
        private var instance: MicForegroundService? = null

        /** True while the foreground service is up (not necessarily capturing). */
        @Volatile
        var isRunning: Boolean = false

        /**
         * Path B stays selected across restarts but its service does not survive them.
         * Call from a visible screen only (Android 14+).
         */
        fun startIfSelected(context: Context) {
            if (isRunning || Settings(context).recordingPath != 1) return
            val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            if (mic != PackageManager.PERMISSION_GRANTED) return
            ContextCompat.startForegroundService(context, Intent(context, MicForegroundService::class.java))
        }

        /**
         * Receives the service audio while a dictation is active (called on the capture
         * thread). Pass null to detach. Returns false if capture could not start.
         */
        fun attachSink(newSink: AudioSink?, onDetached: (() -> Unit)? = null): Boolean {
            val service = instance
            if (newSink == null) {
                // Detach at once; the running recorder still holds the old sink for its last
                // chunk. onDetached runs once that sink can receive nothing more.
                sink = null
                if (service != null) service.stopCapture(onDetached ?: {}) else onDetached?.invoke()
                return true
            }
            sink = newSink
            return service?.updateCapture() ?: false
        }
    }
}
