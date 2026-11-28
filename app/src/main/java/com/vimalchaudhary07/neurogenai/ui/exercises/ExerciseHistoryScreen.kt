package com.vimalchaudhary07.neurogenai.ui.exercises

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vimalchaudhary07.neurogenai.viewmodel.ExerciseViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun ExerciseHistoryScreen(state: ExerciseViewModel.HistoryState, onSelect: (String) -> Unit, onRetry: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Saved exercise records", style = MaterialTheme.typography.titleLarge)
            Text("Only practices you explicitly saved to your private journal appear here.")
        }
        if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        state.error?.let { message -> item {
            Text(message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onRetry) { Text("Retry") }
        } }
        if (!state.loading && state.error == null && state.records.isEmpty()) item {
            Text("No saved exercise records yet. Finish a guided practice and choose Save to private journal.")
        }
        items(state.records, key = { it.id }) { record ->
            Card(onClick = { onSelect(record.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(record.content.lineSequence().first().removePrefix("Exercise completed: "),
                        style = MaterialTheme.typography.titleMedium)
                    Text(DateFormat.getDateTimeInstance().format(Date(record.timestamp)),
                        style = MaterialTheme.typography.bodySmall)
                    Text("Open saved reflection", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
