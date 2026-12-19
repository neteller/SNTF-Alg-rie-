package com.example.data.schedule

import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.OperatingRule
import com.example.data.model.TrainService
import com.example.data.model.TrainStop
import java.util.Calendar

/**
 * Graph-based SNTF journey & smart transfer engine.
 *
 * Design guarantees:
 * 1. Boarding-day normalization: Night trains boarded after midnight at an intermediate station
 *    (e.g. Annaba -> Agha stopping at Thénia at 06:06 +1 day) are normalized to clock minutes
 *    [0..1439] with their exact shifted boarding days ({Mar, Jeu, Sam} instead of {Lun, Mer, Ven}).
 * 2. Direct-first: Direct trains are ALWAYS returned unaltered. Transfers never duplicate or
 *    overshadow a direct train running at a comparable time on the same day.
 * 3. Symmetric wait windows based on the connecting (leg 2) train's frequency so a long-distance
 *    leg 1 train can never outrank a better suburban leg 1 train with an absurd wait.
 *    - Connecting suburban/airport/transversal: 4..60 min
 *    - Suburban feeder -> Grande Ligne: 5..120 min
 *    - Grande Ligne -> Grande Ligne: 10..480 min
 * 4. Zero backtracking or looping: leg 1 and leg 2 share strictly the single transfer hub.
 * 5. Exact per-day calendar algebra: Pareto dominance and anti-spam pruning are evaluated
 *    independently for each boarding day of the week (Sat..Fri), then each surviving transfer's
 *    effective days and rule badge (e.g. "Vendredi seul.") are recomputed from the exact days
 *    where it is actually optimal.
 */
object SntfTransferEngine {

    private const val MINUTES_PER_DAY = 24 * 60
    private const val SUBURBAN_MIN_WAIT = 4
    private const val SUBURBAN_MAX_WAIT = 60
    private const val FEEDER_TO_LONG_MIN_WAIT = 5
    private const val FEEDER_TO_LONG_MAX_WAIT = 120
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

    private val majorHubIds: Set<String> = setOf(
        "agha", "el_harrach", "thenia", "bab_ezzouar",
        "birtouta", "blida", "beni_mansour", "el_gourzi", "oran"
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

    @Volatile
    private var cachedStopsByStation: Map<String, List<TrainStopRef>>? = null

    private val stopsByStation: Map<String, List<TrainStopRef>>
        get() {
            cachedStopsByStation?.let { return it }
            return synchronized(this) {
                cachedStopsByStation ?: buildMap<String, MutableList<TrainStopRef>> {
                    for (train in SntfScheduleData.allTrains) {
                        train.stops.forEachIndexed { idx, stop ->
                            getOrPut(stop.stationId) { mutableListOf() }.add(TrainStopRef(train, idx))
                        }
                    }
                }.also { cachedStopsByStation = it }
            }
        }

    fun invalidateCache() {
        synchronized(this) {
            cachedStopsByStation = null
        }
    }

    /**
     * Builds a boarding-day-normalized leg from [fromIdx] to [toIdx].
     * If [fromIdx] occurs on day +k of a night train, all stop minutes are shifted down by
     * k * 1440 so departureMinutes is strictly in [0..1439], and effectiveDays / labels are
     * shifted forward by +k days so they represent the ACTUAL boarding calendar day.
     */
    private fun buildDirectLeg(train: TrainService, fromIdx: Int, toIdx: Int): JourneyOption.Direct {
        val rawStops = train.stops.subList(fromIdx, toIdx + 1)
        val dayShift = rawStops.first().minutes / MINUTES_PER_DAY

        if (dayShift == 0) {
            return JourneyOption.Direct(
                train = train,
                fromStop = rawStops.first(),
                toStop = rawStops.last(),
                segmentStops = rawStops
            )
        }

        val shiftMinutes = dayShift * MINUTES_PER_DAY
        val normalizedStops = rawStops.map { stop ->
            TrainStop(
                stationId = stop.stationId,
                minutes = stop.minutes - shiftMinutes,
                arrivalMinutes = stop.arrivalMinutes - shiftMinutes
            )
        }
        val shiftedDays = train.effectiveDaysOfWeek().map { shiftDay(it, dayShift) }.toSet()
        val (rule, labelFr, labelAr) = computeLabels(shiftedDays)

        return JourneyOption.Direct(
            train = train,
            fromStop = normalizedStops.first(),
            toStop = normalizedStops.last(),
            segmentStops = normalizedStops,
            computedRule = rule,
            customDaysLabelFr = labelFr,
            customDaysLabelAr = labelAr,
            effectiveDays = shiftedDays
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

    private data class WaitMatch(val waitMinutes: Int, val leg2BoardingDayShift: Int)

    private fun computeBestWait(
        leg1: JourneyOption.Direct,
        leg2: JourneyOption.Direct,
        minWait: Int,
        maxWait: Int
    ): WaitMatch? {
        // Both leg1 and leg2 are already boarding-day-normalized (departure in [0..1439])
        val arr1 = leg1.arrivalMinutes
        val dep2 = leg2.departureMinutes

        val arr1DayOffset = arr1 / MINUTES_PER_DAY
        val arr1Clock = arr1 % MINUTES_PER_DAY

        val waitCrossesMidnight = if (dep2 < arr1Clock) 1 else 0
        val waitMinutes = (dep2 - arr1Clock) + waitCrossesMidnight * MINUTES_PER_DAY
        if (waitMinutes !in minWait..maxWait) return null

        // Shift from leg1's boarding day at origin to leg2's boarding day at hub
        val leg2BoardingDayShift = arr1DayOffset + waitCrossesMidnight
        return WaitMatch(waitMinutes = waitMinutes, leg2BoardingDayShift = leg2BoardingDayShift)
    }

    private fun validDepartureDaysForTransfer(
        leg1: JourneyOption.Direct,
        leg2: JourneyOption.Direct,
        leg2BoardingDayShift: Int
    ): Set<Int> {
        val days1 = leg1.effectiveDays
        val days2 = leg2.effectiveDays
        val result = mutableSetOf<Int>()
        for (d in days1) {
            if (shiftDay(d, leg2BoardingDayShift) in days2) {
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

    private fun computeLabels(validDays: Set<Int>): Triple<OperatingRule, String?, String?> {
        val rule = when {
            validDays == TrainService.FRIDAY_ONLY_SET -> OperatingRule.FRIDAY_ONLY
            Calendar.FRIDAY !in validDays -> OperatingRule.EXCEPT_FRIDAY
            else -> OperatingRule.DAILY
        }
        if (validDays == TrainService.ALL_DAYS_OF_WEEK ||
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
        val comfortPenalty = if (tr.waitMinutes < 8) 50 else 0
        val hubBonus = if (tr.transferStationId in majorHubIds) 0 else 15
        return comfortPenalty + hubBonus + tr.waitMinutes
    }

    private fun isOvershadowedByDirectOnDay(
        tr: JourneyOption.WithTransfer,
        directsOnDay: List<JourneyOption.Direct>
    ): Boolean {
        if (directsOnDay.isEmpty()) return false
        val proximityWindow = if (directsOnDay.size >= 8) 45 else 25
        val arrTolerance = if (directsOnDay.size >= 8) 15 else 10
        return directsOnDay.any { dir ->
            val strictDominates = dir.departureMinutes >= tr.departureMinutes &&
                dir.arrivalMinutes <= tr.arrivalMinutes
            val practicalDominates =
                kotlin.math.abs(dir.departureMinutes - tr.departureMinutes) <= proximityWindow &&
                    dir.arrivalMinutes <= tr.arrivalMinutes + arrTolerance
            strictDominates || practicalDominates
        }
    }

    /**
     * Finds all direct journeys and clean, non-redundant, boarding-day-exact 1-transfer connections.
     */
    fun findJourneys(
        fromId: String,
        toId: String,
        dayFilter: DayFilter,
        includeTransfers: Boolean
    ): List<JourneyOption> {
        if (fromId == toId) return emptyList()
        val filterDays = allowedDaysForFilter(dayFilter)

        // Check ALL trains (shifted boarding days may move a Friday origin train to Saturday, etc.)
        val allDirects = SntfScheduleData.allTrains
            .mapNotNull { train -> buildDirectLeg(train, fromId, toId) }
        val directs = allDirects
            .filter { leg -> leg.effectiveDays.any { it in filterDays } }
            .sortedWith(compareBy<JourneyOption.Direct> { it.departureMinutes }.thenBy { it.totalDurationMinutes })

        if (!includeTransfers) {
            return directs
        }

        val directTrainIds = allDirects.map { it.train.id }.toSet()

        // Step 1: Index normalized candidate legs departing from origin and arriving at destination by hub
        val firstLegsByHub = mutableMapOf<String, MutableList<JourneyOption.Direct>>()
        for (ref in stopsByStation[fromId].orEmpty()) {
            val train = ref.train
            if (train.id in directTrainIds) continue
            for (i in (ref.stopIndex + 1) until train.stops.size) {
                val hubId = train.stops[i].stationId
                if (hubId == toId) continue
                val leg1 = buildDirectLeg(train, ref.stopIndex, i)
                if (leg1.effectiveDays.none { it in filterDays }) continue
                firstLegsByHub.getOrPut(hubId) { mutableListOf() }.add(leg1)
            }
        }

        val secondLegsByHub = mutableMapOf<String, MutableList<JourneyOption.Direct>>()
        for (ref in stopsByStation[toId].orEmpty()) {
            val train = ref.train
            if (train.id in directTrainIds) continue
            for (i in 0 until ref.stopIndex) {
                val hubId = train.stops[i].stationId
                if (hubId == fromId || hubId !in firstLegsByHub) continue
                val leg2 = buildDirectLeg(train, i, ref.stopIndex)
                secondLegsByHub.getOrPut(hubId) { mutableListOf() }.add(leg2)
            }
        }

        // Step 2: Build valid non-backtracking transfers, keeping best hub per (train1, train2)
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
                        isLeg2Long -> FEEDER_TO_LONG_MIN_WAIT to FEEDER_TO_LONG_MAX_WAIT
                        else -> SUBURBAN_MIN_WAIT to SUBURBAN_MAX_WAIT
                    }

                    val match = computeBestWait(leg1, leg2, minWait, maxWait) ?: continue
                    val validDays = validDepartureDaysForTransfer(leg1, leg2, match.leg2BoardingDayShift)
                    if (validDays.none { it in filterDays }) continue

                    val candidate = JourneyOption.WithTransfer(
                        firstLeg = leg1,
                        secondLeg = leg2,
                        transferStationId = hubId,
                        waitMinutes = match.waitMinutes,
                        effectiveDays = validDays
                    )

                    val pairKey = leg1.train.id to leg2.train.id
                    val existing = bestByTrainPair[pairKey]
                    if (existing == null || hubPreferenceScore(candidate) < hubPreferenceScore(existing)) {
                        bestByTrainPair[pairKey] = candidate
                    }
                }
            }
        }

        val rawTransfers = bestByTrainPair.values.toList()
        if (rawTransfers.isEmpty()) {
            return directs
        }

        // Step 3: Exact per-day Pareto dominance, direct-first suppression, and leg2 dedup
        val optimalDaysByKey = mutableMapOf<String, MutableSet<Int>>()
        val transferByKey = rawTransfers.associateBy { it.key }

        for (day in orderedDaysSatToFri) {
            if (day !in filterDays) continue
            val directsOnDay = directs.filter { day in it.effectiveDays }
            val candidatesOnDay = rawTransfers.filter {
                day in it.effectiveDays && !isOvershadowedByDirectOnDay(it, directsOnDay)
            }
            if (candidatesOnDay.isEmpty()) continue

            val paretoOnDay = candidatesOnDay.filter { a ->
                candidatesOnDay.none { b ->
                    if (a === b) return@none false
                    val bStartsNoEarlier = b.departureMinutes >= a.departureMinutes
                    val bArrivesNoLater = b.arrivalMinutes <= a.arrivalMinutes
                    if (!bStartsNoEarlier || !bArrivesNoLater) return@none false

                    val strictlyBetterTime =
                        b.departureMinutes > a.departureMinutes || b.arrivalMinutes < a.arrivalMinutes
                    if (strictlyBetterTime) {
                        true
                    } else {
                        val scoreA = hubPreferenceScore(a)
                        val scoreB = hubPreferenceScore(b)
                        scoreB < scoreA || (scoreB == scoreA && b.key < a.key)
                    }
                }
            }

            // Anti-spam per connecting leg2 on this day: keep only the latest-departing feeder
            val dedupedOnDay = paretoOnDay.filter { option ->
                paretoOnDay.none { other ->
                    other !== option &&
                        other.secondLeg.train.id == option.secondLeg.train.id &&
                        other.departureMinutes > option.departureMinutes &&
                        other.waitMinutes >= 4
                }
            }

            for (tr in dedupedOnDay) {
                optimalDaysByKey.getOrPut(tr.key) { mutableSetOf() }.add(day)
            }
        }

        // Step 4: Reconstruct each surviving transfer with its EXACT optimal boarding days & label
        val cleanTransfers = optimalDaysByKey.entries
            .mapNotNull { (key, days) ->
                val base = transferByKey[key] ?: return@mapNotNull null
                val (rule, labelFr, labelAr) = computeLabels(days)
                base.copy(
                    effectiveDays = days,
                    computedRule = rule,
                    customDaysLabelFr = labelFr,
                    customDaysLabelAr = labelAr
                )
            }
            .sortedWith(
                compareBy<JourneyOption.WithTransfer> { it.departureMinutes }
                    .thenBy { it.totalDurationMinutes }
            )

        return directs + cleanTransfers
    }
}
