package com.vimalchaudhary07.neurogenai.llm

import com.vimalchaudhary07.neurogenai.model.DeviceProfileUi
import org.junit.Assert.*
import org.junit.Test

class ModelFitPolicyTest {
    private fun phone(total: Int, freeRam: Int, storage: Int = 16000, arm64: Boolean = true) =
        DeviceProfileUi(totalRamMb = total, availableRamMb = freeRam, cpuCoreCount = 8,
            freeStorageMb = storage, hardwareName = "Test", isHighEndChip = false,
            supportedHardware = arm64)

    @Test fun choosesByAvailableResources() {
        assertEquals("qwen25-05b-q8", ModelFitPolicy.recommend(phone(3600, 1600)))
        assertEquals("qwen25-15b-q8-short", ModelFitPolicy.recommend(phone(5700, 2700)))
        assertEquals("qwen25-15b-q8-long", ModelFitPolicy.recommend(phone(7600, 3500)))
        assertEquals("phi4-mini-q8", ModelFitPolicy.recommend(phone(11500, 6800)))
        assertEquals("qwen25-05b-q8", ModelFitPolicy.recommend(phone(11500, 1600)))
    }

    @Test fun insufficientOrUnsupportedDevicesHaveNoRecommendation() {
        assertNull(ModelFitPolicy.recommend(phone(2500, 1600)))
        assertNull(ModelFitPolicy.recommend(phone(8000, 1000)))
        assertNull(ModelFitPolicy.recommend(phone(8000, 4500, storage = 400)))
        assertNull(ModelFitPolicy.recommend(phone(8000, 4500, arm64 = false)))
    }

    @Test fun storageCanForceSmallerModelAndPublicChecksumsArePresent() {
        assertEquals("qwen25-05b-q8", ModelFitPolicy.recommend(phone(8000, 4500, storage = 1300)))
        val publicModels = MODEL_CATALOGUE.filter { it.directDownload }
        assertEquals(4, publicModels.size)
        assertTrue(publicModels.all { it.downloadUrl.startsWith("https://huggingface.co/") &&
            it.fileExtension == "task" && it.expectedSha256?.matches(Regex("[0-9a-f]{64}")) == true })
        assertEquals(4, publicModels.map { it.id }.toSet().size)
    }
}
