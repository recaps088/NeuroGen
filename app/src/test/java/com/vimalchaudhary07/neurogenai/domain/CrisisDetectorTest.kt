package com.vimalchaudhary07.neurogenai.domain

import org.junit.Assert.*
import org.junit.Test

class CrisisDetectorTest {
    @Test fun recognizesEnglishAndHindiSignals() {
        assertTrue(CrisisDetector.detect("I want to DIE"))
        assertTrue(CrisisDetector.detect("I might self-harm"))
        assertTrue(CrisisDetector.detect("I don’t want to live"))
        assertTrue(CrisisDetector.detect("मैं जीना नहीं चाहता"))
        assertTrue(CrisisDetector.detect("jeena nahi chahti"))
    }
    @Test fun ordinaryMoodTextDoesNotTrigger() {
        assertFalse(CrisisDetector.detect("I feel stressed about my exam."))
        assertFalse(CrisisDetector.detect("Today was a good day."))
    }
}
