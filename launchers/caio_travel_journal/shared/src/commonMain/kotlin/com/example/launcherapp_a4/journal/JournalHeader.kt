package com.example.launcherapp_a4.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Title, the two RND Transit buttons, and the last fetch status. */
@Composable
fun JournalHeader(
  status: String,
  onFetch: () -> Unit,
  onOpenTransit: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "RND TRANSIT",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      letterSpacing = 2.sp,
    )
    Text("Travel Journal", style = MaterialTheme.typography.headlineLarge)
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(onClick = onFetch) { Text("Fetch my history") }
      TextButton(onClick = onOpenTransit) { Text("Open RND Transit") }
    }
    Text(
      text = status,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
