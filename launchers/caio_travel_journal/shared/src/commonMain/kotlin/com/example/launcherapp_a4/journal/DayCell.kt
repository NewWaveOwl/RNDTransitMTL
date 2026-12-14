package com.example.launcherapp_a4.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate

/** One square of the calendar. A null [date] is an empty padding cell. */
@Composable
fun DayCell(
  date: LocalDate?,
  isToday: Boolean,
  isSelected: Boolean,
  hasTrip: Boolean,
  hasNote: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Box(modifier.aspectRatio(1f).padding(2.dp)) {
    if (date != null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .background(if (isSelected) colors.primary else Color.Transparent)
          .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.primary, CircleShape) else Modifier)
          .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = date.day.toString(),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
          color = if (isSelected) colors.onPrimary else colors.onSurface,
        )
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          if (hasTrip) {
            Box(Modifier.size(5.dp).background(JournalPalette.Stamp, CircleShape))
          }
          if (hasNote) {
            Box(Modifier.size(5.dp).background(if (isSelected) colors.onPrimary else colors.primary, CircleShape))
          }
        }
      }
    }
  }
}
