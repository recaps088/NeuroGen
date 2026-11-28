package com.vimalchaudhary07.neurogenai.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.viewmodel.AiContextViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiContextScreen(viewModel: AiContextViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(title = { Text("AI memory and context") },
            navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { padding ->
        Column(Modifier.padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("These optional settings control the extra information included in future on-device AI prompts. Both are off by default.")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Previous conversation recaps", style = MaterialTheme.typography.titleMedium)
                    Text("Use up to three recent completed, non-trashed session recaps. Turn off to stop adding them.")
                }
                Switch(checked = settings.memory, onCheckedChange = viewModel::setMemory)
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Latest mood check-in", style = MaterialTheme.typography.titleMedium)
                    Text("Include your last recorded mood score, date and emotion labels. Journal text and wearable data are not included.")
                }
                Switch(checked = settings.mood, onCheckedChange = viewModel::setMood)
            }
            Text("Turning a setting off does not delete stored history or previous replies. Manage those separately in your chat history or journal.")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
