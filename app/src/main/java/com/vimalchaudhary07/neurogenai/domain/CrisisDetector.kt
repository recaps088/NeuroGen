package com.vimalchaudhary07.neurogenai.domain

import java.text.Normalizer
import java.util.Locale

/** Conservative phrase screen, not a clinical risk assessment. */
object CrisisDetector {
    private val keywords = setOf(
        "kill myself",
        "want to die",
        "end my life",
        "suicide",
        "self harm",
        "hurt myself",
        "can't go on",
        "no reason to live",
        "overdose",
        "not worth living",
        "better off dead",
        "end it all",
        "disappear forever",
        "don't want to be here",
        "life is not worth",
        "end the pain",
        "i wish i were dead",
        "i wish i was dead",
        "don't want to live",
        "do not want to live",
        "take my own life",
        "want to hurt myself",
        "mar jana chahta",
        "mar jana chahti",
        "jeena nahi chahta",
        "jeena nahi chahti",
        "आत्महत्या",
        "जीना नहीं चाहता",
        "जीना नहीं चाहती",
        "मर जाना चाहता",
        "मर जाना चाहती",
        "खुद को नुकसान",
    )

    fun detect(text: String): Boolean {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .replace('’', '\'')
            .replace(Regex("[\\p{Punct}&&[^']]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return keywords.any { keyword -> normalized.contains(keyword) }
    }
}
