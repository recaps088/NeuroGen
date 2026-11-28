package com.vimalchaudhary07.neurogenai.startup

import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StartupCoordinator @Inject constructor(
    private val initializationManager: AppInitializationManager,
) {
    val state: StateFlow<StartupState> = initializationManager.state

    fun start() {
        initializationManager.startInitialization()
    }

    suspend fun retry() {
        initializationManager.retry()
    }
}
