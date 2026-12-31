package io.github.kourosh242.benevis.speech

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import io.github.kourosh242.benevis.PersianText

/**
 * Shenava Rizeh v1.6 (Zipformer2 transducer, int8) through sherpa-onnx, with Silero VAD.
 * Files are read from the APK assets; nothing is copied to storage.
 *
 * The Persian language is built into the encoder, so no language setting is passed.
 * Decoding is modified beam search (4 paths), as in the upstream sherpa-onnx example.
 * The decoded text passes through [PersianText] before it is returned.
 */
class SherpaRizehEngine private constructor(
    private val assets: AssetManager,
    private val recognizer: OfflineRecognizer,
) : SpeechEngine {

    override val name: String = "shenava-rizeh-v1.6-int8"

    override fun decode(samples: FloatArray): String {
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(samples, SAMPLE_RATE_HZ)
            recognizer.decode(stream)
            return PersianText.normalize(recognizer.getResult(stream).text)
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
                    transducer = OfflineTransducerModelConfig(
                        encoder = "$MODEL_DIR/encoder.int8.onnx",
                        decoder = "$MODEL_DIR/decoder.int8.onnx",
                        joiner = "$MODEL_DIR/joiner.int8.onnx",
                    ),
                    tokens = "$MODEL_DIR/tokens.txt",
                    numThreads = threads,
                    debug = false,
                    provider = "cpu",
                ),
                decodingMethod = "modified_beam_search",
                maxActivePaths = 4,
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
        // One window per call: the native VAD makes one speech decision for each call.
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
