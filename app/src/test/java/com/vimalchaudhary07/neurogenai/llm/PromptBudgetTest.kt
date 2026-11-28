package com.vimalchaudhary07.neurogenai.llm

import org.junit.Assert.*
import org.junit.Test

class PromptBudgetTest {
    @Test fun shortPromptRemainsIntact() {
        assertEquals("Hello", PromptBudget.fit("Hello", 20) { it.length })
    }
    @Test fun trimsOldContextButKeepsBeginningAndEnd() {
        val prompt = "SAFETY: " + "x".repeat(5000) + "Latest question"
        val fitted = PromptBudget.fit(prompt, 1600) { it.length }
        assertTrue(fitted.length <= 1600)
        assertTrue(fitted.startsWith("SAFETY:"))
        assertTrue(fitted.endsWith("Latest question"))
    }
}
