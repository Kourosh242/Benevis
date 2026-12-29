package io.github.kourosh242.benevis

/** Phases of one dictation. */
enum class DictationPhase { IDLE, LOADING, RECORDING, PROCESSING }

/**
 * Pure state machine for one dictation. It holds no Android types, so every transition
 * can be tested on the JVM.
 *
 * Each dictation has a generation number. Work started in an earlier generation (a model
 * load, a late decode result, a late audio callback) is rejected once [reset] has run,
 * which is what makes cancel discard late results.
 *
 * Legal transitions:
 *   IDLE --beginLoading--> LOADING --recordingStarted--> RECORDING --tick--> PROCESSING --finished--> IDLE
 *   any phase --reset--> IDLE (and the generation advances)
 */
class DictationStateMachine {

    var phase: DictationPhase = DictationPhase.IDLE
        private set

    var generation: Int = 0
        private set

    val busy: Boolean get() = phase != DictationPhase.IDLE

    /** Starts a new dictation. Returns its generation, or null if one is already running. */
    fun beginLoading(): Int? {
        if (busy) return null
        phase = DictationPhase.LOADING
        generation++
        return generation
    }

    /** True if [gen] is still the loading dictation (a model load result may be used). */
    fun isLoadingCurrent(gen: Int): Boolean = phase == DictationPhase.LOADING && gen == generation

    /** Capture started. Only legal while loading the same generation. */
    fun recordingStarted(gen: Int): Boolean {
        if (!isLoadingCurrent(gen)) return false
        phase = DictationPhase.RECORDING
        return true
    }

    /** Tick pressed. Only legal while recording. */
    fun tick(): Boolean {
        if (phase != DictationPhase.RECORDING) return false
        phase = DictationPhase.PROCESSING
        return true
    }

    /** Decoding finished. Only legal while processing the same generation. */
    fun finished(gen: Int): Boolean {
        if (phase != DictationPhase.PROCESSING || gen != generation) return false
        phase = DictationPhase.IDLE
        return true
    }

    /** Cancel or abort from any phase. Advances the generation so late work is rejected. */
    fun reset() {
        generation++
        phase = DictationPhase.IDLE
    }
}
