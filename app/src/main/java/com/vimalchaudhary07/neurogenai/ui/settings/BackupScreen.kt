package com.vimalchaudhary07.neurogenai.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.viewmodel.BackupViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(viewModel: BackupViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Never persist passphrases in saved instance state.
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) viewModel.export(uri, password.toCharArray())
        password = ""
        confirmation = ""
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.restore(uri, password.toCharArray())
        password = ""
        confirmation = ""
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Encrypted backup") },
        navigationIcon = { TextButton(onClick = onBack, enabled = !state.busy) { Text("Back") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Export your profile, conversations, mood history, journals and stored wearable snapshots as one encrypted file. Models, PINs and device encryption keys are not included.")
            Text("Choose a local storage destination. Only the passphrase can unlock this backup; NeuroGen cannot recover it for you.")
            OutlinedTextField(value = password, onValueChange = { password = it },
                enabled = !state.busy, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                label = { Text("Backup passphrase (12+ characters)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = confirmation, onValueChange = { confirmation = it },
                enabled = !state.busy, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                label = { Text("Confirm passphrase for export") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { exportPicker.launch("NeuroGen-backup.ngb") },
                enabled = !state.busy && password.length >= 12 && password == confirmation,
                modifier = Modifier.fillMaxWidth()) { Text("Export encrypted backup") }
            HorizontalDivider()
            Text("Restoring replaces your existing database records. Export your current data first if you want to retain it.")
            OutlinedButton(onClick = { confirmRestore = true },
                enabled = !state.busy && password.length >= 12, modifier = Modifier.fillMaxWidth()) {
                Text("Restore encrypted backup")
            }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirmRestore) AlertDialog(onDismissRequest = { confirmRestore = false },
        title = { Text("Replace existing records?") },
        text = { Text("Only a valid encrypted backup will be restored. Existing records are replaced atomically. Your current app PIN is preserved.") },
        confirmButton = { TextButton(onClick = {
            confirmRestore = false
            importPicker.launch(arrayOf("*/*"))
        }) { Text("Select backup and restore") } },
        dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } })
}
