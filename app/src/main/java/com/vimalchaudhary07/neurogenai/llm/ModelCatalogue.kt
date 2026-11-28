package com.vimalchaudhary07.neurogenai.llm

// Keep only packages intended for the current MediaPipe runtime.
 // GGUF models require a separate compatible engine and must not be offered here.
data class LlmModel(
    val id: String,
    val displayName: String,
    val developer: String,
    val parameterCount: String,
    val diskSizeMb: Int,
    val ramRequiredMb: Int,
    val tokensPerSecond: String,
    val qualityRating: Int,
    val personalityScore: String,
    val tier: ModelTier,
    val huggingFaceId: String,
    val downloadUrl: String,
    val recommendationReason: String,
    val fileExtension: String = "gguf",
)

enum class ModelTier { LITE, STANDARD, PERFORMANCE, FLAGSHIP }

val MODEL_CATALOGUE: List<LlmModel> = listOf(
    LlmModel(
        id = "gemma3-1b-task",
        displayName = "Gemma 3 1B (MediaPipe)",
        developer = "Google / LiteRT Community",
        parameterCount = "1B",
        diskSizeMb = 660,
        ramRequiredMb = 1800,
        tokensPerSecond = "Device dependent",
        qualityRating = 2,
        personalityScore = "Not evaluated",
        tier = ModelTier.LITE,
        huggingFaceId = "litert-community/Gemma3-1B-IT",
        downloadUrl = "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/Gemma3-1B-IT_multi-prefill-seq_q4_block128_ekv4096.task",
        recommendationReason = "Official Android inference package. Accept the Gemma licence on Hugging Face, download the .task file and import it from local storage.",
        fileExtension = "task",
    ),
)
