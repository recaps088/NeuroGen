package com.vimalchaudhary07.neurogenai.llm

data class LlmModel(
    val id: String, val displayName: String, val developer: String,
    val parameterCount: String, val diskSizeMb: Int, val ramRequiredMb: Int,
    val tokensPerSecond: String, val qualityRating: Int, val personalityScore: String,
    val tier: ModelTier, val huggingFaceId: String, val downloadUrl: String,
    val recommendationReason: String, val fileExtension: String = "task",
    val expectedSha256: String? = null, val contextTokens: Int = 4096,
    val availableRamRequiredMb: Int = 1800, val license: String = "",
    val directDownload: Boolean = true,
) {
    val maxDownloadBytes: Long get() = diskSizeMb.toLong() * 1024 * 1024 * 110 / 100
}
enum class ModelTier { LITE, STANDARD, PERFORMANCE, FLAGSHIP }

// Published LiteRT Community task bundles. RAM estimates are not benchmarks.
val MODEL_CATALOGUE: List<LlmModel> = listOf(
    LlmModel(
        id = "qwen25-05b-q8", displayName = "Qwen 2.5 0.5B", developer = "Alibaba Qwen",
        parameterCount = "0.5B", diskSizeMb = 530, ramRequiredMb = 3200,
        tokensPerSecond = "Device dependent", qualityRating = 1, personalityScore = "Not benchmarked",
        tier = ModelTier.LITE, huggingFaceId = "litert-community/Qwen2.5-0.5B-Instruct",
        downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        recommendationReason = "Small download and short context; intended for limited-memory phones.",
        expectedSha256 = "e608953f169aeb1bd7b9155fec2559825e08453fc209b84eda3a781ed0452fd2", contextTokens = 1280, availableRamRequiredMb = 1400, license = "Apache-2.0",
    ),
    LlmModel(
        id = "qwen25-15b-q8-short", displayName = "Qwen 2.5 1.5B (Compact)", developer = "Alibaba Qwen",
        parameterCount = "1.5B", diskSizeMb = 1550, ramRequiredMb = 5200,
        tokensPerSecond = "Device dependent", qualityRating = 2, personalityScore = "Not benchmarked",
        tier = ModelTier.STANDARD, huggingFaceId = "litert-community/Qwen2.5-1.5B-Instruct",
        downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        recommendationReason = "Larger model with shorter context to limit memory use.",
        expectedSha256 = "8d867a7c93a6acf2892f08e0174e2f6f351ad256b7e3cfb6d6cd9c89794b42e0", contextTokens = 1280, availableRamRequiredMb = 2500, license = "Apache-2.0",
    ),
    LlmModel(
        id = "qwen25-15b-q8-long", displayName = "Qwen 2.5 1.5B (Extended)", developer = "Alibaba Qwen",
        parameterCount = "1.5B", diskSizeMb = 1550, ramRequiredMb = 6800,
        tokensPerSecond = "Device dependent", qualityRating = 3, personalityScore = "Not benchmarked",
        tier = ModelTier.PERFORMANCE, huggingFaceId = "litert-community/Qwen2.5-1.5B-Instruct",
        downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.task",
        recommendationReason = "Same weights as Compact, with more context capacity and higher RAM needs.",
        expectedSha256 = "2a662d1af6ca2c750bc047738d6f48441d4b6968062c24ef52fcff5d693291f6", contextTokens = 4096, availableRamRequiredMb = 3200, license = "Apache-2.0",
    ),
    LlmModel(
        id = "phi4-mini-q8", displayName = "Phi-4 Mini 3.8B", developer = "Microsoft",
        parameterCount = "3.8B", diskSizeMb = 3800, ramRequiredMb = 10500,
        tokensPerSecond = "Device dependent", qualityRating = 4, personalityScore = "Not benchmarked",
        tier = ModelTier.FLAGSHIP, huggingFaceId = "litert-community/Phi-4-mini-instruct",
        downloadUrl = "https://huggingface.co/litert-community/Phi-4-mini-instruct/resolve/main/Phi-4-mini-instruct_multi-prefill-seq_q8_ekv4096.task",
        recommendationReason = "Experimental larger option for high-memory devices; speed and response quality not benchmarked.",
        expectedSha256 = "88665a75f6a0b5083ce65255139212ff6da705d5f682edbbd109eae784b2173c", contextTokens = 4096, availableRamRequiredMb = 6200, license = "MIT",
    ),
    // Keep previously installed Gemma usable without bypassing publisher gating.
    LlmModel("gemma3-1b-task", "Gemma 3 1B (existing)", "Google / LiteRT Community", "1B",
        660, 3200, "Device dependent", 1, "Not benchmarked", ModelTier.LITE,
        "litert-community/Gemma3-1B-IT", "", "Previously installed model only.",
        availableRamRequiredMb = 1800, license = "Gemma terms", directDownload = false),
)
