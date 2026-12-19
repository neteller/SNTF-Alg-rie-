package com.example.data.schedule

import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.OperatingRule
import com.example.data.model.TrainService
import java.util.Calendar

/**
 * Graph-based SNTF journey & smart transfer engine.
 *
 * Key guarantees:
 * 1. Dynamic hub discovery across the entire network (suburban, airport, transversal,
 *    and Grandes Lignes including Agha, El Harrach, Birtouta, Bab Ezzouar, Thénia,
 *    Beni Mansour, Bordj Bou Arréridj, El Gourzi, Oran, etc.).
 * 2. Zero backtracking or looping (leg 1 and leg 2 share strictly the single transfer hub).
 * 3. Exact calendar day-of-week compatibility across midnight wraparounds (e.g. Tébessa,
 *    Touggourt, Annaba night trains paired accurately with suburban or regional feeders).
 * 4. Realistic wait windows (4..60 min suburban↔suburban, 5..180 min with Grandes Lignes).
 * 5. Day-aware Pareto dominance & anti-spam pruning (no redundant early departures to the
 *    same connecting train, no dominated transfers behind direct trains).
 */
object SntfTransferEngine {

    private const val MINUTES_PER_DAY = 24 * 60
    private const val SUBURBAN_MIN_WAIT = 4
    private const val SUBURBAN_MAX_WAIT = 60
    private const val MIXED_MIN_WAIT = 5
    private const val MIXED_MAX_WAIT = 180
    private const val LONG_TO_LONG_MIN_WAIT = 10
    private const val LONG_TO_LONG_MAX_WAIT = 480

    private val longDistanceLineIds: Set<String> = setOf(
        "agha_oran", "oran_agha",
        "agha_annaba", "annaba_agha",
        "agha_batna", "batna_agha",
        "agha_touggourt", "touggourt_agha",
        "agha_bejaia", "bejaia_agha",
        "agha_tebessa", "tebessa_agha",
        "oran_bechar", "bechar_oran"
    )

    private val orderedDaysSatToFri = listOf(
        Calendar.SATURDAY,
        Calendar.SUNDAY,
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY
    )

    private fun dayLabelFr(day: Int): String = when (day) {
        Calendar.SATURDAY -> "Sam"
        Calendar.SUNDAY -> "Dim"
        Calendar.MONDAY -> "Lun"
        Calendar.TUESDAY -> "Mar"
        Calendar.WEDNESDAY -> "Mer"
        Calendar.THURSDAY -> "Jeu"
        Calendar.FRIDAY -> "Ven"
        else -> ""
    }

    private fun dayLabelAr(day: Int): String = when (day) {
        Calendar.SATURDAY -> "السبت"
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الإثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        Calendar.FRIDAY -> "الجمعة"
        else -> ""
    }

    private fun shiftDay(day: Int, deltaDays: Int): Int {
        val idx = ((day - Calendar.SUNDAY) + deltaDays) % 7
        val normalized = if (idx < 0) idx + 7 else idx
        return Calendar.SUNDAY + normalized
    }

    private fun isLongDistance(train: TrainService): Boolean = train.lineId in longDistanceLineIds

    private data class TrainStopRef(val train: TrainService, val stopIndex: Int)

    private val stopsByStation: Map<String, List<TrainStopRef>> by lazy {
        val map = mutableMapOf<String, MutableList<TrainStopRef>>()
        for (train in SntfScheduleData.allTrains) {
            train.stops.forEachIndexed { idx, stop ->
                map.getOrPut(stop.stationId) { mutableListOf() }.add(TrainStopRef(train, idx))
            }
        }
        map
    }

    private fun buildDirectLeg(train: TrainService, fromIdx: Int, toIdx: Int): JourneyOption.Direct {
        val fromStop = train.stops[fromIdx]
        val toStop = train.stops[toIdx]
        return JourneyOption.Direct(
            train = train,
            fromStop = fromStop,
            toStop = toStop,
            segmentStops = train.stops.subList(fromIdx, toIdx + 1)
        )
    }

    private fun buildDirectLeg(train: TrainService, fromId: String, toId: String): JourneyOption.Direct? {
        val fromIdx = train.stops.indexOfFirst { it.stationId == fromId }
        if (fromIdx == -1) return null
        val toIdx = train.stops.indexOfFirst { it.stationId == toId }
        if (toIdx == -1 || toIdx <= fromIdx) return null
        return buildDirectLeg(train, fromIdx, toIdx)
    }

    /**
     * Returns all real transfer hub stations that lie on a valid non-backtracking 1-transfer path
     * from [fromId] to [toId].
     */
    fun transferHubsFor(fromId: String, toId: String): List<String> {
        if (fromId == toId) return emptyList()
        val fromRefs = stopsByStation[fromId] ?: return emptyList()
        val toRefs = stopsByStation[toId] ?: return emptyList()

        val reachableFromOrigin = mutableSetOf<String>()
        for (ref in fromRefs) {
            for (i in (ref.stopIndex + 1) until ref.train.stops.size) {
                reachableFromOrigin.add(ref.train.stops[i].stationId)
            }
        }
        val canReachDest = mutableSetOf<String>()
        for (ref in toRefs) {
            for (i in 0 until ref.stopIndex) {
                canReachDest.add(ref.train.stops[i].stationId)
            }
        }
        return reachableFromOrigin.intersect(canReachDest).filter { it != fromId && it != toId }
    }

    private data class WaitMatch(val waitMinutes: Int, val leg2DayShift: Int)

    private fun computeBestWait(
        leg1: JourneyOption.Direct,
        leg2: JourneyOption.Direct,
        minWait: Int,
        maxWait: Int
    ): WaitMatch? {
        val arr1 = leg1.arrivalMinutes
        val dep2 = leg2.departureMinutes

        val arr1DayOffset = arr1 / MINUTES_PER_DAY
        val arr1Clock = arr1 % MINUTES_PER_DAY
        val dep2DayOffset = dep2 / MINUTES_PER_DAY
        val dep2Clock = dep2 % MINUTES_PER_DAY

        val waitCrossesMidnight = if (dep2Clock < arr1Clock) 1 else 0
        val waitMinutes = (dep2Clock - arr1Clock) + waitCrossesMidnight * MINUTES_PER_DAY
        if (waitMinutes !in minWait..maxWait) return null

        // Exact shift of leg2's ORIGIN departure day relative to leg1's ORIGIN departure day
        val leg2OriginDayShift = arr1DayOffset + waitCrossesMidnight - dep2DayOffset
        return WaitMatch(waitMinutes = waitMinutes, leg2DayShift = leg2OriginDayShift)
    }

    private fun validDepartureDaysForTransfer(
        leg1: JourneyOption.Direct,
        leg2: JourneyOption.Direct,
        leg2DayShift: Int
    ): Set<Int> {
        val days1 = leg1.effectiveDays
        val days2 = leg2.effectiveDays
        val result = mutableSetOf<Int>()
        for (d in days1) {
            val leg2Day = shiftDay(d, leg2DayShift)
            if (leg2Day in days2) {
                result.add(d)
            }
        }
        return result
    }

    private fun allowedDaysForFilter(filter: DayFilter): Set<Int> = when (filter) {
        DayFilter.ALL -> TrainService.ALL_DAYS_OF_WEEK
        DayFilter.WEEKDAYS -> TrainService.WEEKDAYS_SAT_TO_THU
        DayFilter.FRIDAY -> TrainService.FRIDAY_ONLY_SET
    }

    private fun computeLabels(
        validDays: Set<Int>,
        hasCustomDays: Boolean
    ): Triple<OperatingRule, String?, String?> {
        val rule = when {
            validDays == TrainService.FRIDAY_ONLY_SET -> OperatingRule.FRIDAY_ONLY
            Calendar.FRIDAY !in validDays -> OperatingRule.EXCEPT_FRIDAY
            else -> OperatingRule.DAILY
        }
        if (!hasCustomDays ||
            validDays == TrainService.ALL_DAYS_OF_WEEK ||
            validDays == TrainService.WEEKDAYS_SAT_TO_THU ||
            validDays == TrainService.FRIDAY_ONLY_SET
        ) {
            return Triple(rule, null, null)
        }
        val ordered = orderedDaysSatToFri.filter { it in validDays }
        val fr = ordered.joinToString(" • ") { dayLabelFr(it) }
        val ar = ordered.joinToString(" • ") { dayLabelAr(it) }
        return Triple(rule, fr, ar)
    }

    private fun hubPreferenceScore(tr: JourneyOption.WithTransfer): Int {
        // Prefer comfortable wait (>= 8 min) and hubs that minimize backtracking/risk
        val comfortPenalty = if (tr.waitMinutes < 8) 50 else 0
        val hubBonus = when (tr.transferStationId) {
            "agha", "el_harrach", "thenia", "bab_ezzouar", "birtouta", "blida", "beni_mansour", "el_gourzi", "oran" -> 0
            else -> 15
        }
        return comfortPenalty + hubBonus + tr.waitMinutes
    }

    /**
     * Finds optimal direct journeys and clean, non-redundant 1-transfer connections.
     */
    fun findJourneys(
        fromId: String,
        toId: String,
        dayFilter: DayFilter,
        includeTransfers: Boolean
    ): List<JourneyOption> {
        if (fromId == toId) return emptyList()
        val filterDays = allowedDaysForFilter(dayFilter)

        val eligibleTrains = SntfScheduleData.allTrains.filter { train ->
            train.rule.runsOn(dayFilter) && train.effectiveDaysOfWeek().any { it in filterDays }
        }

        val directs = eligibleTrains.mapNotNull { train ->
            buildDirectLeg(train, fromId, toId)
        }

        if (!includeTransfers) {
            return directs.sortedWith(
                compareBy<JourneyOption> { it.departureMinutes }.thenBy { it.totalDurationMinutes }
            )
        }

        val directTrainIds = directs.map { it.train.id }.toSet()

        // Index legs departing from origin and arriving at destination by hub
        val firstLegsByHub = mutableMapOf<String, MutableList<JourneyOption.Direct>>()
        for (ref in stopsByStation[fromId].orEmpty()) {
            val train = ref.train
            if (train.id in directTrainIds || !train.rule.runsOn(dayFilter)) continue
            if (train.effectiveDaysOfWeek().none { it in filterDays }) continue
            for (i in (ref.stopIndex + 1) until train.stops.size) {
                val hubId = train.stops[i].stationId
                if (hubId == toId) continue
                firstLegsByHub.getOrPut(hubId) { mutableListOf() }
                    .add(buildDirectLeg(train, ref.stopIndex, i))
            }
        }

        val secondLegsByHub = mutableMapOf<String, MutableList<JourneyOption.Direct>>()
        for (ref in stopsByStation[toId].orEmpty()) {
            val train = ref.train
            if (train.id in directTrainIds || !train.rule.runsOn(dayFilter)) continue
            if (train.effectiveDaysOfWeek().none { it in filterDays }) continue
            for (i in 0 until ref.stopIndex) {
                val hubId = train.stops[i].stationId
                if (hubId == fromId || hubId !in firstLegsByHub) continue
                secondLegsByHub.getOrPut(hubId) { mutableListOf() }
                    .add(buildDirectLeg(train, i, ref.stopIndex))
            }
        }

        // Step A: Build valid non-backtracking transfers, keeping the single best hub per (train1, train2)
        val bestByTrainPair = mutableMapOf<Pair<String, String>, JourneyOption.WithTransfer>()

        for ((hubId, firstLegs) in firstLegsByHub) {
            val secondLegs = secondLegsByHub[hubId] ?: continue
            for (leg1 in firstLegs) {
                val leg1StationIds = leg1.segmentStops.map { it.stationId }.toSet()
                val isLeg1Long = isLongDistance(leg1.train)

                for (leg2 in secondLegs) {
                    if (leg2.train.id == leg1.train.id) continue

                    // Anti-backtracking & anti-looping: segments may share ONLY the single transfer hub
                    val leg2StationIds = leg2.segmentStops.map { it.stationId }.toSet()
                    if (leg1StationIds.intersect(leg2StationIds).size != 1) continue

                    val isLeg2Long = isLongDistance(leg2.train)
                    val (minWait, maxWait) = when {
                        isLeg1Long && isLeg2Long -> LONG_TO_LONG_MIN_WAIT to LONG_TO_LONG_MAX_WAIT
                        isLeg1Long || isLeg2Long -> MIXED_MIN_WAIT to MIXED_MAX_WAIT
                        else -> SUBURBAN_MIN_WAIT to SUBURBAN_MAX_WAIT
                    }

                    val match = computeBestWait(leg1, leg2, minWait, maxWait) ?: continue
                    val validDays = validDepartureDaysForTransfer(leg1, leg2, match.leg2DayShift)
                    if (validDays.none { it in filterDays }) continue

                    val hasCustom = leg1.train.operatingDays != null || leg2.train.operatingDays != null
                    val (rule, labelFr, labelAr) = computeLabels(validDays, hasCustom)
                    val candidate = JourneyOption.WithTransfer(
                        firstLeg = leg1,
                        secondLeg = leg2,
                        transferStationId = hubId,
                        waitMinutes = match.waitMinutes,
                        effectiveDays = validDays,
                        computedRule = rule,
                        customDaysLabelFr = labelFr,
                        customDaysLabelAr = labelAr
                    )

                    val pairKey = leg1.train.id to leg2.train.id
                    val existing = bestByTrainPair[pairKey]
                    if (existing == null || hubPreferenceScore(candidate) < hubPreferenceScore(existing)) {
                        bestByTrainPair[pairKey] = candidate
                    }
                }
            }
        }

        // Step B: Prune redundant transfers sharing the same leg1 or leg2 on identical/subset day sets
        val rawTransfers = bestByTrainPair.values.toList()

        // Step C: Exact day-aware Pareto dominance (kills dominated transfers behind directs or faster transfers)
        val combined: List<JourneyOption> = directs + rawTransfers
        val paretoOptimal = combined.filter { a ->
            combined.none { b ->
                if (a === b) return@none false
                val bCoversA = a.effectiveDays.all { it in b.effectiveDays }
                if (!bCoversA) return@none false

                val bStartsNoEarlier = b.departureMinutes >= a.departureMinutes
                val bArrivesNoLater = b.arrivalMinutes <= a.arrivalMinutes
                if (!bStartsNoEarlier || !bArrivesNoLater) return@none false

                val strictlyBetterTime =
                    b.departureMinutes > a.departureMinutes || b.arrivalMinutes < a.arrivalMinutes
                val directBeatsTransfer =
                    b is JourneyOption.Direct && a is JourneyOption.WithTransfer

                when {
                    directBeatsTransfer -> true
                    a is JourneyOption.Direct && b is JourneyOption.WithTransfer -> false
                    strictlyBetterTime -> true
                    // Equal dep & arr between two transfers: prefer the one with more comfortable wait
                    a is JourneyOption.WithTransfer && b is JourneyOption.WithTransfer -> {
                        val scoreA = hubPreferenceScore(a)
                        val scoreB = hubPreferenceScore(b)
                        scoreB < scoreA || (scoreB == scoreA && b.key < a.key)
                    }
                    else -> false
                }
            }
        }

        // Step D: Anti-spam per connecting leg — for identical (leg2.train.id, effectiveDays), keep only
        // the latest-departing leg1 (wait >= comfortable) so users aren't spammed by 5 early feeders.
        val dedupedByLeg2 = paretoOptimal.filter { option ->
            if (option !is JourneyOption.WithTransfer) return@filter true
            paretoOptimal.none { other ->
                other !== option &&
                    other is JourneyOption.WithTransfer &&
                    other.secondLeg.train.id == option.secondLeg.train.id &&
                    option.effectiveDays.all { it in other.effectiveDays } &&
                    other.departureMinutes > option.departureMinutes &&
                    other.waitMinutes >= 4
            }
        }

        return dedupedByLeg2.sortedWith(
            compareBy<JourneyOption> { it.departureMinutes }
                .thenBy { it.totalDurationMinutes }
                .thenBy { if (it is JourneyOption.Direct) 0 else 1 }
        )
    }
}
