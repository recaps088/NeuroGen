package com.vimalchaudhary07.neurogenai.ui.exercises

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vimalchaudhary07.neurogenai.domain.BreathingCycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Offline guided breathing, self-paced grounding, and optional private written reflection. */
@Composable
fun GentleBreathingDialog(onDismiss: () -> Unit) {
    var elapsed by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    val duration = BreathingCycle.DURATION_SECONDS
    LaunchedEffect(running, elapsed) {
        if (running && elapsed < duration) {
            delay(1000)
            elapsed++
            if (elapsed >= duration) running = false
        }
    }
    val cue = BreathingCycle.cue(elapsed)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gentle breathing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sit comfortably. Breathe naturally if the pace feels uncomfortable. Stop if you feel dizzy or short of breath.")
                LinearProgressIndicator(progress = { elapsed.toFloat() / duration }, modifier = Modifier.fillMaxWidth())
                Text(if (elapsed == duration) "Practice complete" else if (!running) "Ready / paused" else cue.label,
                    style = MaterialTheme.typography.headlineSmall)
                if (running) Text("${cue.secondsLeft} seconds", style = MaterialTheme.typography.titleLarge)
                Text("${duration - elapsed} seconds remaining")
                if (elapsed < duration) Button(onClick = { running = !running }) {
                    Text(if (running) "Pause" else if (elapsed == 0) "Start" else "Resume")
                }
                if (elapsed > 0) TextButton(onClick = { running = false; elapsed = 0 }) { Text("Restart") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (elapsed == duration) "Done" else "Exit") } },
    )
}

@Composable
fun GuidedExerciseDialog(
    exercise: Exercise,
    onDismiss: () -> Unit,
    onSaveRecord: (suspend (String) -> Unit)? = null,
) {
    var index by remember(exercise.id) { mutableIntStateOf(0) }
    var complete by remember(exercise.id) { mutableStateOf(false) }
    var note by remember(exercise.id) { mutableStateOf("") }
    val answers = remember(exercise.id) { mutableStateListOf<String>().apply { repeat(exercise.steps.size) { add("") } } }
    var saving by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val written = exercise.category == ExerciseCategory.CBT
    val steps = exercise.steps
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(exercise.name) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Go at your own pace. You may skip or stop whenever you need. Do not continue if an exercise causes pain or discomfort.",
                    style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { if (complete) 1f else index.toFloat() / steps.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth())
                if (!complete && steps.isNotEmpty()) {
                    Text("Step ${index + 1} of ${steps.size}", style = MaterialTheme.typography.labelLarge)
                    Text(steps[index], style = MaterialTheme.typography.titleMedium)
                    if (written) OutlinedTextField(value = answers[index], onValueChange = { answers[index] = it.take(1500) },
                        label = { Text("Your reflection (optional)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { index-- }, enabled = index > 0) { Text("Previous") }
                        Button(onClick = { if (index == steps.lastIndex) complete = true else index++ }) {
                            Text(if (index == steps.lastIndex) "Finish" else "Next")
                        }
                    }
                } else {
                    Text("Practice complete", style = MaterialTheme.typography.titleLarge)
                    Text("Notice how you feel, without expecting a particular result.")
                    if (onSaveRecord != null && !saved) {
                        OutlinedTextField(value = note, onValueChange = { note = it.take(1500) },
                            label = { Text("Optional final reflection") }, enabled = !saving, modifier = Modifier.fillMaxWidth())
                        Button(enabled = !saving, onClick = {
                            saving = true
                            error = null
                            val record = buildString {
                                append("Exercise completed: ${exercise.name}")
                                steps.forEachIndexed { i, step ->
                                    if (answers[i].isNotBlank()) append("\n\n$step\n${answers[i].trim()}")
                                }
                                if (note.isNotBlank()) append("\n\nReflection: ${note.trim()}")
                            }
                            scope.launch {
                                try { onSaveRecord(record); saved = true }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { error = "Could not save this record. Try again." }
                                finally { saving = false }
                            }
                        }) { Text(if (saving) "Saving…" else "Save to private journal") }
                        Text("Nothing is saved unless you choose this button.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (saved) Text("Saved to your journal.")
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text(if (complete) "Done" else "Exit") } },
    )
}
