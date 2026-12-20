package com.flona.ai.ui
import androidx.compose.runtime.getValue

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.flona.ai.automation.Confirmations
import com.flona.ai.ui.theme.NeonBlue
import com.flona.ai.ui.theme.glass

/** Global confirmation for sensitive actions (WhatsApp, calls). Always shown above any screen. */
@Composable
fun ConfirmationDialog() {
    val pending by Confirmations.pending.collectAsState()
    pending?.let { cmd ->
        AlertDialog(
            onDismissRequest = { Confirmations.clear() },
            title = { Text("Confirm karo ✅") },
            text = { Text(cmd.summary) },
            confirmButton = {
                TextButton(onClick = {
                    Confirmations.clear()
                    cmd.action()
                }) { Text("Haan, karo") }
            },
            dismissButton = {
                TextButton(onClick = { Confirmations.clear() }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = NeonBlue)
        content()
    }
}
