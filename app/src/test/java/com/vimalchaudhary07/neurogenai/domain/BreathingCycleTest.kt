package com.vimalchaudhary07.neurogenai.domain

import org.junit.Assert.*
import org.junit.Test

class BreathingCycleTest {
    @Test fun phasesAndCycleBoundaries() {
        assertEquals(BreathingCycle.Cue("Breathe in gently", 4), BreathingCycle.cue(0))
        assertEquals(BreathingCycle.Cue("Breathe in gently", 1), BreathingCycle.cue(3))
        assertEquals(BreathingCycle.Cue("Breathe out gently", 6), BreathingCycle.cue(4))
        assertEquals(BreathingCycle.Cue("Breathe out gently", 1), BreathingCycle.cue(9))
        assertEquals(BreathingCycle.cue(0), BreathingCycle.cue(10))
        assertEquals(BreathingCycle.cue(0), BreathingCycle.cue(-1))
    }
}
