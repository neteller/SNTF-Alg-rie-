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

    @Test
    fun longDistanceBejaiaBecharTebessaSchedulesAreAccurate() {
        val aghaBejaia = SntfScheduleData.trainsForLine("agha_bejaia", DayFilter.ALL).single()
        val bejaiaAgha = SntfScheduleData.trainsForLine("bejaia_agha", DayFilter.ALL).single()
        assertEquals(16, aghaBejaia.stops.size)
        assertEquals(17, bejaiaAgha.stops.size)
        assertTrue(bejaiaAgha.stops.any { it.stationId == "el_adjiba" })
        assertFalse(aghaBejaia.stops.any { it.stationId == "el_adjiba" })

        val oranBechar = SntfScheduleData.trainsForLine("oran_bechar", DayFilter.ALL).single()
        val becharOran = SntfScheduleData.trainsForLine("bechar_oran", DayFilter.ALL).single()
        assertEquals(14, oranBechar.stops.size)
        assertEquals(15, becharOran.stops.size)
        assertTrue(becharOran.stops.any { it.stationId == "oued_tlelat" })
        assertFalse(oranBechar.stops.any { it.stationId == "oued_tlelat" })

        val aghaTebessa = SntfScheduleData.trainsForLine("agha_tebessa", DayFilter.ALL).single()
        val tebessaAgha = SntfScheduleData.trainsForLine("tebessa_agha", DayFilter.ALL).single()
        assertEquals(19, aghaTebessa.stops.size)
        assertEquals(19, tebessaAgha.stops.size)
        assertEquals(
            setOf(java.util.Calendar.SUNDAY, java.util.Calendar.TUESDAY, java.util.Calendar.THURSDAY),
            aghaTebessa.operatingDays
        )
        assertFalse(aghaTebessa.runsOnDayOfWeek(java.util.Calendar.SATURDAY, DayFilter.WEEKDAYS))
        assertTrue(aghaTebessa.runsOnDayOfWeek(java.util.Calendar.SUNDAY, DayFilter.WEEKDAYS))
        assertEquals(
            setOf(java.util.Calendar.SATURDAY, java.util.Calendar.MONDAY, java.util.Calendar.WEDNESDAY),
            tebessaAgha.operatingDays
        )
        assertTrue(tebessaAgha.runsOnDayOfWeek(java.util.Calendar.SATURDAY, DayFilter.WEEKDAYS))
        assertFalse(tebessaAgha.runsOnDayOfWeek(java.util.Calendar.SUNDAY, DayFilter.WEEKDAYS))
    }

    @Test
    fun transferEngineWorksAcrossNetworkWithoutSpamOrBacktracking() {
        // 1. Alger -> Oran automatically discovers transfer at Agha (or El Harrach)
        val algerOran = SntfScheduleData.findJourneys("alger", "oran", DayFilter.ALL, includeTransfers = true)
        assertTrue("Expected Alger -> Oran connections via Agha", algerOran.any { it is JourneyOption.WithTransfer })
        val algerOranTransfers = algerOran.filterIsInstance<JourneyOption.WithTransfer>()
        assertTrue(algerOranTransfers.all { it.waitMinutes in 5..180 })
        // No duplicate transfers targeting the exact same Oran train on identical day sets
        val leg2Keys = algerOranTransfers.map { it.secondLeg.train.id to it.effectiveDays }
        assertEquals("Duplicate early feeders to same Oran train!", leg2Keys.size, leg2Keys.toSet().size)

        // 2. Bab Ezzouar -> Aéroport never backtracks via El Harrach
        val babAirport = SntfScheduleData.findJourneys("bab_ezzouar", "aeroport", DayFilter.ALL, includeTransfers = true)
        val babTransfers = babAirport.filterIsInstance<JourneyOption.WithTransfer>()
        assertTrue("Bab Ezzouar -> Aéroport should be direct", babTransfers.none { it.transferStationId == "el_harrach" })

        // 3. Blida -> Béchar discovers transfer at Oran (same GRANDES_LIGNES_ORAN branch!)
        val blidaBechar = SntfScheduleData.findJourneys("blida", "bechar", DayFilter.ALL, includeTransfers = true)
        assertTrue(
            "Expected Blida -> Béchar connection via Oran",
            blidaBechar.filterIsInstance<JourneyOption.WithTransfer>().any { it.transferStationId == "oran" }
        )

        // 4. Béjaïa -> Batna discovers Beni Mansour (same GRANDES_LIGNES_EST branch!)
        val bejaiaBatna = SntfScheduleData.findJourneys("bejaia", "batna", DayFilter.ALL, includeTransfers = true)
        assertTrue(
            "Expected Béjaïa -> Batna connection via Beni Mansour",
            bejaiaBatna.filterIsInstance<JourneyOption.WithTransfer>().any { it.transferStationId == "beni_mansour" }
        )

        // 5. Anti-backtracking & realistic wait invariants on Agha -> Oued Aissi
        val aghaOued = SntfScheduleData.findJourneys("agha", "oued_aissi", DayFilter.WEEKDAYS, includeTransfers = true)
        val aghaOuedTransfers = aghaOued.filterIsInstance<JourneyOption.WithTransfer>()
        for (tr in aghaOuedTransfers) {
            assertTrue("Wait out of range: ${tr.waitMinutes}", tr.waitMinutes in 4..60)
            val s1 = tr.firstLeg.segmentStops.map { it.stationId }.toSet()
            val s2 = tr.secondLeg.segmentStops.map { it.stationId }.toSet()
            assertEquals("Backtracking detected on ${tr.key}", setOf(tr.transferStationId), s1.intersect(s2))
            assertTrue("Empty effectiveDays on ${tr.key}", tr.effectiveDays.isNotEmpty())
        }

        // 6. Never pairs EXCEPT_FRIDAY with FRIDAY_ONLY
        val allPairs = listOf("alger" to "oued_aissi", "blida" to "thenia", "alger" to "el_affroun", "zeralda" to "aeroport")
        for ((from, to) in allPairs) {
            val transfers = SntfScheduleData.findJourneys(from, to, DayFilter.ALL, includeTransfers = true)
                .filterIsInstance<JourneyOption.WithTransfer>()
            for (tr in transfers) {
                assertTrue("Incompatible days paired on ${tr.key}", tr.effectiveDays.isNotEmpty())
                val s1 = tr.firstLeg.segmentStops.map { it.stationId }.toSet()
                val s2 = tr.secondLeg.segmentStops.map { it.stationId }.toSet()
                assertEquals("Loop/backtrack on $from -> $to: ${tr.key}", 1, s1.intersect(s2).size)
            }
        }
    }
}
