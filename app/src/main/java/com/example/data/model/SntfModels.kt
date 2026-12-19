package com.example.data.model

import androidx.compose.runtime.Immutable
import java.util.Locale

enum class AppLanguage(val code: String, val shortLabel: String) {
    FRENCH("fr", "FR"),
    ENGLISH("en", "EN"),
    ARABIC("ar", "AR");

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase(Locale.ROOT)) {
            "en" -> ENGLISH
            "ar" -> ARABIC
            else -> FRENCH
        }
    }
}

private val operatingDaysEnMap: Map<String, String> = mapOf(
    "Sam • Lun • Mer" to "Sat • Mon • Wed",
    "Dim • Mar • Jeu" to "Sun • Tue • Thu",
    "Lun • Mer • Ven" to "Mon • Wed • Fri"
)

enum class OperatingRule(
    val code: String,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    DAILY("[*]", "Tous les jours", "Daily", "يسير كل يوم"),
    EXCEPT_FRIDAY("[1]", "Hors vendredi", "Excl. Friday", "لا يسير أيام الجمعة"),
    FRIDAY_ONLY("[2]", "Vendredi seul.", "Friday only", "يسير أيام الجمعة فقط");

    fun displayLabel(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }

    fun displayLabel(isArabic: Boolean): String =
        displayLabel(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

    fun runsOn(filter: DayFilter): Boolean = when (filter) {
        DayFilter.ALL -> true
        DayFilter.WEEKDAYS -> this == DAILY || this == EXCEPT_FRIDAY
        DayFilter.FRIDAY -> this == DAILY || this == FRIDAY_ONLY
    }
}

enum class DayFilter(
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    ALL("Tous", "All", "الكل"),
    WEEKDAYS("Sam – Jeu", "Sat – Thu", "السبت – الخميس"),
    FRIDAY("Vendredi", "Friday", "الجمعة");

    fun displayLabel(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }
}

enum class RouteBranch {
    CENTRAL,
    ALGER_THENIA,
    HUB,
    THENIA_OUED_AISSI,
    WEST_TRUNK,
    EL_AFFROUN,
    ZERALDA,
    AIRPORT,
    GRANDES_LIGNES_EST,
    GRANDES_LIGNES_ORAN
}

enum class LineGroup(
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    EAST("Thénia & Tizi-Ouzou", "Thénia & Tizi-Ouzou", "الثنية وتيزي وزو"),
    WEST("Banlieue Ouest", "Western Suburbs", "الضاحية الغربية"),
    AIRPORT("Navette Aéroport", "Airport Shuttle", "قطار المطار"),
    TRANSVERSAL("Lignes transversales", "Cross-City Lines", "الخطوط العابرة"),
    LONG_DISTANCE("Grandes lignes", "Long-Distance Lines", "الخطوط الكبرى");

    fun displayLabel(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }

    fun displayLabel(isArabic: Boolean): String =
        displayLabel(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)
}

@Immutable
data class Station(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val shortCode: String,
    val branch: RouteBranch,
    val orderIndex: Int,
    val nameEn: String = nameFr
) {
    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> nameFr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.ARABIC -> nameAr
    }

    fun displayName(isArabic: Boolean): String =
        displayName(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)
}

@Immutable
data class TrainStop(
    val stationId: String,
    val minutes: Int,
    val arrivalMinutes: Int = minutes
)

@Immutable
data class TrainService(
    val id: String,
    val number: String,
    val rule: OperatingRule,
    val lineId: String,
    val originLabel: String,
    val destinationLabel: String,
    val stops: List<TrainStop>,
    val noteFr: String? = null,
    val operatingDaysLabelFr: String? = null,
    val operatingDaysLabelAr: String? = null,
    val operatingDays: Set<Int>? = null
) {
    val operatingDaysLabelEn: String?
        get() = operatingDaysLabelFr?.let { operatingDaysEnMap[it] ?: it }

    fun displayRuleLabel(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> operatingDaysLabelFr
        AppLanguage.ENGLISH -> operatingDaysLabelEn
        AppLanguage.ARABIC -> operatingDaysLabelAr
    } ?: rule.displayLabel(language)

    fun displayRuleLabel(isArabic: Boolean): String =
        displayRuleLabel(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

    fun runsOnDayOfWeek(dayOfWeek: Int, todayFilter: DayFilter): Boolean =
        if (operatingDays != null) dayOfWeek in operatingDays else rule.runsOn(todayFilter)

    fun effectiveDaysOfWeek(): Set<Int> = operatingDays ?: when (rule) {
        OperatingRule.DAILY -> ALL_DAYS_OF_WEEK
        OperatingRule.EXCEPT_FRIDAY -> WEEKDAYS_SAT_TO_THU
        OperatingRule.FRIDAY_ONLY -> FRIDAY_ONLY_SET
    }

    companion object {
        val ALL_DAYS_OF_WEEK: Set<Int> = setOf(
            java.util.Calendar.SATURDAY,
            java.util.Calendar.SUNDAY,
            java.util.Calendar.MONDAY,
            java.util.Calendar.TUESDAY,
            java.util.Calendar.WEDNESDAY,
            java.util.Calendar.THURSDAY,
            java.util.Calendar.FRIDAY
        )
        val WEEKDAYS_SAT_TO_THU: Set<Int> = ALL_DAYS_OF_WEEK - java.util.Calendar.FRIDAY
        val FRIDAY_ONLY_SET: Set<Int> = setOf(java.util.Calendar.FRIDAY)
    }
}

@Immutable
data class TransitLine(
    val id: String,
    val titleFr: String,
    val titleAr: String,
    val subtitleFr: String,
    val subtitleAr: String = subtitleFr,
    val originStationId: String,
    val destinationStationId: String,
    val reverseLineId: String,
    val isEastbound: Boolean,
    val isKabylieBranch: Boolean,
    val group: LineGroup = LineGroup.EAST,
    val titleEn: String = titleFr,
    val subtitleEn: String = subtitleFr
) {
    fun displayTitle(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.ARABIC -> titleAr
    }

    fun displaySubtitle(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> subtitleFr
        AppLanguage.ENGLISH -> subtitleEn
        AppLanguage.ARABIC -> subtitleAr
    }

    fun displayTitle(isArabic: Boolean): String =
        displayTitle(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

    fun displaySubtitle(isArabic: Boolean): String =
        displaySubtitle(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)
}

@Immutable
sealed interface JourneyOption {
    val key: String
    val departureMinutes: Int
    val arrivalMinutes: Int
    val totalDurationMinutes: Int
    val primaryRule: OperatingRule
    val customDaysLabelFr: String?
    val customDaysLabelAr: String?
    val effectiveDays: Set<Int>

    val customDaysLabelEn: String?
        get() = customDaysLabelFr?.let { operatingDaysEnMap[it] ?: it }

    fun displayCustomDaysLabel(language: AppLanguage): String? = when (language) {
        AppLanguage.FRENCH -> customDaysLabelFr
        AppLanguage.ENGLISH -> customDaysLabelEn
        AppLanguage.ARABIC -> customDaysLabelAr
    }

    fun displayRuleLabel(language: AppLanguage): String =
        displayCustomDaysLabel(language) ?: primaryRule.displayLabel(language)

    fun displayRuleLabel(isArabic: Boolean): String =
        displayRuleLabel(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

    fun runsOnDayOfWeek(dayOfWeek: Int, todayFilter: DayFilter): Boolean =
        dayOfWeek in effectiveDays && primaryRule.runsOn(todayFilter)

    @Immutable
    data class Direct(
        val train: TrainService,
        val fromStop: TrainStop,
        val toStop: TrainStop,
        val segmentStops: List<TrainStop>,
        val computedRule: OperatingRule? = null,
        override val customDaysLabelFr: String? = train.operatingDaysLabelFr,
        override val customDaysLabelAr: String? = train.operatingDaysLabelAr,
        override val effectiveDays: Set<Int> = train.effectiveDaysOfWeek()
    ) : JourneyOption {
        override val key: String = "d_${train.id}_${fromStop.stationId}_${toStop.stationId}"
        override val departureMinutes: Int = fromStop.minutes
        override val arrivalMinutes: Int = toStop.arrivalMinutes
        override val totalDurationMinutes: Int = arrivalMinutes - departureMinutes
        override val primaryRule: OperatingRule = computedRule ?: train.rule
    }

    @Immutable
    data class WithTransfer(
        val firstLeg: Direct,
        val secondLeg: Direct,
        val transferStationId: String,
        val waitMinutes: Int,
        override val effectiveDays: Set<Int> = firstLeg.effectiveDays.intersect(secondLeg.effectiveDays),
        val computedRule: OperatingRule? = null,
        override val customDaysLabelFr: String? = firstLeg.train.operatingDaysLabelFr ?: secondLeg.train.operatingDaysLabelFr,
        override val customDaysLabelAr: String? = firstLeg.train.operatingDaysLabelAr ?: secondLeg.train.operatingDaysLabelAr,
        val adjustedArrivalMinutes: Int = firstLeg.departureMinutes +
            (firstLeg.totalDurationMinutes + waitMinutes + secondLeg.totalDurationMinutes)
    ) : JourneyOption {
        override val key: String = "t_${firstLeg.train.id}_${secondLeg.train.id}_$transferStationId"
        override val departureMinutes: Int = firstLeg.departureMinutes
        override val arrivalMinutes: Int = adjustedArrivalMinutes
        override val totalDurationMinutes: Int = arrivalMinutes - departureMinutes
        val isTightConnection: Boolean = waitMinutes in 1..7
        val hubArrivalMinutes: Int = firstLeg.arrivalMinutes
        val hubDepartureMinutes: Int = secondLeg.departureMinutes
        override val primaryRule: OperatingRule = computedRule ?: when {
            effectiveDays == TrainService.FRIDAY_ONLY_SET -> OperatingRule.FRIDAY_ONLY
            java.util.Calendar.FRIDAY !in effectiveDays -> OperatingRule.EXCEPT_FRIDAY
            else -> OperatingRule.DAILY
        }
    }
}

@Immutable
data class RouteSuggestion(
    val fromId: String,
    val toId: String,
    val tagFr: String,
    val tagAr: String = tagFr,
    val tagEn: String = tagFr
) {
    fun displayTag(language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> tagFr
        AppLanguage.ENGLISH -> tagEn
        AppLanguage.ARABIC -> tagAr
    }

    fun displayTag(isArabic: Boolean): String =
        displayTag(if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)
}

fun formatMinutes(totalMinutes: Int): String {
    val h = (totalMinutes / 60) % 24
    val m = totalMinutes % 60
    return String.format(Locale.ROOT, "%02d:%02d", h, m)
}

fun formatDuration(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "${h}h"
        else -> String.format(Locale.ROOT, "%dh %02d", h, m)
    }
}

fun formatCountdown(minutesUntil: Int): String = when {
    minutesUntil < 0 -> "Parti"
    minutesUntil == 0 -> "Maintenant"
    minutesUntil < 60 -> "Dans $minutesUntil min"
    else -> {
        val h = minutesUntil / 60
        val m = minutesUntil % 60
        if (m == 0) "Dans ${h}h" else "Dans ${h}h${String.format(Locale.ROOT, "%02d", m)}"
    }
}
