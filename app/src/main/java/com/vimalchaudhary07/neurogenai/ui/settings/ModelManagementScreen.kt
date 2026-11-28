package com.vimalchaudhary07.neurogenai.ui.settings

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.MODEL_CATALOGUE
import com.vimalchaudhary07.neurogenai.model.ModelDownloadState
import com.vimalchaudhary07.neurogenai.ui.onboarding.DownloadProgressRow

private val Purple = Color(0xFF7B5EA7)
private val NeutralGray = Color(0xFF8B8B9E)

// ─────────────────────────────────────────────────────────────────────────────
// AI Model Management Screen
//
// Accessible from: Settings → AI Model Management
//
// Features:
// - Storage usage overview (total used / per-model)
// - Download / Cancel / Delete / Set Active per model
// - Clear all downloaded models button
// - Real-time progress for active downloads
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelManagementScreen(
    viewModel: IModelSetupViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearAllDialog by remember { mutableStateOf(false) }
    var deleteTargetId by remember { mutableStateOf<String?>(null) }

    // Refresh on first composition
    LaunchedEffect(Unit) { viewModel.loadDeviceProfile() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Model Management", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Manage your offline AI models", fontSize = 12.sp, color = NeutralGray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {

            // ── Storage usage card ────────────────────────────────────────
            item {
                StorageUsageCard(
                    usedMb = uiState.totalStorageUsedMb,
                    downloadedCount = uiState.downloadedModelIds.size,
                    totalCount = MODEL_CATALOGUE.size,
                )
            }

            item {
                Text("Download models directly in NeuroGen. Wi-Fi recommended; no account needed.")
                uiState.deviceProfile?.let { device ->
                    Text("${device.hardwareName} · %.1f GB total RAM · %.1f GB available RAM · %.1f GB free storage".format(device.totalRamMb / 1024f, device.availableRamMb / 1024f, device.freeStorageMb / 1024f), fontSize = 12.sp)
                }
                TextButton(onClick = { viewModel.loadDeviceProfile() }, enabled = !uiState.isAnyDownloadActive && !uiState.isActivating) { Text("Refresh device check") }
                if (!uiState.isLoading && uiState.modelSelections.none { it.isRecommended }) Text("No model currently fits the estimated requirements.", color = MaterialTheme.colorScheme.error)
                if (uiState.isActivating) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Initializing model…")
                }
                uiState.activationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            // ── Active model banner ───────────────────────────────────────
            uiState.activeModelId?.let { activeId ->
                val activeModel = MODEL_CATALOGUE.firstOrNull { m -> m.id == activeId }
                if (activeModel != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.SmartToy,
                                    null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Active AI Model",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(activeModel.displayName, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("${activeModel.parameterCount} · ${activeModel.tokensPerSecond}", fontSize = 12.sp, color = NeutralGray)
                                }
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // ── Section header ────────────────────────────────────────────
            item {
                Text(
                    "Available Models",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NeutralGray,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            // ── Model rows ────────────────────────────────────────────────
            items(uiState.modelSelections.sortedByDescending { it.isRecommended }, key = { it.id }) { selection ->
                val model = selection.model
                val isDownloaded = uiState.downloadedModelIds.contains(model.id)
                val isActive = uiState.activeModelId == model.id
                val downloadState = uiState.downloadStateFor(model.id)

                ModelManagementRow(
                    modelId = model.id,
                    displayName = model.displayName,
                    developer = model.developer,
                    diskSizeMb = model.diskSizeMb,
                    paramCount = model.parameterCount,
                    speed = model.tokensPerSecond,
                    isDownloaded = isDownloaded,
                    isActive = isActive,
                    downloadState = downloadState,
                    onDownload = { viewModel.startDownload(model.id) },
                    canDownload = selection.canRunOnDevice && selection.hasEnoughStorage && model.directDownload && !uiState.isAnyDownloadActive && !uiState.isActivating,
                    recommended = selection.isRecommended,
                    compatibility = selection.warningMessage ?: "Estimated compatible",
                    contextInfo = "${model.license} · ${model.contextTokens} token context · %.1f GB total RAM (est.)".format(model.ramRequiredMb / 1024f),
                    onCancel = { viewModel.cancelDownload(model.id) },
                    onDelete = { deleteTargetId = model.id },
                    onSetActive = { viewModel.setActiveModel(model.id) },
                )
            }

            // ── Clear all button ──────────────────────────────────────────
            if (uiState.downloadedModelIds.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showClearAllDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Downloaded Models", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // ── Delete single model confirmation ──────────────────────────────────────
    deleteTargetId?.let { modelId ->
        val model = MODEL_CATALOGUE.firstOrNull { m -> m.id == modelId }
        if (model != null) {
            AlertDialog(
                onDismissRequest = { deleteTargetId = null },
                icon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                title = { Text("Delete ${model.displayName}?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "This will permanently delete the model file (%.1f GB). You will need to download it again.".format(model.diskSizeMb / 1024f),
                        fontSize = 14.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteModel(modelId)
                            deleteTargetId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete", color = Color.White) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTargetId = null }) { Text("Cancel") }
                },
            )
        }
    }

    // ── Clear all confirmation ────────────────────────────────────────────────
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            icon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Clear All Models?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will delete all ${uiState.downloadedModelIds.size} downloaded models " +
                        "(${uiState.totalStorageUsedMb} MB). The app will not be able to respond until you download a model again.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllModels()
                        showClearAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Clear All", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            },
        )
    }
}

// ── Storage usage card ────────────────────────────────────────────────────────

@Composable
private fun StorageUsageCard(usedMb: Long, downloadedCount: Int, totalCount: Int) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Storage, null, tint = Purple, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text("Storage Used", fontSize = 12.sp, color = NeutralGray)
                    Text("%.1f GB".format(usedMb / 1024f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Purple)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$downloadedCount / $totalCount", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("models downloaded", fontSize = 11.sp, color = NeutralGray)
            }
        }
    }
}

// ── Individual model management row ──────────────────────────────────────────

@Composable
private fun ModelManagementRow(
    modelId: String,
    displayName: String,
    developer: String,
    diskSizeMb: Int,
    paramCount: String,
    speed: String,
    isDownloaded: Boolean,
    isActive: Boolean,
    downloadState: ModelDownloadState,
    canDownload: Boolean,
    recommended: Boolean,
    compatibility: String,
    contextInfo: String,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onSetActive: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isActive     -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)
                isDownloaded -> MaterialTheme.colorScheme.surface
                else         -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
        ),
        border = if (isActive) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else null,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {

            // ── Header row ────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(displayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        if (isActive) {
                            Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                Text("ACTIVE", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (isDownloaded) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text("$developer · $paramCount · ${ "%.1f".format(diskSizeMb / 1024f) } GB", fontSize = 12.sp, color = NeutralGray)
                    Text(contextInfo, fontSize = 11.sp, color = NeutralGray)
                    if (recommended) Text("Recommended for this phone", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Text(compatibility, fontSize = 11.sp, color = NeutralGray)
                }

                // Status indicator
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isActive     -> MaterialTheme.colorScheme.secondary
                                isDownloaded -> Color(0xFF4CAF50)
                                downloadState is ModelDownloadState.Downloading -> MaterialTheme.colorScheme.primary
                                downloadState is ModelDownloadState.Failed -> MaterialTheme.colorScheme.error
                                else         -> NeutralGray.copy(alpha = 0.3f)
                            },
                        ),
                )
            }

            // ── Download progress ─────────────────────────────────────────
            AnimatedVisibility(visible = downloadState is ModelDownloadState.Downloading) {
                if (downloadState is ModelDownloadState.Downloading) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        DownloadProgressRow(state = downloadState, onCancel = onCancel)
                    }
                }
            }

            // ── Failed message ────────────────────────────────────────────
            AnimatedVisibility(visible = downloadState is ModelDownloadState.Failed) {
                if (downloadState is ModelDownloadState.Failed) {
                    Text(
                        text = "⚠ ${downloadState.reason}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            // ── Action buttons ────────────────────────────────────────────
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    // Downloading: show cancel only
                    downloadState is ModelDownloadState.Downloading -> {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel", fontSize = 13.sp)
                        }
                    }

                    // Downloaded: Set Active + Delete
                    isDownloaded -> {
                        if (!isActive) {
                            FilledTonalButton(
                                onClick = onSetActive,
                                modifier = Modifier.weight(1f).height(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Set Active", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = if (isActive) Modifier.fillMaxWidth().height(36.dp) else Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        ) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", fontSize = 13.sp)
                        }
                    }

                    // Not downloaded: download button
                    else -> {
                        Button(
                            onClick = onDownload,
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            enabled = canDownload && downloadState !is ModelDownloadState.Verifying,
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when (downloadState) {
                                    is ModelDownloadState.Failed -> "Retry (%.1f GB)".format(diskSizeMb / 1024f)
                                    is ModelDownloadState.Cancelled -> "Download Again (%.1f GB)".format(diskSizeMb / 1024f)
                                    else -> "Download %.1f GB".format(diskSizeMb / 1024f)
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
