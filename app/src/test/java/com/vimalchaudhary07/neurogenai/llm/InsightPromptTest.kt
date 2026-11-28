package com.vimalchaudhary07.neurogenai.llm

import org.junit.Assert.*
import org.junit.Test

class InsightPromptTest {
    @Test fun usesOnlyBoundedQuotedRecords() {
        val prompt = InsightPrompt.build(listOf("first discarded") + List(12) { "record $it " + "a".repeat(1500) }, InsightKind.SESSION)
        assertFalse(prompt.contains("first discarded"))
        assertTrue(prompt.contains("record 11"))
        assertTrue(prompt.contains("Do not diagnose"))
        assertTrue(prompt.length < 6000)
    }
    @Test fun journalPromptUsesSelectedText() {
        val prompt = InsightPrompt.build(listOf("I went for a walk."), InsightKind.JOURNAL)
        assertTrue(prompt.contains("selected journal entry"))
        assertTrue(prompt.contains("\"I went for a walk.\""))
    }
}
