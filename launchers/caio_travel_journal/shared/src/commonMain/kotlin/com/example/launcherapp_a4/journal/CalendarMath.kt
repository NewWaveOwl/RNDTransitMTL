package com.example.launcherapp_a4.journal

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

internal fun LocalDate.firstOfMonth(): LocalDate = LocalDate(year, month, 1)

/**
 * The days of [firstOfMonth]'s month laid out in Sunday-first weeks.
 * Null cells pad the first and last week.
 */
internal fun monthCells(firstOfMonth: LocalDate): List<LocalDate?> {
  val daysInMonth = firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
  val leadingBlanks = firstOfMonth.dayOfWeek.isoDayNumber % 7
  val days = (1..daysInMonth).map { LocalDate(firstOfMonth.year, firstOfMonth.month, it) }
  val cells = List(leadingBlanks) { null } + days
  return cells + List((7 - cells.size % 7) % 7) { null }
}

/** "December 2026" */
internal fun LocalDate.monthTitle(): String = "${month.name.capitalized()} $year"

/** "Sunday, December 13, 2026" */
internal fun LocalDate.longTitle(): String =
  "${dayOfWeek.name.capitalized()}, ${month.name.capitalized()} $day, $year"

/** "14:05" */
internal fun LocalDateTime.clockTime(): String =
  "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

@OptIn(ExperimentalTime::class)
internal fun TripEntry.endedAt(timeZone: TimeZone): LocalDateTime =
  Instant.fromEpochMilliseconds(endedAtMillis).toLocalDateTime(timeZone)

private fun String.capitalized(): String = lowercase().replaceFirstChar { it.uppercase() }
