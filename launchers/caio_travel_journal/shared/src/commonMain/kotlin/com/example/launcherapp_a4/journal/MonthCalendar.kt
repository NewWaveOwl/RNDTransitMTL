package com.example.launcherapp_a4.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private val WeekdayInitials = listOf("S", "M", "T", "W", "T", "F", "S")

/** One month of days. Days with a trip get a red dot, days with a journal note a blue one. */
@Composable
fun MonthCalendar(
  month: LocalDate,
  today: LocalDate,
  selected: LocalDate,
  tripDays: Set<LocalDate>,
  noteDays: Set<LocalDate>,
  onMonthChange: (LocalDate) -> Unit,
  onSelect: (LocalDate) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Card(
    colors = CardDefaults.cardColors(containerColor = colors.surface),
    border = BorderStroke(1.dp, colors.outline),
  ) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onMonthChange(month.minus(1, DateTimeUnit.MONTH)) }) {
          Text("‹", style = MaterialTheme.typography.titleLarge)
        }
        Text(
          text = month.monthTitle(),
          style = MaterialTheme.typography.titleLarge,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { onMonthChange(month.plus(1, DateTimeUnit.MONTH)) }) {
          Text("›", style = MaterialTheme.typography.titleLarge)
        }
      }

      Row {
        WeekdayInitials.forEach { initial ->
          Text(
            text = initial,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      monthCells(month).chunked(7).forEach { week ->
        Row {
          week.forEach { date ->
            DayCell(
              date = date,
              isToday = date == today,
              isSelected = date == selected,
              hasTrip = date in tripDays,
              hasNote = date in noteDays,
              onClick = { if (date != null) onSelect(date) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 4.dp),
      ) {
        Text("●", color = JournalPalette.Stamp, style = MaterialTheme.typography.labelSmall)
        Text("trip", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        Text("   ●", color = colors.primary, style = MaterialTheme.typography.labelSmall)
        Text("journal note", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
      }
    }
  }
}
