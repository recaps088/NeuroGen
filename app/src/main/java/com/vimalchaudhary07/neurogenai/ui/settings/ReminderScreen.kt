package com.vimalchaudhary07.neurogenai.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.notifications.ReminderScheduler
import com.vimalchaudhary07.neurogenai.viewmodel.ReminderViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(viewModel: ReminderViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var hour by remember(state.settings) { mutableIntStateOf(state.settings.hour) }
    var minute by remember(state.settings) { mutableIntStateOf(state.settings.minute) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.save(true, hour, minute)
        else permissionMessage = "Notification permission was not granted."
    }
    Scaffold(topBar = { TopAppBar(title = { Text("Daily reminder") }, navigationIcon = {
        TextButton(onClick = onBack, enabled = !state.saving) { Text("Back") }
    }) }) { padding ->
        Column(Modifier.padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Optional daily check-in. Notifications are generic and never contain journal or chat content.")
            Text(if (state.settings.enabled) "Reminder enabled" else "Reminder disabled")
            OutlinedButton(enabled = !state.saving, onClick = {
                TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
            }) { Text(String.format(Locale.getDefault(), "%02d:%02d", hour, minute)) }
            Button(enabled = !state.saving, onClick = {
                permissionMessage = null
                if (ReminderScheduler.notificationsAllowed(context)) viewModel.save(true, hour, minute)
                else if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else permissionMessage = "Enable notifications in Android settings."
            }) { Text(if (state.settings.enabled) "Update reminder" else "Enable reminder") }
            if (state.settings.enabled) OutlinedButton(enabled = !state.saving,
                onClick = { viewModel.save(false, hour, minute) }) { Text("Disable reminder") }
            Text("Delivery time is approximate because Android may delay background work. The daily interval may shift after time-zone or daylight-saving changes.")
            if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.message?.let { Text(it) }
            permissionMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
