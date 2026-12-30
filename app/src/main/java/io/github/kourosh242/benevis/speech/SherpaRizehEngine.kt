package io.github.kourosh242.benevis.speech

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig

/**
 * Shenava Rizeh v1.0 (NeMo FastConformer CTC, int8) through sherpa-onnx, with Silero VAD.
 * The model files are read from the APK assets; nothing is copied to storage.
 *
 * Rizeh uses no per-feature normalization (normalize_type is empty), so none is set here.
 */
class SherpaRizehEngine private constructor(
    private val assets: AssetManager,
    private val recognizer: OfflineRecognizer,
) : SpeechEngine {

    override val name: String = "shenava-rizeh-v1.0-int8"

    override fun decode(samples: FloatArray): String {
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(samples, SAMPLE_RATE_HZ)
            recognizer.decode(stream)
            return recognizer.getResult(stream).text.trim()
        } finally {
            stream.release()
        }
    }

    override fun newSegmenter(): SegmentDetector = SherpaSegmenter(Vad(assets, vadConfig()))

    override fun release() {
        recognizer.release()
    }

    companion object {
        const val MODEL_DIR = "models/rizeh"
        const val VAD_MODEL = "models/silero_vad.onnx"

        /** Loads the recognizer. Slow (seconds); call from a background thread. */
        fun load(assets: AssetManager, threads: Int): SherpaRizehEngine {
            val config = OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = SAMPLE_RATE_HZ, featureDim = 80, dither = 0f),
                modelConfig = OfflineModelConfig(
                    nemo = OfflineNemoEncDecCtcModelConfig(model = "$MODEL_DIR/model.int8.onnx"),
                    tokens = "$MODEL_DIR/tokens.txt",
                    numThreads = threads,
                    debug = false,
                    provider = "cpu",
                ),
                decodingMethod = "greedy_search",
            )
            return SherpaRizehEngine(assets, OfflineRecognizer(assets, config))
        }

        /**
         * maxSpeechDuration is about 12 s: longer speech is cut into segments by the VAD, so
         * nothing is ever decoded as one long unsegmented block.
         */
        fun vadConfig(): VadModelConfig = VadModelConfig(
            sileroVadModelConfig = SileroVadModelConfig(
                model = VAD_MODEL,
                threshold = 0.5f,
                minSilenceDuration = 0.5f,
                minSpeechDuration = 0.25f,
                windowSize = VAD_WINDOW,
                maxSpeechDuration = 12f,
            ),
            sampleRate = SAMPLE_RATE_HZ,
            numThreads = 1,
            provider = "cpu",
            debug = false,
        )
    }
}

private const val VAD_WINDOW = 512

private class SherpaSegmenter(private val vad: Vad) : SegmentDetector {
    override fun accept(samples: FloatArray): List<FloatArray> {
        // sherpa-onnx merges the decision of all windows in one call, so feed one at a time.
        forEachWindow(samples, VAD_WINDOW) { vad.acceptWaveform(it) }
        return drain()
    }

    override fun flush(): List<FloatArray> {
        vad.flush()
        return drain()
    }

    private fun drain(): List<FloatArray> {
        val out = ArrayList<FloatArray>()
        while (!vad.empty()) {
            out.add(padWithSilence(vad.front().samples))
            vad.pop()
        }
        return out
    }

    override fun release() = vad.release()
}
