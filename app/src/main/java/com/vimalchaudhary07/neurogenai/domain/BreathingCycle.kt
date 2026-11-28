package com.vimalchaudhary07.neurogenai.domain

/** A gentle breathing cue, not a physiological measurement. */
object BreathingCycle {
    const val DURATION_SECONDS = 60
    data class Cue(val label: String, val secondsLeft: Int)
    fun cue(elapsedSeconds: Int): Cue {
        val position = elapsedSeconds.coerceAtLeast(0) % 10
        return if (position < 4) Cue("Breathe in gently", 4 - position)
        else Cue("Breathe out gently", 10 - position)
    }
}
