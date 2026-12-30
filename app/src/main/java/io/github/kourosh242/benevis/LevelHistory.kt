package io.github.kourosh242.benevis

/** The newest [capacity] microphone levels, newest first. */
class LevelHistory(val capacity: Int) {
    private val values = FloatArray(capacity)

    /** How many levels were ever pushed; gives each one a stable position in the stroke. */
    var total: Int = 0
        private set

    fun push(level: Float) {
        values[total % capacity] = level.coerceIn(0f, 1f)
        total++
    }

    /** [age] 0 is the newest level. Positions not yet filled are silent. */
    operator fun get(age: Int): Float =
        if (age < 0 || age >= minOf(total, capacity)) 0f else values[(total - 1 - age) % capacity]

    fun clear() {
        values.fill(0f)
        total = 0
    }
}
