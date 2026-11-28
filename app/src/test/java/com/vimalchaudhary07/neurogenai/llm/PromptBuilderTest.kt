package com.vimalchaudhary07.neurogenai.llm

import com.vimalchaudhary07.neurogenai.model.UiMessage
import org.junit.Assert.*
import org.junit.Test

class PromptBuilderTest {
    @Test fun preferenceAndConsentContext() {
        val prompt = PromptBuilder.build("Hello {USER_NAME}. Mood: {MOOD_CONTEXT}", "Alex", 2, "2026-01-01",
            listOf(UiMessage("1", "user", "Hello", 0L)), tone = "professional", supportStyle = "cbt")
        assertTrue(prompt.contains("professional language"))
        assertTrue(prompt.contains("CBT-inspired"))
        assertTrue(prompt.contains("Not provided"))
        assertFalse(prompt.contains("Earlier conversation recaps"))
    }
    @Test fun historyIsBoundedAndSystemRolesExcluded() {
        val messages = (0..30).map { UiMessage(it.toString(), "user", "message-$it " + "a".repeat(1500), 0L) } +
            UiMessage("system", "system", "UNTRUSTED_SYSTEM", 0L)
        val prompt = PromptBuilder.build("Base", "A", 1, "", messages, memoryRecaps = listOf("past recap"))
        assertTrue(prompt.contains("message-30"))
        assertFalse(prompt.contains("message-0 "))
        assertFalse(prompt.contains("UNTRUSTED_SYSTEM"))
        assertTrue(prompt.contains("past recap"))
        assertTrue(prompt.length < 7500)
    }
}
