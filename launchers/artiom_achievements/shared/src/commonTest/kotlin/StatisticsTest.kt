/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.achievementtracker

import kotlin.test.*

class StatisticsTest {
    @Test fun readsRankAndBadges() {
        val stats = assertNotNull(readStatistics(
            """{"trips":2,"walked":1200,"metres":3800,"badges":["first_trip","night"],
                "leaders":[{"place":1,"position":2,"mine":true,"score":2}]}"""
        ))
        assertEquals(Rider(1, 2, 2.0, true), stats.boards["badges"]?.single())
        assertEquals(setOf("first_trip", "night"), stats.badges)
    }

    @Test fun distinguishesEmptyBoardFromOlderServer() {
        assertNull(readStatistics("""{"trips":0,"metres":0,"badges":[]}""")!!.boards["badges"])
        assertEquals(emptyList(), readStatistics("""{"trips":0,"metres":0,"badges":[],"leaders":[]}""")!!.boards["badges"])
        assertEquals(4, readStatistics("10|1000|100000")!!.badges.size)
    }

    @Test fun readsSeparateRankingsAndFormatsUnits() {
        val stats = readStatistics("""{"trips":1,"metres":1250,"badges":[],"boards":{
            "bike":[{"place":1,"position":1,"score":1250.5,"mine":true}],"bus":[]}}""")!!
        assertEquals("1.25", Ranking.Bike.format(stats.boards.getValue("bike").single().score))
        assertTrue(stats.boards.getValue("bus").isEmpty())
        assertEquals("1h 2m 3s", Ranking.Time.format(3723.0))
        assertEquals("4", Ranking.Trips.format(4.0))
    }

    @Test fun guestKeepsPersonalProgressWithoutClaimingAnyRank() {
        val stats = assertNotNull(readStatistics("""{"guest":true,"trips":4,"metres":3200,"badges":["first_trip"],
            "leaders":[{"place":1,"position":1,"score":4,"mine":true}],
            "boards":{"trips":[{"place":1,"position":1,"score":7,"mine":true}]}}"""))
        assertTrue(stats.guest)
        assertEquals(4L, stats.trips)
        assertEquals(setOf("first_trip"), stats.badges)
        assertTrue(stats.boards.isEmpty())
    }

    @Test fun showsNicknamesOnPodiumAndActivityBoardsWithLegacyFallback() {
        val stats = assertNotNull(readStatistics("""{"trips":1,"metres":0,"badges":[],
            "leaders":[{"place":1,"position":1,"score":3,"mine":false,"nickname":"  Léa  "},
                       {"place":2,"position":2,"score":2,"mine":false,"nickname":null}],
            "boards":{"walk":[{"place":1,"position":1,"score":120,"mine":true,"nickname":"Blue Owl"},
                              {"place":2,"position":2,"score":110,"mine":false,"nickname":"   "}]}}"""))
        assertEquals(listOf("Léa", "Rider 2"), stats.boards.getValue("badges").map { it.label })
        assertEquals(listOf("Blue Owl (you)", "Rider 2"), stats.boards.getValue("walk").map { it.label })
    }

    @Test fun rejectsInvalidResults() {
        for (raw in listOf("1|NaN|2", "1|9|8", "Cancelled", """{"trips":-1,"metres":0,"badges":[]}""")) {
            assertNull(readStatistics(raw))
        }
    }
}
