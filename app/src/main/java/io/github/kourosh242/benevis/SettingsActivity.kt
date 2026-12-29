package io.github.kourosh242.benevis

import android.os.Bundle
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var settings: Settings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        settings = Settings(this)

        val pathGroup = findViewById<RadioGroup>(R.id.recordingPathGroup)
        pathGroup.check(
            if (settings.recordingPath == 1) R.id.pathB else R.id.pathA
        )
        pathGroup.setOnCheckedChangeListener { _, checkedId ->
            settings.recordingPath = if (checkedId == R.id.pathB) 1 else 0
            EventLog.add("recording path = ${settings.recordingPath}")
        }

        val threadsSeek = findViewById<SeekBar>(R.id.threadsSeek)
        val threadsValue = findViewById<TextView>(R.id.threadsValue)
        threadsSeek.progress = (settings.threadCount - 1).coerceIn(0, 6)
        threadsValue.text = settings.threadCount.toString()
        threadsSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress + 1
                threadsValue.text = value.toString()
                if (fromUser) settings.threadCount = value
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        val idleSeek = findViewById<SeekBar>(R.id.idleSeek)
        val idleValue = findViewById<TextView>(R.id.idleValue)
        // SeekBar maps 0..10 -> 10..120 seconds in 10s steps.
        idleSeek.progress = ((settings.idleTimeoutSeconds - 10) / 10).coerceIn(0, 10)
        idleValue.text = settings.idleTimeoutSeconds.toString()
        idleSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = 10 + progress * 10
                idleValue.text = value.toString()
                if (fromUser) settings.idleTimeoutSeconds = value
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }
}
