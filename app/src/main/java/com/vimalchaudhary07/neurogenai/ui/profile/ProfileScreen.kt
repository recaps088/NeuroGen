package com.vimalchaudhary07.neurogenai.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WatchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IWearableViewModel
import com.vimalchaudhary07.neurogenai.model.WearableBrand
import com.vimalchaudhary07.neurogenai.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.delay

private val Purple = Color(0xFF7B5EA7)
private val Teal = Color(0xFF4A9B8E)
private val NeutralGray = Color(0xFF8B8B9E)
private val Blue = Color(0xFF5B8ED6)
private val Red = Color(0xFFD95F5F)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    authViewModel: IAuthViewModel,
    wearableViewModel: IWearableViewModel,
    onNavigateToModelManagement: () -> Unit = {},
    onNavigateToSecurity: () -> Unit = {},
    onNavigateToTrash: () -> Unit = {},
    modifier: Modifier = Modifier,
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
) {
    val authState by authViewModel.uiState.collectAsState()
    val wearableState by wearableViewModel.uiState.collectAsState()
    val layout = rememberAdaptiveLayout()

    // Local editable state — stays in sync with authState
    var name by remember(authState.userName) { mutableStateOf(authState.userName) }
    var age by remember(authState.userAge) { mutableStateOf(authState.userAge?.toString() ?: "") }
    var gender by remember(authState.userGender) { mutableStateOf(authState.userGender ?: "") }
    var goals by remember(authState.userGoals) { mutableStateOf(authState.userGoals.toMutableSet()) }
    var conditions by remember(authState.userConditions) { mutableStateOf(authState.userConditions.toMutableSet()) }
    var therapyStyle by remember(authState.therapyStyle) { mutableStateOf(authState.therapyStyle) }
    var tone by remember(authState.tonePreference) { mutableStateOf(authState.tonePreference) }
    var showSavedBanner by remember { mutableStateOf(false) }
    var showWearableSheet by remember { mutableStateOf(false) }
    var showCrisisResources by remember { mutableStateOf(false) }
    var pendingWearable by remember { mutableStateOf<WearableBrand?>(null) }
    val healthPermissions = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        pendingWearable?.let { wearableViewModel.connectBrand(it) }
        pendingWearable = null
    }
    if (showCrisisResources) {
        com.vimalchaudhary07.neurogenai.ui.safety.CrisisResourcesDialog { showCrisisResources = false }
    }

    // Auto-hide saved banner after 2 seconds
    LaunchedEffect(showSavedBanner) {
        if (showSavedBanner) {
            delay(2000)
            showSavedBanner = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // ── Gradient header ───────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Purple.copy(alpha = 0.15f), Color.Transparent)),
                )
                .padding(horizontal = layout.horizontalPadding, vertical = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Avatar circle with initial
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Purple, Teal))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (name.ifBlank { authState.userName }.firstOrNull()?.uppercase() ?: "U"),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                Column {
                    Text(
                        text = name.ifBlank { "Your Profile" },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Purple,
                    )
                    Text(
                        text = if (authState.isProfileComplete) "✓ Profile complete" else "Complete your profile for better therapy",
                        fontSize = 13.sp,
                        color = if (authState.isProfileComplete) Teal else NeutralGray,
                    )
                }
            }
        }

        // ── Saved banner ──────────────────────────────────────────────────
        AnimatedVisibility(visible = showSavedBanner) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Teal.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Teal, modifier = Modifier.size(18.dp))
                    Text("Profile saved successfully!", fontSize = 14.sp, color = Teal)
                }
            }
        }

        // ── Content ───────────────────────────────────────────────────────
        Column(
            modifier = Modifier.padding(horizontal = layout.horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // ── Basic Information ────────────────────────────────────────
            ProfileSection(title = "Basic Information", icon = "👤") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = age,
                    onValueChange = { if (it.length <= 3 && it.all { c -> c.isDigit() }) age = it },
                    label = { Text("Age") },
                    leadingIcon = { Icon(Icons.Rounded.Cake, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(10.dp))
                Text("Gender", fontSize = 13.sp, color = NeutralGray)
                Spacer(Modifier.height(6.dp))
                val genders = listOf(
                    "male" to "Male",
                    "female" to "Female",
                    "non_binary" to "Non-binary",
                    "prefer_not_to_say" to "Prefer not to say",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(genders) { (id, label) ->
                        FilterChip(
                            selected = gender == id,
                            onClick = { gender = if (gender == id) "" else id },
                            label = { Text(label, fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Purple.copy(alpha = 0.15f),
                                selectedLabelColor = Purple,
                            ),
                        )
                    }
                }
            }

            // ── Therapy Goals ────────────────────────────────────────────
            ProfileSection(title = "Therapy Goals", icon = "🎯") {
                Text(
                    text = "What would you like to work on? (Select all that apply)",
                    fontSize = 13.sp,
                    color = NeutralGray,
                )
                Spacer(Modifier.height(10.dp))
                val goalOptions = listOf(
                    "anxiety" to "😰 Anxiety",
                    "depression" to "💙 Low Mood",
                    "stress" to "😤 Stress",
                    "sleep" to "😴 Sleep",
                    "grief" to "🕊️ Grief & Loss",
                    "self_esteem" to "💪 Self-Esteem",
                    "relationships" to "❤️ Relationships",
                    "trauma" to "🛡️ Trauma",
                    "anger" to "😠 Anger",
                    "focus" to "🎯 Focus / ADHD",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    goalOptions.forEach { (id, label) ->
                        FilterChip(
                            selected = id in goals,
                            onClick = {
                                val updated = goals.toMutableSet()
                                if (id in updated) updated.remove(id) else updated.add(id)
                                goals = updated
                            },
                            label = { Text(label, fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Purple.copy(alpha = 0.15f),
                                selectedLabelColor = Purple,
                            ),
                        )
                    }
                }
            }

            // ── Mental Health Context ────────────────────────────────────
            ProfileSection(title = "Mental Health Context", icon = "🧠") {
                Text(
                    text = "Share any conditions so NeuroGen can tailor its approach. This data stays 100% on your device.",
                    fontSize = 13.sp,
                    color = NeutralGray,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(10.dp))
                val conditionOptions = listOf(
                    "none" to "None / Prefer not to say",
                    "anxiety_disorder" to "Anxiety Disorder",
                    "depression" to "Clinical Depression",
                    "ptsd" to "PTSD",
                    "ocd" to "OCD",
                    "bipolar" to "Bipolar Disorder",
                    "adhd" to "ADHD",
                    "eating_disorder" to "Eating Disorder",
                    "phobia" to "Phobia",
                    "social_anxiety" to "Social Anxiety",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    conditionOptions.forEach { (id, label) ->
                        FilterChip(
                            selected = id in conditions,
                            onClick = {
                                val updated = conditions.toMutableSet()
                                if (id == "none") {
                                    updated.clear()
                                    updated.add("none")
                                } else {
                                    updated.remove("none")
                                    if (id in updated) updated.remove(id) else updated.add(id)
                                }
                                conditions = updated
                            },
                            label = { Text(label, fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Blue.copy(alpha = 0.15f),
                                selectedLabelColor = Blue,
                            ),
                        )
                    }
                }
            }

            // ── Therapy Approach ─────────────────────────────────────────
            ProfileSection(title = "Therapy Approach", icon = "💬") {
                Text(
                    text = "How would you like NeuroGen to work with you?",
                    fontSize = 13.sp,
                    color = NeutralGray,
                )
                Spacer(Modifier.height(10.dp))
                val styles = listOf(
                    "supportive" to Triple("Supportive", "Warm, validating and non-judgmental", "❤️"),
                    "cbt" to Triple("CBT-Focused", "Identify and challenge negative thought patterns", "📝"),
                    "dbt" to Triple("DBT-Focused", "Emotional regulation and distress tolerance", "🌊"),
                    "mindfulness" to Triple("Mindfulness", "Present-moment awareness and acceptance", "🧘"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    styles.forEach { (id, info) ->
                        val (label, desc, emoji) = info
                        val selected = therapyStyle == id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { therapyStyle = id },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) Purple.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
                            ),
                            border = if (selected) BorderStroke(1.5.dp, Purple) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(text = emoji, fontSize = 22.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = if (selected) Purple else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = desc,
                                        fontSize = 12.sp,
                                        color = NeutralGray,
                                        lineHeight = 16.sp,
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = Purple, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            // ── Communication Style ──────────────────────────────────────
            ProfileSection(title = "Communication Style", icon = "🗣️") {
                Text(
                    text = "How should NeuroGen communicate with you?",
                    fontSize = 13.sp,
                    color = NeutralGray,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                val tones = listOf(
                    "warm" to ("Warm & Friendly" to "😊"),
                    "balanced" to ("Balanced" to "⚖️"),
                    "professional" to ("Professional" to "👔"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tones.forEach { (id, info) ->
                        val (label, emoji) = info
                        FilterChip(
                            selected = tone == id,
                            onClick = { tone = id },
                            label = { Text("$emoji $label", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Teal.copy(alpha = 0.15f),
                                selectedLabelColor = Teal,
                            ),
                        )
                    }
                }
            }

            // ── Wearable Section ─────────────────────────────────────────
            ProfileSection(title = "Connected Wearable", icon = "⌚") {
                wearableState.errorMessage?.let { Text(it, color = Red, fontSize = 12.sp) }
                if (wearableState.connectedBrand != null && wearableState.hasPermission) {
                    ConnectedWearableCard(
                        wearableState = wearableState,
                        onDisconnect = { wearableViewModel.disconnect() },
                    )
                    TextButton(onClick = { wearableViewModel.refreshData() }, enabled = !wearableState.isLoading) {
                        Text(if (wearableState.isLoading) "Refreshing…" else "Refresh Health Connect")
                    }
                } else {
                    DisconnectedWearableCard(onConnectClick = { showWearableSheet = true })
                }
            }

            // ── Security Settings ─────────────────────────────────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToSecurity() },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("🛡️", fontSize = 20.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Security", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Purple)
                        Text("Password protection, fingerprint, and PIN settings", fontSize = 12.sp, color = NeutralGray)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = NeutralGray, modifier = Modifier.size(18.dp))
                }
            }

            // ── AI Model Management ───────────────────────────────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToModelManagement() },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("🤖", fontSize = 20.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Model Management", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Purple)
                        Text("Download, switch, or delete AI models", fontSize = 12.sp, color = NeutralGray)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = NeutralGray, modifier = Modifier.size(18.dp))
                }
            }

            // ── Trashed Sessions ──────────────────────────────────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToTrash() },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("🗑️", fontSize = 20.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Trash Bin", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Purple)
                        Text("View, restore, or permanently delete trashed sessions", fontSize = 12.sp, color = NeutralGray)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = NeutralGray, modifier = Modifier.size(18.dp))
                }
            }

            TextButton(onClick = { showCrisisResources = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Crisis and emergency support")
            }

            TextButton(onClick = onNavigateToAiSettings, modifier = Modifier.fillMaxWidth()) {
                Text("AI memory and context settings")
            }

            TextButton(onClick = onNavigateToReminders, modifier = Modifier.fillMaxWidth()) {
                Text("Daily reminder settings")
            }

            // ── Save Button ──────────────────────────────────────────────
            Button(
                onClick = {
                    authViewModel.setupProfile(name, tone)
                    authViewModel.updateDetailedProfile(
                        age = age.toIntOrNull(),
                        gender = gender.ifBlank { null },
                        goals = goals.toList(),
                        conditions = conditions.toList(),
                        therapyStyle = therapyStyle,
                    )
                    showSavedBanner = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                shape = RoundedCornerShape(14.dp),
                enabled = name.isNotBlank(),
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Profile", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    // ── Wearable brand selection bottom sheet ─────────────────────────────
    if (showWearableSheet) {
        WearableBrandSheet(
            onDismiss = { showWearableSheet = false },
            onBrandSelected = { brand ->
                showWearableSheet = false
                pendingWearable = brand
                try {
                    healthPermissions.launch(com.vimalchaudhary07.neurogenai.wearable.WearableRepository.READ_PERMISSIONS)
                } catch (_: Exception) {
                    wearableViewModel.connectBrand(brand)
                    pendingWearable = null
                }
            },
        )
    }
}

@Composable
private fun ConnectedWearableCard(
    wearableState: com.vimalchaudhary07.neurogenai.model.WearableUiState,
    onDisconnect: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Teal.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Watch, null, tint = Teal, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            wearableState.connectedBrand!!.displayName,
                            fontWeight = FontWeight.SemiBold,
                            color = Teal,
                        )
                        Text("Health Connect access granted (selected brand, not direct pairing)", fontSize = 12.sp, color = NeutralGray)
                    }
                }
                TextButton(onClick = onDisconnect) {
                    Text("Disconnect", color = Red, fontSize = 13.sp)
                }
            }

            // Live metrics row
            val hasMetrics = wearableState.heartRateBpm != null ||
                wearableState.stepCount != null ||
                wearableState.spO2Percent != null ||
                wearableState.sleepHours != null || wearableState.hrvRmssd != null
            if (hasMetrics) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = Teal.copy(alpha = 0.2f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    wearableState.heartRateBpm?.let { WearableMetric("❤️", "$it bpm", "Heart Rate") }
                    wearableState.stepCount?.let { WearableMetric("👟", "$it", "Steps Today") }
                    wearableState.spO2Percent?.let { WearableMetric("🩺", "${it.toInt()}%", "SpO₂") }
                    wearableState.sleepHours?.let { WearableMetric("😴", "%.1fh".format(it), "Sleep") }
                }
            }
            wearableState.hrvRmssd?.let { Text("Latest HRV: %.1f ms".format(it), fontSize = 12.sp) }
            if (!hasMetrics) Text("No recent authorized records are available.", fontSize = 12.sp)
        }
    }
}

@Composable
private fun DisconnectedWearableCard(onConnectClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.WatchOff, null, tint = NeutralGray, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Authorize Health Connect to read heart rate, HRV, steps, sleep and oxygen saturation from supported apps.",
                fontSize = 13.sp,
                color = NeutralGray,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onConnectClick,
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Connect Wearable")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WearableBrandSheet(
    onDismiss: () -> Unit,
    onBrandSelected: (WearableBrand) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
        ) {
            Text(text = "Connect Wearable", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Purple)
            Text(
                text = "All devices sync data via Android Health Connect",
                fontSize = 13.sp,
                color = NeutralGray,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )

            // Info card
            Card(
                colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = Blue, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Make sure your wearable app (Samsung Health, Mi Fitness, Garmin Connect, etc.) is installed and synced with Android Health Connect before connecting.",
                        fontSize = 12.sp,
                        color = Blue,
                        lineHeight = 16.sp,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WearableBrand.entries.forEach { brand ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBrandSelected(brand) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = when (brand) {
                                    WearableBrand.GOOGLE_HEALTH -> "🩺"
                                    WearableBrand.SAMSUNG -> "📡"
                                    WearableBrand.XIAOMI -> "📶"
                                    WearableBrand.GARMIN -> "🏃"
                                    WearableBrand.FITBIT -> "⌚"
                                    WearableBrand.WHOOP -> "💪"
                                    WearableBrand.POLAR -> "❤️"
                                    WearableBrand.OTHER -> "🔗"
                                },
                                fontSize = 24.sp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(brand.displayName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(brand.description, fontSize = 12.sp, color = NeutralGray)
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = NeutralGray, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WearableMetric(icon: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = icon, fontSize = 18.sp)
        Text(text = value, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(text = label, fontSize = 11.sp, color = NeutralGray)
    }
}

@Composable
private fun ProfileSection(
    title: String,
    icon: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Text(text = icon, fontSize = 18.sp)
                Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Purple)
            }
            content()
        }
    }
}


