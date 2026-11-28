package com.vimalchaudhary07.neurogenai.ui.settings


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.ui.theme.CrisisRed
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray
import androidx.compose.ui.window.Dialog


private val Purple = Color(0xFF7B5EA7)
private val Teal = Color(0xFF4A9B8E)
private val Red = Color(0xFFD95F5F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityScreen(
    viewModel: IAuthViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onBackup: () -> Unit = {},
) {
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var isChangingPin by remember { mutableStateOf(false) }
    var showDisableConfirmDialog by remember { mutableStateOf(false) }
    var pendingPin by remember { mutableStateOf<String?>(null) }
    var confirmCurrentPin by remember { mutableStateOf(false) }
    var currentPin by remember { mutableStateOf("") }
    var changing by remember { mutableStateOf(false) }
    var credentialError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var showFactoryReset by remember { mutableStateOf(false) }
    if (showFactoryReset) FactoryResetDialog(viewModel) { showFactoryReset = false }





    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Security & Storage",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Purple
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Purple
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->



        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
                Text("Encrypted backup and restore")
            }
            if (uiState.hasPinSet) {
                OutlinedButton(onClick = { viewModel.lock() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Lock now")
                }
                Text("With a PIN configured, NeuroGen locks after one minute in the background. Screenshots and recent-app previews are blocked.", fontSize = 12.sp)
            }
            HorizontalDivider()
            Text("Danger zone", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            Text("Permanently erase all local app data, including encrypted and protected records. Authentication required.", fontSize = 13.sp)
            OutlinedButton(onClick = { showFactoryReset = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Erase all data (factory reset)")
            }
            HorizontalDivider()
            // Description card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Teal,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Secure your journal logs, mental health statistics, and private therapy conversations with local secure locks and recovery backup systems.",
                        fontSize = 13.sp,
                        color = NeutralGray,
                        lineHeight = 18.sp
                    )
                }
            }

            // ── Main Security Switch Card ─────────────────────────────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.hasPinSet) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = Purple,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Password Protection",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = if (uiState.hasPinSet) "Require PIN to open app" else "Disabled — anyone can open app",
                                    fontSize = 12.sp,
                                    color = NeutralGray
                                )
                            }
                        }

                        Switch(
                            checked = uiState.hasPinSet,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    isChangingPin = false
                                    showPinSetupDialog = true
                                } else {
                                    showDisableConfirmDialog = true
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Purple
                            )
                        )
                    }

                    // ── Expandable options if Password Protection is enabled ───
                    AnimatedVisibility(visible = uiState.hasPinSet) {
                        Column {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            // ── Biometric Switch (if available) ─────────────────
                            if (uiState.biometricAvailable) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = null,
                                            tint = Purple,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Fingerprint Unlock",
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = if (uiState.biometricEnabled) "Use secure fingerprint overlay" else "Fingerprint disabled",
                                                fontSize = 12.sp,
                                                color = NeutralGray
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = uiState.biometricEnabled,
                                        onCheckedChange = { enabled ->
                                            if (enabled) viewModel.enableBiometric()
                                            else viewModel.disableBiometric()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Purple
                                        )
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                            }

                            // ── Change PIN Row ──────────────────────────────────
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        isChangingPin = true
                                        showPinSetupDialog = true
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Password,
                                        contentDescription = null,
                                        tint = Purple,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Change Security PIN",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "Set a new 4-digit numeric code",
                                            fontSize = 12.sp,
                                            color = NeutralGray
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = NeutralGray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }


        }
    }

    // ── Dialog: Confirm Disable Password Protection ──────────────────────────
    if (showDisableConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDisableConfirmDialog = false },
            icon = { Icon(Icons.Rounded.DeleteForever, null, tint = Red) },
            title = { Text("Disable Password?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "This will completely remove your PIN and disable fingerprint authentication. The app will open directly without any security locks.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPin = null
                        currentPin = ""
                        credentialError = false
                        showDisableConfirmDialog = false
                        confirmCurrentPin = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Red)
                ) {
                    Text("Disable Protection", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisableConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // ── Dialog / Sheet: Set / Change PIN ─────────────────────────────────────
    if (showPinSetupDialog) {
        PinSetupModal(
            isChanging = isChangingPin,
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { newPin ->
                showPinSetupDialog = false
                if (isChangingPin) {
                    pendingPin = newPin
                    currentPin = ""
                    credentialError = false
                    confirmCurrentPin = true
                } else viewModel.setupPin(newPin)
            }
        )
    }

    if (confirmCurrentPin) {
        AlertDialog(
            onDismissRequest = { if (!changing) { confirmCurrentPin = false; pendingPin = null; currentPin = "" } },
            title = { Text("Verify current PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your current PIN to authorize this security change.")
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter { c -> c in '0'..'9' }.take(4); credentialError = false },
                        enabled = !changing,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("Current PIN") },
                    )
                    if (credentialError) Text("Incorrect PIN, temporary lockout, or unable to save. Try again later.", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !changing && currentPin.length == 4, onClick = {
                    changing = true
                    scope.launch {
                        val success = viewModel.changeOrRemovePin(currentPin, pendingPin)
                        currentPin = ""
                        changing = false
                        if (success) {
                            pendingPin = null
                            confirmCurrentPin = false
                            snackbarHostState.showSnackbar("Security settings updated.")
                        } else credentialError = true
                    }
                }) { Text(if (changing) "Verifying…" else "Confirm") }
            },
            dismissButton = { TextButton(enabled = !changing, onClick = { confirmCurrentPin = false; pendingPin = null; currentPin = "" }) { Text("Cancel") } },
        )
    }


}



// ─────────────────────────────────────────────────────────────────────────────
// PinSetupModal — Clean interactive PIN pad dialog for setup and change
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinSetupModal(
    isChanging: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
) {
    var step by remember { mutableStateOf(1) } // 1 = Enter PIN, 2 = Confirm PIN
    var firstEntry by remember { mutableStateOf("") }
    var confirmEntry by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val currentLength = if (step == 2) confirmEntry.length else firstEntry.length

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (step == 2) {
                            step = 1
                            confirmEntry = ""
                        } else {
                            onDismiss()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Purple
                        )
                    }
                    Text(
                        text = if (isChanging) "Change PIN" else "Set PIN",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Purple
                    )
                    Spacer(modifier = Modifier.width(48.dp)) // Equal balance
                }

                // Core content
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (step == 2) "Confirm your 4-digit PIN" else "Enter a new 4-digit PIN",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pinError) CrisisRed else MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "This PIN will be stored securely on your local device.",
                        fontSize = 12.sp,
                        color = NeutralGray,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Dots indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        repeat(4) { index ->
                            val active = index < currentLength
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) {
                                            if (pinError) CrisisRed else Purple
                                        } else {
                                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                                        }
                                    )
                            )
                        }
                    }
                }

                // Keypad grid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )

                    rows.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { digit ->
                                KeypadButton(digit = digit, onClick = {
                                    if (pinError) return@KeypadButton
                                    if (step == 1) {
                                        if (firstEntry.length < 4) {
                                            firstEntry += digit
                                            if (firstEntry.length == 4) {
                                                step = 2
                                            }
                                        }
                                    } else {
                                        if (confirmEntry.length < 4) {
                                            confirmEntry += digit
                                            if (confirmEntry.length == 4) {
                                                if (confirmEntry == firstEntry) {
                                                    onSavePin(confirmEntry)
                                                } else {
                                                    // PIN mismatch
                                                    pinError = true
                                                    confirmEntry = ""
                                                    // Clear error after short delay
                                                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                                        pinError = false
                                                    }, 1000)
                                                }
                                            }
                                        }
                                    }
                                })
                            }
                        }
                    }

                    // 0 + Backspace Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Spacer(modifier = Modifier.size(68.dp))

                        KeypadButton(digit = "0", onClick = {
                            if (pinError) return@KeypadButton
                            if (step == 1) {
                                    if (firstEntry.length < 4) {
                                        firstEntry += "0"
                                        if (firstEntry.length == 4) step = 2
                                    }
                                } else {
                                    if (confirmEntry.length < 4) {
                                        confirmEntry += "0"
                                        if (confirmEntry.length == 4) {
                                            if (confirmEntry == firstEntry) {
                                                onSavePin(confirmEntry)
                                            } else {
                                                pinError = true
                                                confirmEntry = ""
                                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                                    pinError = false
                                                }, 1000)
                                            }
                                        }
                                    }
                                }
                            })

                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (step == 1) {
                                        if (firstEntry.isNotEmpty()) firstEntry = firstEntry.dropLast(1)
                                    } else {
                                        if (confirmEntry.isNotEmpty()) confirmEntry = confirmEntry.dropLast(1)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = NeutralGray,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    digit: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = Purple
        )
    }
}
