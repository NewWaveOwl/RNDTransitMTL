package com.example.launcherapp_a4.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone

/** One trip: the time it ended, its title, route, transports and rating. */
@Composable
fun TripRow(trip: TripEntry, timeZone: TimeZone) {
  val colors = MaterialTheme.colorScheme
  val shape = RoundedCornerShape(12.dp)
  val details = listOfNotNull(
    trip.transports.ifBlank { null },
    trip.rating?.coerceIn(0, 5)?.let { "★".repeat(it) + "☆".repeat(5 - it) },
    "Cancelled".takeIf { trip.cancelled },
  ).joinToString("  ·  ")

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.surface, shape)
      .border(1.dp, colors.outline, shape)
      .padding(12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = trip.endedAt(timeZone).clockTime(),
      style = MaterialTheme.typography.titleSmall,
      color = JournalPalette.Stamp,
    )
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(trip.title, style = MaterialTheme.typography.titleMedium)
      if (trip.from.isNotBlank() && trip.to.isNotBlank()) {
        Text("${trip.from} → ${trip.to}", style = MaterialTheme.typography.bodySmall)
      }
      if (details.isNotEmpty()) {
        Text(details, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
      }
    }
  }
}
