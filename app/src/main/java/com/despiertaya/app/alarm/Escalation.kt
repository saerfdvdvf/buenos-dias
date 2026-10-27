package com.despiertaya.app.alarm

/**
 * Progressive escalation rules. Every full minute the challenge stays unsolved the level rises,
 * up to [MAX_LEVEL]. Pure logic, no Android dependencies.
 */
object Escalation {
    const val MAX_LEVEL = 5

    /**
     * Hard cap for the ringing screen flash frequency. WCAG 2.3.1 allows at most 3 flashes per
     * second; we stay well below it even at maximum escalation.
     */
    const val MAX_FLASH_HZ = 2.0

    private const val MINUTE_MS = 60_000L

    fun level(elapsedMs: Long, enabled: Boolean): Int {
        if (!enabled || elapsedMs <= 0) return 0
        return (elapsedMs / MINUTE_MS).toInt().coerceAtMost(MAX_LEVEL)
    }

    private fun clamp(level: Int) = level.coerceIn(0, MAX_LEVEL)

    /** Red/black flash cycles per second: 1 Hz at level 0, never above [MAX_FLASH_HZ]. */
    fun flashHz(level: Int): Double = (1.0 + 0.25 * clamp(level)).coerceAtMost(MAX_FLASH_HZ)

    /** Speed multiplier for the generated alarm sounds. */
    fun toneTempo(level: Int): Float = 1f + 0.2f * clamp(level)

    /** Pitch multiplier for the generated alarm sounds. */
    fun tonePitch(level: Int): Float = 1f + 0.08f * clamp(level)

    /** Waveform `[delay, on, off]` in ms, repeated from index 1. Pauses shrink as the level rises. */
    fun vibrationPattern(level: Int): LongArray {
        val l = clamp(level)
        return longArrayOf(0L, 700L - 80L * l, 400L - 60L * l)
    }
}
