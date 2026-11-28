package com.vimalchaudhary07.neurogenai.llm

internal object PromptBudget {
    fun fit(prompt: String, tokenBudget: Int, countTokens: (String) -> Int): String {
        require(tokenBudget > 0)
        if (countTokens(prompt) <= tokenBudget) return prompt
        val head = prompt.take(minOf(1100, prompt.length / 2))
        var tailLength = (prompt.length - head.length).coerceAtMost(3000)
        while (tailLength >= 80) {
            val candidate = head + "\n[Earlier context omitted]\n" + prompt.takeLast(tailLength)
            if (countTokens(candidate) <= tokenBudget) return candidate
            tailLength = tailLength * 3 / 4
        }
        error("Prompt is too long for this model. Try a shorter message or extended-context model.")
    }
}
