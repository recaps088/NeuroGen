package com.vimalchaudhary07.neurogenai.ui.settings

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.security.FactoryResetResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Suppress("DEPRECATION") // System credential confirmation also supports pre-Android 11 devices.
@Composable
fun FactoryResetDialog(viewModel: IAuthViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var requiresPin by remember { mutableStateOf<Boolean?>(null) }
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var awaitingCredential by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        try { requiresPin = viewModel.factoryResetRequiresPin() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Cannot verify app security settings. Reset is blocked." }
    }

    val credential = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (awaitingCredential) {
            awaitingCredential = false
            if (result.resultCode != Activity.RESULT_OK) {
                busy = false
                pin = ""
                confirmation = ""
                error = "Device authentication cancelled or unsuccessful. Nothing was deleted."
            } else {
                scope.launch {
                    try {
                        when (viewModel.performAuthenticatedFactoryReset(confirmation, pin, true)) {
                            FactoryResetResult.REQUESTED -> {
                                // Android terminates this process. Do not claim deletion in advance.
                                error = "Android accepted the reset request. Reopen NeuroGen after it closes."
                            }
                            FactoryResetResult.DENIED -> {
                                error = "Authentication or confirmation failed. Nothing was deleted. If your PIN is temporarily locked, try later."
                                busy = false
                            }
                            FactoryResetResult.FAILED -> {
                                error = "Reset could not be requested. Try again or use Android's app storage settings."
                                busy = false
                            }
                        }
                    } finally {
                        pin = ""
                        confirmation = ""
                    }
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
        title = { Text("Permanently erase all NeuroGen data?", color = MaterialTheme.colorScheme.error) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This factory reset deletes the entire local encrypted database, including chat history, trash, saved quotes, journals, mood records, exercise records, wearable snapshots and your profile.")
                Text("It also removes app PIN and biometric settings, downloaded models, preferences and app-owned encryption keys. NeuroGen will close and start fresh when reopened.")
                Text("Backups exported outside the app and original Health Connect records are not deleted. This cannot be undone.")
                Text("Export a backup first if you need to keep your records.")
                OutlinedTextField(value = confirmation, onValueChange = { confirmation = it.take(12) },
                    enabled = !busy, singleLine = true, label = { Text("Type DELETE to confirm") },
                    modifier = Modifier.fillMaxWidth())
                if (requiresPin == true) {
                    OutlinedTextField(value = pin, onValueChange = { pin = it.filter { c -> c in '0'..'9' }.take(4) },
                        enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("Current NeuroGen PIN") }, modifier = Modifier.fillMaxWidth())
                }
                Text("Android screen-lock authentication is also required. Set a device PIN, pattern or password in Android Settings if none is configured.")
                if (requiresPin == null && error == null || busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && requiresPin != null && confirmation == "DELETE" && (requiresPin != true || pin.length == 4),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                onClick = {
                    val keyguard = context.getSystemService(KeyguardManager::class.java)
                    if (keyguard?.isDeviceSecure != true) {
                        error = "Set a secure Android screen lock before using factory reset."
                    } else {
                        try {
                            val intent = keyguard.createConfirmDeviceCredentialIntent("Authenticate factory reset", "Confirm your Android screen lock to permanently erase NeuroGen.")
                            if (intent == null) error = "Android credential verification is unavailable. Reset is blocked."
                            else {
                                busy = true
                                awaitingCredential = true
                                error = null
                                credential.launch(intent)
                            }
                        } catch (_: Exception) {
                            busy = false
                            awaitingCredential = false
                            error = "Unable to open Android authentication. Nothing was deleted."
                        }
                    }
                }
            ) { Text(if (busy) "Verifying…" else "Authenticate & erase") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}
