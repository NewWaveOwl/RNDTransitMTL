package com.example.launcherapp_a4.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** The selected day: its trips from RND Transit and the journal note. */
@Composable
fun DayDetails(
  date: LocalDate,
  trips: List<TripEntry>,
  timeZone: TimeZone,
  note: String,
  onNoteChange: (String) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(date.longTitle(), style = MaterialTheme.typography.headlineSmall)

    if (trips.isEmpty()) {
      Text(
        text = "No trips on this day.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
      )
    } else {
      trips.forEach { trip -> TripRow(trip, timeZone) }
    }

    Text("Journal", style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(
      value = note,
      onValueChange = onNoteChange,
      placeholder = { Text("What happened today?") },
      minLines = 4,
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        unfocusedBorderColor = colors.outline,
      ),
      modifier = Modifier.fillMaxWidth(),
    )
  }
}
