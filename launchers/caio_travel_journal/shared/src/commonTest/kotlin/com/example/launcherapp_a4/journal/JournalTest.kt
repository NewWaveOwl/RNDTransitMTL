package com.example.launcherapp_a4.journal

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JournalTest {

  @Test
  fun parsesHistoryReply() {
    val trips = parseHistoryPayload(
      "RNDHISTORY;1765635900000|C|Old Port walk|Berri-UQAM|Old Port|Metro, Bus|4;1765549500000|X|Cancelled ride|A|B||"
    )!!
    assertEquals(2, trips.size)
    assertEquals(TripEntry(1765635900000, false, "Old Port walk", "Berri-UQAM", "Old Port", "Metro, Bus", 4), trips[0])
    assertEquals(true, trips[1].cancelled)
    assertNull(trips[1].rating)
  }

  @Test
  fun emptyHistoryHasNoTrips() {
    assertEquals(emptyList(), parseHistoryPayload("RNDHISTORY"))
  }

  @Test
  fun otherRepliesAreNotHistory() {
    assertNull(parseHistoryPayload("History has 3 trips."))
    assertNull(parseHistoryPayload("Action canceled or no result returned"))
  }

  @Test
  fun decodesBrowserEscapes() {
    val trips = parseHistoryPayload("RNDHISTORY;1%7CC%7CMont-Royal%20%C3%A9t%C3%A9%7CA%7CB%7CBus%7C")!!
    assertEquals("Mont-Royal été", trips.single().title)
    assertEquals("100% kept", percentDecode("100% kept"))
  }

  @Test
  fun monthGridStartsOnSunday() {
    // December 2026 starts on a Tuesday and has 31 days.
    val cells = monthCells(LocalDate(2026, 12, 1))
    assertEquals(35, cells.size)
    assertEquals(listOf(null, null), cells.take(2))
    assertEquals(LocalDate(2026, 12, 1), cells[2])
    assertEquals(LocalDate(2026, 12, 31), cells[32])
  }
}
