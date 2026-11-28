package com.vimalchaudhary07.neurogenai.model

data class WearableUiState(
    val isAvailable: Boolean = false,
    val hasPermission: Boolean = false,
    val isConnecting: Boolean = false,
    val connectedBrand: WearableBrand? = null,
    val heartRateBpm: Int? = null,
    val stepCount: Int? = null,
    val spO2Percent: Float? = null,
    val sleepHours: Float? = null,
    val stressScore: Int? = null,
    val hrvRmssd: Float? = null,
    val lastSyncTime: Long = 0L,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
)
