package io.github.kourosh242.benevis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictationStateMachineTest {

    @Test
    fun happyPathWalksAllPhasesInOrder() {
        val sm = DictationStateMachine()
        assertEquals(DictationPhase.IDLE, sm.phase)
        val gen = sm.beginLoading()!!
        assertEquals(DictationPhase.LOADING, sm.phase)
        assertTrue(sm.recordingStarted(gen))
        assertEquals(DictationPhase.RECORDING, sm.phase)
        assertTrue(sm.tick())
        assertEquals(DictationPhase.PROCESSING, sm.phase)
        assertTrue(sm.finished(gen))
        assertEquals(DictationPhase.IDLE, sm.phase)
    }

    @Test
    fun secondStartWhileBusyIsRefused() {
        val sm = DictationStateMachine()
        assertNotNull(sm.beginLoading())
        assertNull(sm.beginLoading())
        assertTrue(sm.busy)
    }

    @Test
    fun tickOnlyFromRecording() {
        val sm = DictationStateMachine()
        assertFalse(sm.tick()) // idle
        val gen = sm.beginLoading()!!
        assertFalse(sm.tick()) // loading
        sm.recordingStarted(gen)
        assertTrue(sm.tick())
        assertFalse(sm.tick()) // second tick while processing is ignored
    }

    @Test
    fun finishedOnlyFromProcessingOfSameGeneration() {
        val sm = DictationStateMachine()
        val gen = sm.beginLoading()!!
        assertFalse(sm.finished(gen)) // not processing yet
        sm.recordingStarted(gen)
        sm.tick()
        assertFalse(sm.finished(gen + 1)) // wrong generation
        assertTrue(sm.finished(gen))
        assertFalse(sm.finished(gen)) // already finished
    }

    @Test
    fun resetRejectsLateLoadAndLateResult() {
        val sm = DictationStateMachine()
        val gen = sm.beginLoading()!!
        sm.reset() // cancel while loading
        assertFalse(sm.isLoadingCurrent(gen))
        assertFalse(sm.recordingStarted(gen))
        assertEquals(DictationPhase.IDLE, sm.phase)

        val gen2 = sm.beginLoading()!!
        sm.recordingStarted(gen2)
        sm.tick()
        sm.reset() // cancel while processing
        assertFalse(sm.finished(gen2)) // late decode result must be ignored
        assertEquals(DictationPhase.IDLE, sm.phase)
    }

    @Test
    fun generationAdvancesForEveryDictation() {
        val sm = DictationStateMachine()
        val a = sm.beginLoading()!!
        sm.reset()
        val b = sm.beginLoading()!!
        assertNotEquals(a, b)
        assertFalse(sm.isLoadingCurrent(a))
        assertTrue(sm.isLoadingCurrent(b))
    }

    @Test
    fun resetFromIdleIsHarmless() {
        val sm = DictationStateMachine()
        sm.reset()
        assertEquals(DictationPhase.IDLE, sm.phase)
        assertFalse(sm.busy)
    }

    @Test
    fun recordingCannotStartTwice() {
        val sm = DictationStateMachine()
        val gen = sm.beginLoading()!!
        assertTrue(sm.recordingStarted(gen))
        assertFalse(sm.recordingStarted(gen))
    }

    private fun assertNotNull(v: Any?) = assertTrue("expected a value", v != null)
}
