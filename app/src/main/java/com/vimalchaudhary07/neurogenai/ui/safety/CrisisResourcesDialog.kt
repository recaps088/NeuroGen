package com.vimalchaudhary07.neurogenai.ui.safety

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.vimalchaudhary07.neurogenai.domain.CrisisResponseProvider

@Composable
fun CrisisResourcesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun dial(number: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        } catch (_: Exception) {
            Toast.makeText(context, "Use your phone dialer to call $number.", Toast.LENGTH_LONG).show()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crisis and emergency support") },
        text = {
            Column {
                Text("If you are in immediate danger, call local emergency services or go to the nearest emergency department. Stay with a trusted person if possible.")
                TextButton(onClick = { dial(CrisisResponseProvider.INDIA_EMERGENCY) }) {
                    Text("India emergency services: 112")
                }
                TextButton(onClick = { dial(CrisisResponseProvider.INDIA_SUPPORT) }) {
                    Text("India Tele-MANAS support: 14416")
                }
                Text("Outside India, use your local emergency number. Visit findahelpline.com when online for other support lines. NeuroGen is not an emergency service.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
