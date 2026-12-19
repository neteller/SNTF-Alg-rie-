package com.example

import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.OperatingRule
import com.example.data.model.formatDuration
import com.example.data.model.formatMinutes
import com.example.data.schedule.SntfScheduleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SntfScheduleTest {

    @Test
    fun allTrainsHaveValidStationsAndMonotonicTimes() {
        val validIds = SntfScheduleData.stations.map { it.id }.toSet()
        assertTrue("Expected trains to be loaded", SntfScheduleData.allTrains.isNotEmpty())

        for (train in SntfScheduleData.allTrains) {
            assertTrue("Train ${train.number} needs at least 2 stops", train.stops.size >= 2)
            for (stop in train.stops) {
                assertTrue("Invalid station ${stop.stationId} in train ${train.number}", stop.stationId in validIds)
                assertTrue(
                    "Arrival after departure in ${train.id} at ${stop.stationId}",
                    stop.arrivalMinutes <= stop.minutes
                )
            }
            for (i in 0 until train.stops.lastIndex) {
                val curr = train.stops[i]
                val next = train.stops[i + 1]
                assertTrue(
                    "Non-monotonic times in ${train.id}: ${curr.stationId}(${formatMinutes(curr.minutes)}) -> ${next.stationId}(${formatMinutes(next.arrivalMinutes)})",
                    next.arrivalMinutes > curr.minutes
                )
            }
        }
    }

    @Test
    fun fridayFilterIncludesOnlyDailyAndFridayTrains() {
        val algerTheniaFriday = SntfScheduleData.trainsForLine("alger_thenia", DayFilter.FRIDAY)
        assertTrue(algerTheniaFriday.any { it.number == "73" && it.rule == OperatingRule.FRIDAY_ONLY })
        assertTrue(algerTheniaFriday.any { it.id == "t75_f" && it.rule == OperatingRule.FRIDAY_ONLY })
        assertFalse(algerTheniaFriday.any { it.number == "27" && it.rule == OperatingRule.EXCEPT_FRIDAY })
        assertFalse(algerTheniaFriday.any { it.id == "t75_w" })
    }

    @Test
    fun weekdayFilterExcludesFridayOnlyTrains() {
        val theniaAlgerWeekdays = SntfScheduleData.trainsForLine("thenia_alger", DayFilter.WEEKDAYS)
        assertTrue(theniaAlgerWeekdays.any { it.number == "22" })
        assertFalse(theniaAlgerWeekdays.any { it.number == "46" })
    }

    @Test
    fun aghaToOuedAissiFindsDirectAndTransferJourneys() {
        val all = SntfScheduleData.findJourneys("agha", "oued_aissi", DayFilter.WEEKDAYS, includeTransfers = true)
        val directs = all.filterIsInstance<JourneyOption.Direct>()
        val transfers = all.filterIsInstance<JourneyOption.WithTransfer>()

        assertEquals(listOf("105", "119", "121"), directs.map { it.train.number })
        assertTrue("Expected smart transfers via Thénia", transfers.isNotEmpty())
        assertTrue(transfers.all { it.waitMinutes in 3..75 })
    }

    @Test
    fun durationAndClockFormattingWorkCorrectly() {
        assertEquals("06:25", formatMinutes(6 * 60 + 25))
        assertEquals("59 min", formatDuration(59))
        assertEquals("1h 08", formatDuration(68))
        assertEquals("2h", formatDuration(120))
    }

    @Test
    fun newLinesHaveCompleteOfficialCountsAndFridayRules() {
        assertEquals(14, SntfScheduleData.trainsForLine("agha_aeroport", DayFilter.ALL).size)
        assertEquals(14, SntfScheduleData.trainsForLine("aeroport_agha", DayFilter.ALL).size)
        assertEquals(14, SntfScheduleData.trainsForLine("agha_zeralda", DayFilter.ALL).size)
        assertEquals(14, SntfScheduleData.trainsForLine("zeralda_agha", DayFilter.ALL).size)
        assertEquals(18, SntfScheduleData.trainsForLine("alger_el_affroun", DayFilter.ALL).size)
        assertEquals(19, SntfScheduleData.trainsForLine("el_affroun_alger", DayFilter.ALL).size)
        assertEquals(3, SntfScheduleData.trainsForLine("thenia_el_affroun", DayFilter.ALL).size)
        assertEquals(3, SntfScheduleData.trainsForLine("el_affroun_thenia", DayFilter.ALL).size)
        assertEquals(3, SntfScheduleData.trainsForLine("thenia_zeralda", DayFilter.ALL).size)
        assertEquals(3, SntfScheduleData.trainsForLine("zeralda_thenia", DayFilter.ALL).size)

        // Friday-only replacements on El Affroun
        val affrounFriday = SntfScheduleData.trainsForLine("el_affroun_alger", DayFilter.FRIDAY)
        assertTrue(affrounFriday.any { it.id == "t1028_f" })
        assertFalse(affrounFriday.any { it.id == "t1028_w" })
        assertTrue(affrounFriday.any { it.id == "t1036" })
    }

    @Test
    fun transversalAndMultiHubTransfersWork() {
        val directs = SntfScheduleData.findJourneys("thenia", "el_affroun", DayFilter.WEEKDAYS, includeTransfers = false)
        assertTrue(directs.any { (it as JourneyOption.Direct).train.number == "B124/125" })

        val toAirport = SntfScheduleData.findJourneys("blida", "aeroport", DayFilter.ALL, includeTransfers = true)
        assertTrue("Expected transfer options Blida -> Aéroport", toAirport.any { it is JourneyOption.WithTransfer })

        val affrounToZeralda = SntfScheduleData.findJourneys("blida", "zeralda", DayFilter.WEEKDAYS, includeTransfers = true)
        assertTrue("Expected transfer options Blida -> Zéralda via Birtouta", affrounToZeralda.any { it is JourneyOption.WithTransfer })
    }
}
