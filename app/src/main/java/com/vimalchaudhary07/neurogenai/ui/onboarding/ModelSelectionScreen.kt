package com.vimalchaudhary07.neurogenai.ui.onboarding

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.model.*

private val GoldBadge = Color(0xFFD4AF37)
private val NeutralGray = Color(0xFF8B8B9E)

@Composable
fun ModelSelectionScreen(
    viewModel: IModelSetupViewModel,
    onSetupComplete: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sortedModels = remember(uiState.modelSelections) {
        uiState.modelSelections.sortedWith(
            compareByDescending<ModelSelectionUi> { it.isRecommended }
                .thenByDescending { it.model.qualityRating },
        )
    }

    val recommendedModelId = remember(uiState.modelSelections) {
        uiState.modelSelections.firstOrNull { it.isRecommended }?.model?.id
    }
    var expandedModelId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadDeviceProfile()
    }

    LaunchedEffect(recommendedModelId) {
        if (expandedModelId == null && recommendedModelId != null) {
            expandedModelId = recommendedModelId
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .safeDrawingPadding(),
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Choose Your AI Brain",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "NeuroGen detected your device",
                fontSize = 14.sp,
                color = NeutralGray,
            )

            // Device profile card
            uiState.deviceProfile?.let { device ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "📱 ${device.tierLabel} Device",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${device.totalRamMb / 1024} GB RAM · %.1f GB free".format(device.freeStorageMb / 1024f),
                                fontSize = 13.sp,
                                color = NeutralGray,
                            )
                        }
                    }
                }
            }

            Text("Choose a model and download it directly here. No account or browser required. Wi-Fi is recommended for large downloads.", fontSize = 12.sp)
            uiState.deviceProfile?.let { device ->
                Text("${device.hardwareName} · ${device.cpuCoreCount} CPU cores · %.1f GB RAM currently available".format(device.availableRamMb / 1024f), fontSize = 12.sp)
            }
            TextButton(onClick = { viewModel.loadDeviceProfile() }, enabled = !uiState.isAnyDownloadActive && !uiState.isActivating) { Text("Refresh device check") }
            if (!uiState.isLoading && recommendedModelId == null) {
                Text("No model fits the current RAM and storage estimates. Close other apps, free storage, or continue without AI.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            if (uiState.isActivating) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text("Initializing offline AI model…")
            }
            uiState.activationError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

            // Model list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                val recommendedItem = sortedModels.firstOrNull { it.isRecommended }
                if (recommendedItem != null) {
                    item {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = GoldBadge.copy(alpha = 0.5f))
                                Text(
                                    text = " ⭐ RECOMMENDED ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBadge,
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = GoldBadge.copy(alpha = 0.5f))
                            }
                            ModelCard(
                                selection = recommendedItem,
                                isExpanded = expandedModelId == recommendedItem.model.id,
                                isSelected = uiState.selectedModelId == recommendedItem.model.id,
                                isActive = uiState.activeModelId == recommendedItem.model.id,
                                isDownloaded = uiState.downloadedModelIds.contains(recommendedItem.model.id),
                                downloadState = uiState.downloadStateFor(recommendedItem.model.id),
                                onCardTapped = {
                                    expandedModelId = if (expandedModelId == recommendedItem.model.id) null else recommendedItem.model.id
                                    viewModel.selectModel(recommendedItem.model.id)
                                },
                                downloadAllowed = !uiState.isAnyDownloadActive && !uiState.isActivating,
                                onDownloadTapped = {
                                    viewModel.selectModel(recommendedItem.model.id)
                                    viewModel.startDownload(recommendedItem.model.id)
                                },
                                onCancelTapped = { viewModel.cancelDownload(recommendedItem.model.id) },
                                onSetActiveTapped = { viewModel.setActiveModel(recommendedItem.model.id) },
                            )
                        }
                    }
                }

                val otherModels = sortedModels.filter { !it.isRecommended }
                if (otherModels.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
                            Text(
                                text = " All Models ",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeutralGray,
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
                        }
                    }

                    items(otherModels, key = { it.model.id }) { selection ->
                        ModelCard(
                            selection = selection,
                            isExpanded = expandedModelId == selection.model.id,
                            isSelected = uiState.selectedModelId == selection.model.id,
                            isActive = uiState.activeModelId == selection.model.id,
                            isDownloaded = uiState.downloadedModelIds.contains(selection.model.id),
                            downloadState = uiState.downloadStateFor(selection.model.id),
                            onCardTapped = {
                                expandedModelId = if (expandedModelId == selection.model.id) null else selection.model.id
                                viewModel.selectModel(selection.model.id)
                            },
                            downloadAllowed = !uiState.isAnyDownloadActive && !uiState.isActivating,
                                onDownloadTapped = {
                                viewModel.selectModel(selection.model.id)
                                viewModel.startDownload(selection.model.id)
                            },
                            onCancelTapped = { viewModel.cancelDownload(selection.model.id) },
                            onSetActiveTapped = { viewModel.setActiveModel(selection.model.id) },
                        )
                    }
                }
            }

            // "Start NeuroGen" button once any model is ready
            if (uiState.isModelReady && !uiState.isActivating) {
                Button(
                    onClick = onSetupComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Text(
                        text = "Start NeuroGen →",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            } else {
                TextButton(onClick = onSetupComplete, enabled = !uiState.isActivating &&
                    uiState.downloadStates.values.none { it is ModelDownloadState.Downloading || it is ModelDownloadState.Verifying },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text("Continue without AI · set up later in Settings")
                }
            }
        }
    }
}

// ── Model Card ────────────────────────────────────────────────────────────────

@Composable
fun ModelCard(
    selection: ModelSelectionUi,
    isExpanded: Boolean,
    isSelected: Boolean,
    isActive: Boolean,
    isDownloaded: Boolean,
    downloadState: ModelDownloadState,
    onCardTapped: () -> Unit,
    downloadAllowed: Boolean = true,
    onDownloadTapped: () -> Unit,
    onCancelTapped: () -> Unit,
    onSetActiveTapped: () -> Unit,
) {
    val model = selection.model
    val borderStroke = when {
        isActive       -> BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        selection.isRecommended -> BorderStroke(2.dp, GoldBadge)
        isSelected     -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else           -> BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardTapped() },
        shape = RoundedCornerShape(20.dp),
        border = borderStroke,
        colors = CardDefaults.cardColors(
            containerColor = when {
                isActive   -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.18f)
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                else       -> MaterialTheme.colorScheme.surface
            },
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // ── Header ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = model.displayName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (isActive) {
                            Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                Text("ACTIVE", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                        if (isDownloaded && !isActive) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(text = model.developer, fontSize = 12.sp, color = NeutralGray)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = NeutralGray,
                    )
                }
            }

            Text(if (selection.canRunOnDevice && (selection.hasEnoughStorage || isDownloaded)) "Estimated compatible" else "Not recommended for current device resources", fontSize = 11.sp,
                color = if (selection.canRunOnDevice && (selection.hasEnoughStorage || isDownloaded)) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
            Text("${model.license} · ${model.contextTokens} token context", fontSize = 11.sp, color = NeutralGray)
            // ── Compact download row (always visible even when collapsed) ──
            if (!isDownloaded) {
                Spacer(modifier = Modifier.height(8.dp))
                when (downloadState) {
                    is ModelDownloadState.Idle, is ModelDownloadState.Cancelled -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "%.1f GB · %.1f GB RAM".format(model.diskSizeMb / 1024f, model.ramRequiredMb / 1024f),
                                fontSize = 12.sp,
                                color = NeutralGray,
                            )
                            FilledTonalButton(
                                onClick = onDownloadTapped,
                                enabled = downloadAllowed && selection.canRunOnDevice && selection.hasEnoughStorage && model.directDownload && downloadState !is ModelDownloadState.Verifying,
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Download", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    is ModelDownloadState.Downloading -> DownloadProgressRow(state = downloadState, onCancel = onCancelTapped)
                    is ModelDownloadState.Verifying -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying…", fontSize = 12.sp, color = NeutralGray)
                        }
                    }
                    is ModelDownloadState.Failed -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Failed — tap to retry",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = onDownloadTapped,
                                enabled = downloadAllowed && selection.canRunOnDevice && selection.hasEnoughStorage && model.directDownload && downloadState !is ModelDownloadState.Verifying,
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            ) {
                                Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    is ModelDownloadState.Completed -> {} // handled by isDownloaded
                }
            }

            // ── Expanded detail section ───────────────────────────────────
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SpecStat("Params", model.parameterCount)
                        SpecStat("Disk", "%.1f GB".format(model.diskSizeMb / 1024f))
                        SpecStat("RAM", "%.1f GB".format(model.ramRequiredMb / 1024f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SpecStat("Speed", model.tokensPerSecond)
                        SpecStat("Context", model.contextTokens.toString() + " tokens")
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = model.recommendationReason,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = NeutralGray,
                    )

                    // Low-resource warning
                    selection.warningMessage?.let { warning ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6E5)),
                            border = BorderStroke(1.dp, Color(0xFFFFD580)),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, null, tint = Color(0xFFE68A00), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(warning, fontSize = 12.sp, color = Color(0xFF805500), fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Expanded action block
                    when {
                        isDownloaded -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!isActive) {
                                    Button(
                                        onClick = onSetActiveTapped,
                                        modifier = Modifier.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Set Active")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {},
                                        enabled = false,
                                        modifier = Modifier.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Currently Active")
                                    }
                                }
                            }
                        }
                        downloadState is ModelDownloadState.Downloading -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                DownloadProgressRow(state = downloadState, compact = false, onCancel = onCancelTapped)
                            }
                        }
                        downloadState is ModelDownloadState.Failed -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = downloadState.reason,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                            Button(
                                onClick = onDownloadTapped,
                                enabled = downloadAllowed && selection.canRunOnDevice && selection.hasEnoughStorage && model.directDownload && downloadState !is ModelDownloadState.Verifying,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry Download")
                            }
                        }
                        else -> {
                            Button(
                                onClick = onDownloadTapped,
                                enabled = downloadAllowed && selection.canRunOnDevice && selection.hasEnoughStorage && model.directDownload && downloadState !is ModelDownloadState.Verifying,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Download %.1f GB".format(model.diskSizeMb / 1024f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Download progress row ─────────────────────────────────────────────────────

@Composable
fun DownloadProgressRow(
    state: ModelDownloadState.Downloading,
    compact: Boolean = true,
    onCancel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.percent}% — ${state.downloadedMb.toInt()} / ${state.totalMb.toInt()} MB",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (state.speedMbps > 0f) {
                    Text(
                        text = "${"%.1f".format(state.speedMbps)} MB/s · ${formatEta(state.etaSeconds)} remaining",
                        fontSize = 11.sp,
                        color = NeutralGray,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Cancel download",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { state.percent / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
        )
    }
}

private fun formatEta(seconds: Int): String = when {
    seconds <= 0      -> "…"
    seconds < 60      -> "${seconds}s"
    seconds < 3600    -> "${seconds / 60}m ${seconds % 60}s"
    else              -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
}

// ── Spec stat cell ────────────────────────────────────────────────────────────

@Composable
fun SpecStat(label: String, value: String, highlightColor: Color? = null) {
    Column {
        Text(text = label, fontSize = 11.sp, color = NeutralGray)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = highlightColor ?: MaterialTheme.colorScheme.onBackground,
        )
    }
}
