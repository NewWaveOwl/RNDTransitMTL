package com.example.launcherapp_a4.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.launcherapp_a4.rememberExternalAppLauncher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val TRIPS_KEY = "trips"
private fun noteKey(date: LocalDate) = "note:$date"

/**
 * The whole app on one page: fetch the trip history from RND Transit,
 * see it on a month calendar, and keep a journal note for any day.
 */
@OptIn(ExperimentalTime::class)
@Composable
fun JournalScreen() {
  val storage = rememberJournalStorage()
  val timeZone = remember { TimeZone.currentSystemDefault() }
  val today = remember { Clock.System.todayIn(timeZone) }

  var trips by remember { mutableStateOf(storage.read(TRIPS_KEY)?.let(::parseHistoryPayload).orEmpty()) }
  var status by remember {
    mutableStateOf(
      if (trips.isEmpty()) "No trips yet. Fetch your history from RND Transit."
      else "${trips.size} trips in your journal."
    )
  }
  var month by remember { mutableStateOf(today.firstOfMonth()) }
  var selected by remember { mutableStateOf(today) }
  var note by remember(selected) { mutableStateOf(storage.read(noteKey(selected)).orEmpty()) }
  var notesVersion by remember { mutableStateOf(0) }

  val tripsByDay = remember(trips) {
    trips.sortedBy { it.endedAtMillis }.groupBy { it.endedAt(timeZone).date }
  }
  val noteDays = remember(month, notesVersion) {
    monthCells(month).filterNotNull().filter { !storage.read(noteKey(it)).isNullOrBlank() }.toSet()
  }

  // Part A: just open RND Transit's history.
  val openTransit = rememberExternalAppLauncher()
  // Part B: open it and get the history back.
  val fetchHistory = rememberExternalAppLauncher { reply ->
    val fetched = parseHistoryPayload(reply)
    if (fetched == null) {
      status = "RND Transit replied: $reply"
    } else {
      trips = fetched
      storage.write(TRIPS_KEY, reply)
      status = "Fetched ${fetched.size} trips from RND Transit."
      fetched.maxByOrNull { it.endedAtMillis }?.let { latest ->
        selected = latest.endedAt(timeZone).date
        month = selected.firstOfMonth()
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .verticalScroll(rememberScrollState())
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    JournalHeader(
      status = status,
      onFetch = { fetchHistory("rndtransit://launch/history/confirm") },
      onOpenTransit = { openTransit("rndtransit://launch/history") },
    )
    MonthCalendar(
      month = month,
      today = today,
      selected = selected,
      tripDays = tripsByDay.keys,
      noteDays = noteDays,
      onMonthChange = { month = it },
      onSelect = { selected = it },
    )
    DayDetails(
      date = selected,
      trips = tripsByDay[selected].orEmpty(),
      timeZone = timeZone,
      note = note,
      onNoteChange = { text ->
        if (text.isBlank() != note.isBlank()) notesVersion++
        note = text
        storage.write(noteKey(selected), text.ifBlank { null })
      },
    )
  }
}
