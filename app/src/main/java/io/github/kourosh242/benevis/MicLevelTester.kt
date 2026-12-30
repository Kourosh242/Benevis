package io.github.kourosh242.benevis

import android.content.Context

/**
 * Model-free microphone level probe used by the Diagnostics screen.
 * Path A records directly; path B goes through the foreground service.
 */
object MicLevelTester {

    private var recorder: AudioRecorder? = null
    private var pathBActive = false
    private var appContext: Context? = null

    fun start(context: Context, pathB: Boolean, onLevel: (Float) -> Unit) {
        stop()
        appContext = context.applicationContext
        if (pathB) {
            pathBActive = true
            MicForegroundService.startForLevelTest(context, onLevel)
        } else {
            val rec = AudioRecorder()
            recorder = rec
            rec.onLevel = onLevel
            try {
                rec.start()
            } catch (e: Exception) {
                EventLog.add("mic-level: path A failed to start")
            }
        }
    }

    fun stop() {
        recorder?.stop()
        recorder = null
        if (pathBActive) {
            appContext?.let { MicForegroundService.stopLevelTest(it) }
            pathBActive = false
        }
    }
}
