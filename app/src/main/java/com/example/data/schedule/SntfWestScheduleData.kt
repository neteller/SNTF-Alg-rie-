package com.example.data.schedule

import com.example.data.model.OperatingRule
import com.example.data.model.TrainService
import com.example.data.model.TrainStop

/**
 * Official SNTF timetables (19 septembre 2026) for:
 * - PDF 03: Alger -> El Affroun
 * - PDF 04: El Affroun -> Alger
 * - PDF 05: Agha -> Zéralda
 * - PDF 06: Zéralda -> Agha
 * - PDF 07: Agha <-> Aéroport Houari Boumediene
 * - PDF 08: El Affroun <-> Thénia
 * - PDF 09: Thénia <-> Zéralda
 */
internal object SntfWestScheduleData {

    private fun t(hhmm: String): Int {
        val p = hhmm.split(":")
        return p[0].toInt() * 60 + p[1].toInt()
    }

    private fun buildService(
        id: String,
        number: String,
        rule: OperatingRule,
        lineId: String,
        originLabel: String,
        destinationLabel: String,
        stationIds: List<String>,
        times: List<String>,
        noteFr: String? = null
    ): TrainService {
        require(stationIds.size == times.size) {
            "Station/time mismatch for $id: ${stationIds.size} vs ${times.size}"
        }
        return TrainService(
            id = id,
            number = number,
            rule = rule,
            lineId = lineId,
            originLabel = originLabel,
            destinationLabel = destinationLabel,
            stops = stationIds.zip(times) { st, time -> TrainStop(st, t(time)) },
            noteFr = noteFr
        )
    }

    private val algerToAffroun = listOf(
        "alger", "agha", "ateliers", "hussein_dey", "caroubier", "el_harrach",
        "gue_de_constantine", "ain_naadja", "baba_ali", "birtouta",
        "boufarik", "beni_mered", "blida", "chiffa", "mouzaia", "el_affroun"
    )
    private val affrounToAlger = algerToAffroun.reversed()

    private val aghaToZeralda = listOf(
        "agha", "ateliers", "hussein_dey", "caroubier", "el_harrach",
        "gue_de_constantine", "ain_naadja", "baba_ali", "birtouta",
        "tessala_el_merdja", "sidi_abdellah", "sidi_abdellah_univ", "zeralda"
    )
    private val zeraldaToAgha = aghaToZeralda.reversed()

    private val aghaToAirport = listOf("agha", "el_harrach", "bab_ezzouar", "aeroport")
    private val airportToAgha = aghaToAirport.reversed()

    private val theniaToAffrounFull = listOf(
        "thenia", "tidjelabine", "boumerdes", "corso", "boudouaou",
        "reghaia", "reghaia_ind", "rouiba_ind", "rouiba", "dar_el_beida",
        "bab_ezzouar", "oued_smar", "gue_de_constantine", "ain_naadja",
        "baba_ali", "birtouta", "boufarik", "beni_mered", "blida",
        "chiffa", "mouzaia", "el_affroun"
    )
    private val reghaiaToAffroun = theniaToAffrounFull.drop(5)
    private val affrounToTheniaFull = theniaToAffrounFull.reversed()
    private val affrounToReghaia = affrounToTheniaFull.dropLast(5)

    private val zeraldaToTheniaFull = listOf(
        "zeralda", "sidi_abdellah_univ", "sidi_abdellah", "tessala_el_merdja",
        "birtouta", "baba_ali", "ain_naadja", "gue_de_constantine",
        "oued_smar", "bab_ezzouar", "dar_el_beida", "rouiba",
        "rouiba_ind", "reghaia_ind", "reghaia", "boudouaou",
        "corso", "boumerdes", "tidjelabine", "thenia"
    )
    private val zeraldaToReghaia = zeraldaToTheniaFull.dropLast(5)
    private val theniaToZeraldaFull = zeraldaToTheniaFull.reversed()
    private val reghaiaToZeralda = theniaToZeraldaFull.drop(5)

    val allWestAndAirportTrains: List<TrainService> = listOf(
        // ============================================================
        // PDF 03: ALGER -> EL AFFROUN (18 services)
        // ============================================================
        buildService("t1025", "1025", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("5:35", "5:38", "5:41", "5:45", "5:48", "5:51", "5:56", "5:59", "6:03", "6:08", "6:16", "6:22", "6:28", "6:35", "6:39", "6:44")),
        buildService("t1027", "1027", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("6:20", "6:23", "6:27", "6:31", "6:34", "6:37", "6:42", "6:45", "6:49", "6:54", "7:02", "7:08", "7:14", "7:21", "7:25", "7:30")),
        buildService("t1029", "1029", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("7:10", "7:13", "7:17", "7:21", "7:24", "7:27", "7:32", "7:35", "7:39", "7:44", "7:52", "7:58", "8:04", "8:11", "8:15", "8:20")),
        buildService("t1031", "1031", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("8:10", "8:13", "8:17", "8:21", "8:24", "8:27", "8:32", "8:35", "8:39", "8:44", "8:52", "8:58", "9:04", "9:11", "9:15", "9:20")),
        buildService("t1035", "1035", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("9:00", "9:03", "9:07", "9:11", "9:14", "9:17", "9:22", "9:25", "9:29", "9:34", "9:42", "9:48", "9:54", "10:01", "10:05", "10:10")),
        buildService("t1037", "1037", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("10:20", "10:23", "10:27", "10:31", "10:34", "10:37", "10:42", "10:45", "10:49", "10:54", "11:02", "11:08", "11:14", "11:21", "11:25", "11:30")),
        buildService("t1043", "1043", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("11:30", "11:33", "11:34", "11:41", "11:44", "11:47", "11:52", "11:55", "11:59", "12:04", "12:12", "12:18", "12:24", "12:31", "12:35", "12:40")),
        buildService("t1045", "1045", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("12:30", "12:33", "12:34", "12:41", "12:44", "12:47", "12:52", "12:55", "12:59", "13:04", "13:12", "13:18", "13:24", "13:31", "13:35", "13:40")),
        buildService("t1049", "1049", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("13:20", "13:23", "13:27", "13:31", "13:34", "13:37", "13:42", "13:45", "13:49", "13:54", "14:02", "14:08", "14:14", "14:21", "14:25", "14:30")),
        buildService("t1051_w", "1051", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("14:10", "14:13", "14:17", "14:21", "14:24", "14:27", "14:32", "14:35", "14:39", "14:44", "14:52", "14:58", "15:04", "15:11", "15:15", "15:20")),
        buildService("t1051_f", "1051", OperatingRule.FRIDAY_ONLY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("14:30", "14:33", "14:34", "14:41", "14:44", "14:47", "14:52", "14:55", "14:59", "15:04", "15:12", "15:18", "15:24", "15:31", "15:35", "15:40")),
        buildService("t1053", "1053", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("15:10", "15:13", "15:17", "15:21", "15:24", "15:27", "15:32", "15:35", "15:39", "15:44", "15:52", "15:58", "16:04", "16:11", "16:15", "16:20")),
        buildService("t1057", "1057", OperatingRule.DAILY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("16:10", "16:13", "16:17", "16:21", "16:24", "16:27", "16:32", "16:35", "16:39", "16:44", "16:52", "16:58", "17:04", "17:11", "17:15", "17:20")),
        buildService("t1061_w", "1061", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("16:55", "16:58", "17:04", "17:08", "17:11", "17:14", "17:18", "17:21", "17:25", "17:30", "17:38", "17:44", "17:50", "17:56", "18:00", "18:05")),
        buildService("t1061_f", "1061", OperatingRule.FRIDAY_ONLY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("17:10", "17:13", "17:17", "17:21", "17:24", "17:27", "17:32", "17:35", "17:39", "17:44", "17:52", "17:58", "18:04", "18:11", "18:15", "18:20")),
        buildService("t1065_w", "1065", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("18:00", "18:03", "18:07", "18:11", "18:14", "18:17", "18:22", "18:25", "18:29", "18:34", "18:42", "18:48", "18:54", "19:01", "19:05", "19:10")),
        buildService("t1065_f", "1065", OperatingRule.FRIDAY_ONLY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("18:30", "18:33", "18:34", "18:41", "18:44", "18:47", "18:52", "18:55", "18:59", "19:04", "19:12", "19:18", "19:24", "19:31", "19:35", "19:40")),
        buildService("t1067", "1067", OperatingRule.EXCEPT_FRIDAY, "alger_el_affroun", "Alger", "El Affroun", algerToAffroun,
            listOf("18:50", "18:53", "18:57", "19:01", "19:04", "19:07", "19:12", "19:15", "19:19", "19:24", "19:32", "19:38", "19:44", "19:51", "19:55", "20:00")),

        // ============================================================
        // PDF 04: EL AFFROUN -> ALGER (19 services)
        // ============================================================
        buildService("t1022", "1022", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("5:40", "5:44", "5:48", "5:54", "6:01", "6:07", "6:15", "6:20", "6:24", "6:27", "6:31", "6:34", "6:37", "6:41", "6:44", "6:48")),
        buildService("t1024", "1024", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("6:15", "6:19", "6:23", "6:29", "6:35", "6:41", "6:49", "6:54", "6:58", "7:01", "7:05", "7:08", "7:11", "7:15", "7:18", "7:23")),
        buildService("t1028_f", "1028", OperatingRule.FRIDAY_ONLY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("6:45", "6:49", "6:53", "6:59", "7:06", "7:12", "7:20", "7:25", "7:29", "7:32", "7:36", "7:40", "7:43", "7:47", "7:50", "7:56")),
        buildService("t1028_w", "1028", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("7:00", "7:04", "7:08", "7:14", "7:21", "7:27", "7:35", "7:40", "7:44", "7:47", "7:51", "7:54", "7:57", "8:01", "8:04", "8:09")),
        buildService("t1032", "1032", OperatingRule.DAILY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("8:00", "8:04", "8:08", "8:14", "8:21", "8:27", "8:35", "8:40", "8:44", "8:47", "8:51", "8:54", "8:57", "9:01", "9:04", "9:09")),
        buildService("t1034", "1034", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("8:45", "8:49", "8:53", "8:59", "9:06", "9:12", "9:20", "9:25", "9:29", "9:32", "9:36", "9:40", "9:43", "9:47", "9:50", "9:56")),
        buildService("t1036", "1036", OperatingRule.FRIDAY_ONLY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("9:30", "9:34", "9:38", "9:44", "9:50", "9:56", "10:04", "10:09", "10:13", "10:16", "10:20", "10:25", "10:28", "10:32", "10:35", "10:39")),
        buildService("t1038", "1038", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("10:00", "10:04", "10:08", "10:14", "10:21", "10:27", "10:35", "10:40", "10:44", "10:47", "10:51", "10:55", "10:58", "11:02", "11:05", "11:09")),
        buildService("t1040", "1040", OperatingRule.DAILY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("10:45", "10:49", "10:53", "10:59", "11:06", "11:12", "11:20", "11:25", "11:29", "11:32", "11:36", "11:40", "11:43", "11:47", "11:50", "11:55")),
        buildService("t1044", "1044", OperatingRule.DAILY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("12:25", "12:29", "12:33", "12:39", "12:45", "12:51", "12:59", "13:04", "13:08", "13:11", "13:15", "13:18", "13:21", "13:25", "13:28", "13:33")),
        buildService("t1048", "1048", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("13:30", "13:34", "13:38", "13:44", "13:50", "13:56", "14:04", "14:09", "14:13", "14:16", "14:20", "14:23", "14:26", "14:30", "14:33", "14:37")),
        buildService("t1052", "1052", OperatingRule.DAILY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("14:20", "14:24", "14:28", "14:34", "14:41", "14:47", "14:55", "15:00", "15:04", "15:07", "15:11", "15:15", "15:18", "15:22", "15:25", "15:30")),
        buildService("t1054_w", "1054", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("15:00", "15:04", "15:08", "15:14", "15:21", "15:27", "15:35", "15:40", "15:44", "15:47", "15:51", "15:55", "15:58", "16:02", "16:05", "16:10")),
        buildService("t1054_f", "1054", OperatingRule.FRIDAY_ONLY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("15:20", "15:24", "15:28", "15:34", "15:41", "15:47", "15:55", "16:00", "16:04", "16:07", "16:11", "16:15", "16:18", "16:22", "16:25", "16:30")),
        buildService("t1056", "1056", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("15:50", "15:54", "15:58", "16:04", "16:11", "16:17", "16:25", "16:31", "16:35", "16:38", "16:42", "16:46", "16:49", "16:53", "16:56", "17:01")),
        buildService("t1058_f", "1058", OperatingRule.FRIDAY_ONLY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("16:35", "16:39", "16:43", "16:49", "16:55", "17:01", "17:09", "17:14", "17:18", "17:21", "17:25", "17:28", "17:31", "17:35", "17:38", "17:43")),
        buildService("t1058_w", "1058", OperatingRule.EXCEPT_FRIDAY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("16:50", "16:54", "16:58", "17:04", "17:11", "17:17", "17:25", "17:31", "17:35", "17:38", "17:42", "17:46", "17:49", "17:53", "17:56", "18:01")),
        buildService("t1064", "1064", OperatingRule.DAILY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("17:50", "17:54", "17:58", "18:04", "18:10", "18:16", "18:24", "18:29", "18:33", "18:36", "18:40", "18:44", "18:47", "18:51", "18:54", "18:59")),
        buildService("t1066", "1066", OperatingRule.DAILY, "el_affroun_alger", "El Affroun", "Alger", affrounToAlger,
            listOf("18:50", "18:54", "18:58", "19:04", "19:11", "19:17", "19:25", "19:31", "19:35", "19:38", "19:42", "19:46", "19:49", "19:53", "19:56", "20:01")),

        // ============================================================
        // PDF 05: AGHA -> ZÉRALDA (14 services)
        // ============================================================
        buildService("t1501", "1501", OperatingRule.EXCEPT_FRIDAY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("5:30", "5:32", "5:36", "5:39", "5:42", "5:46", "5:49", "5:53", "5:58", "6:06", "6:11", "6:14", "6:18")),
        buildService("tB501", "B501", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("6:20", "6:22", "6:25", "6:28", "6:30", "6:34", "6:37", "6:40", "6:45", "6:53", "6:57", "6:59", "7:03")),
        buildService("t1505", "1505", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("7:30", "7:32", "7:36", "7:39", "7:42", "7:46", "7:49", "7:53", "7:58", "8:06", "8:11", "8:14", "8:18")),
        buildService("t1509", "1509", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("8:40", "8:42", "8:46", "8:49", "8:52", "8:56", "8:59", "9:03", "9:08", "9:16", "9:21", "9:24", "9:28")),
        buildService("t1511", "1511", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("9:20", "9:22", "9:26", "9:29", "9:32", "9:36", "9:39", "9:43", "9:48", "9:56", "10:01", "10:04", "10:08")),
        buildService("t1513", "1513", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("10:15", "10:17", "10:21", "10:24", "10:27", "10:31", "10:34", "10:38", "10:43", "10:51", "10:56", "10:59", "11:03")),
        buildService("t1515", "1515", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("11:35", "11:37", "11:41", "11:44", "11:47", "11:51", "11:54", "11:58", "12:03", "12:11", "12:16", "12:19", "12:23")),
        buildService("t1517", "1517", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("12:20", "12:22", "12:26", "12:29", "12:32", "12:36", "12:39", "12:43", "12:48", "12:56", "13:01", "13:04", "13:08")),
        buildService("t1519", "1519", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("13:10", "13:12", "13:16", "13:19", "13:22", "13:26", "13:29", "13:33", "13:38", "13:46", "13:51", "13:54", "13:58")),
        buildService("t1521", "1521", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("14:20", "14:22", "14:26", "14:29", "14:32", "14:36", "14:39", "14:43", "14:48", "14:56", "15:01", "15:04", "15:08")),
        buildService("t1523", "1523", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("15:20", "15:22", "15:26", "15:29", "15:32", "15:36", "15:39", "15:43", "15:48", "15:56", "16:01", "16:04", "16:08")),
        buildService("t1525", "1525", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("16:25", "16:27", "16:31", "16:34", "16:37", "16:41", "16:44", "16:48", "16:53", "17:01", "17:06", "17:09", "17:13")),
        buildService("t1527", "1527", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("17:30", "17:32", "17:36", "17:39", "17:42", "17:46", "17:49", "17:53", "17:58", "18:06", "18:11", "18:14", "18:18")),
        buildService("t1529", "1529", OperatingRule.DAILY, "agha_zeralda", "Agha", "Zéralda", aghaToZeralda,
            listOf("18:35", "18:37", "18:41", "18:44", "18:47", "18:51", "18:54", "18:58", "19:03", "19:11", "19:16", "19:19", "19:23")),

        // ============================================================
        // PDF 06: ZÉRALDA -> AGHA (14 services)
        // ============================================================
        buildService("t1500", "1500", OperatingRule.EXCEPT_FRIDAY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("6:15", "6:18", "6:21", "6:26", "6:32", "6:37", "6:41", "6:44", "6:48", "6:51", "6:54", "6:57", "7:01")),
        buildService("t1502", "1502", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("6:55", "6:58", "7:01", "7:07", "7:14", "7:19", "7:23", "7:26", "7:30", "7:33", "7:36", "7:39", "7:44")),
        buildService("tB502", "B502", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("7:30", "7:33", "7:36", "7:42", "7:49", "7:54", "7:58", "8:01", "8:05", "8:08", "8:11", "8:15", "8:18")),
        buildService("t1504", "1504", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("8:35", "8:38", "8:41", "8:47", "8:54", "8:59", "9:03", "9:06", "9:10", "9:13", "9:16", "9:20", "9:23")),
        buildService("t1508", "1508", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("10:00", "10:03", "10:06", "10:12", "10:19", "10:24", "10:28", "10:31", "10:35", "10:38", "10:41", "10:45", "10:48")),
        buildService("t1510", "1510", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("10:45", "10:48", "10:51", "10:57", "11:04", "11:09", "11:13", "11:16", "11:20", "11:24", "11:27", "11:31", "11:34")),
        buildService("t1512", "1512", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("11:30", "11:33", "11:36", "11:42", "11:49", "11:54", "11:58", "12:01", "12:05", "12:08", "12:11", "12:15", "12:18")),
        buildService("t1514", "1514", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("12:55", "12:58", "13:01", "13:07", "13:14", "13:19", "13:23", "13:26", "13:30", "13:33", "13:36", "13:40", "13:43")),
        buildService("t1516", "1516", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("14:00", "14:03", "14:06", "14:12", "14:19", "14:24", "14:28", "14:31", "14:35", "14:38", "14:41", "14:45", "14:48")),
        buildService("t1518", "1518", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("14:45", "14:48", "14:51", "14:57", "15:04", "15:09", "15:13", "15:16", "15:20", "15:23", "15:26", "15:30", "15:33")),
        buildService("t1520", "1520", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("16:00", "16:03", "16:06", "16:12", "16:19", "16:24", "16:28", "16:31", "16:35", "16:38", "16:41", "16:45", "16:48")),
        buildService("t1522", "1522", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("16:50", "16:53", "16:56", "17:02", "17:09", "17:14", "17:18", "17:21", "17:25", "17:28", "17:31", "17:35", "17:38")),
        buildService("t1524", "1524", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("17:35", "17:38", "17:41", "17:47", "17:54", "17:59", "18:03", "18:06", "18:10", "18:13", "18:16", "18:20", "18:23")),
        buildService("t1526", "1526", OperatingRule.DAILY, "zeralda_agha", "Zéralda", "Agha", zeraldaToAgha,
            listOf("18:50", "18:53", "18:56", "19:02", "19:09", "19:14", "19:18", "19:21", "19:25", "19:28", "19:31", "19:35", "19:38")),

        // ============================================================
        // PDF 07: AGHA -> AÉROPORT HOUARI BOUMEDIENE (14 daily)
        // ============================================================
        buildService("tB609", "B609", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("4:40", "4:49", "4:56", "5:00")),
        buildService("tB611", "B611", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("6:00", "6:09", "6:16", "6:20")),
        buildService("tB613", "B613", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("7:20", "7:29", "7:36", "7:40")),
        buildService("tB615", "B615", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("8:35", "8:44", "8:51", "8:55")),
        buildService("tB617", "B617", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("9:55", "10:04", "10:11", "10:15")),
        buildService("tB619", "B619", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("11:20", "11:29", "11:36", "11:40")),
        buildService("tB621", "B621", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("12:40", "12:49", "12:56", "13:00")),
        buildService("tB623", "B623", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("14:00", "14:09", "14:16", "14:20")),
        buildService("tB625", "B625", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("15:25", "15:34", "15:41", "15:45")),
        buildService("tB627", "B627", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("16:45", "16:54", "17:01", "17:05")),
        buildService("tB629", "B629", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("18:10", "18:19", "18:26", "18:30")),
        buildService("tB631", "B631", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("19:30", "19:39", "19:46", "19:50")),
        buildService("tB633", "B633", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("20:40", "20:49", "20:56", "21:00")),
        buildService("tB635", "B635", OperatingRule.DAILY, "agha_aeroport", "Agha", "Aéroport", aghaToAirport, listOf("21:50", "21:59", "22:06", "22:10")),

        // ============================================================
        // PDF 07: AÉROPORT HOUARI BOUMEDIENE -> AGHA (14 daily)
        // ============================================================
        buildService("tB610", "B610", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("5:20", "5:24", "5:31", "5:40")),
        buildService("tB612", "B612", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("6:35", "6:39", "6:46", "6:55")),
        buildService("tB614", "B614", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("8:05", "8:09", "8:16", "8:25")),
        buildService("tB616", "B616", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("9:15", "9:19", "9:26", "9:35")),
        buildService("tB618", "B618", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("10:30", "10:34", "10:41", "10:50")),
        buildService("tB620", "B620", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("12:00", "12:04", "12:11", "12:20")),
        buildService("tB622", "B622", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("13:20", "13:24", "13:31", "13:40")),
        buildService("tB624", "B624", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("14:45", "14:49", "14:56", "15:05")),
        buildService("tB626", "B626", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("16:10", "16:14", "16:21", "16:30")),
        buildService("tB628", "B628", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("17:25", "17:29", "17:36", "17:45")),
        buildService("tB630", "B630", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("18:55", "18:59", "19:06", "19:15")),
        buildService("tB632", "B632", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("20:05", "20:09", "20:16", "20:25")),
        buildService("tB634", "B634", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("21:15", "21:19", "21:26", "21:35")),
        buildService("tB636", "B636", OperatingRule.DAILY, "aeroport_agha", "Aéroport", "Agha", airportToAgha, listOf("22:25", "22:29", "22:36", "22:45")),

        // ============================================================
        // PDF 08: THÉNIA <-> EL AFFROUN (transversal, all daily)
        // ============================================================
        buildService("tB124_125", "B124/125", OperatingRule.DAILY, "thenia_el_affroun", "Thénia", "El Affroun", theniaToAffrounFull,
            listOf("8:15", "8:19", "8:23", "8:27", "8:30", "8:36", "8:38", "8:39", "8:41", "8:47", "8:50", "8:53", "9:04", "9:07", "9:11", "9:16", "9:24", "9:30", "9:36", "9:42", "9:46", "9:52"),
            noteFr = "Ligne transversale Thénia → El Affroun"),
        buildService("tB126_127", "B126/127", OperatingRule.DAILY, "thenia_el_affroun", "Réghaia", "El Affroun", reghaiaToAffroun,
            listOf("12:10", "12:11", "12:13", "12:14", "12:20", "12:23", "12:26", "12:37", "12:41", "12:45", "12:50", "12:58", "13:04", "13:09", "13:15", "13:19", "13:25"),
            noteFr = "Départ de Réghaia"),
        buildService("tB128_129", "B128/129", OperatingRule.DAILY, "thenia_el_affroun", "Thénia", "El Affroun", theniaToAffrounFull,
            listOf("16:10", "16:14", "16:18", "16:22", "16:26", "16:32", "16:34", "16:35", "16:37", "16:43", "16:46", "16:48", "16:57", "17:01", "17:05", "17:10", "17:18", "17:24", "17:30", "17:35", "17:39", "17:45"),
            noteFr = "Ligne transversale Thénia → El Affroun"),
        buildService("tB152_153", "B152/153", OperatingRule.DAILY, "el_affroun_thenia", "El Affroun", "Thénia", affrounToTheniaFull,
            listOf("6:00", "6:04", "6:08", "6:14", "6:19", "6:27", "6:37", "6:44", "6:47", "6:50", "7:00", "7:03", "7:06", "7:12", "7:15", "7:16", "7:18", "7:24", "7:28", "7:32", "7:36", "7:41"),
            noteFr = "Ligne transversale El Affroun → Thénia"),
        buildService("tB154_155", "B154/155", OperatingRule.DAILY, "el_affroun_thenia", "El Affroun", "Réghaia", affrounToReghaia,
            listOf("10:25", "10:29", "10:33", "10:39", "10:45", "10:51", "10:59", "11:04", "11:08", "11:11", "11:22", "11:26", "11:32", "11:34", "11:36", "11:37", "11:40"),
            noteFr = "Terminus Réghaia"),
        buildService("tB156_157", "B156/157", OperatingRule.DAILY, "el_affroun_thenia", "El Affroun", "Thénia", affrounToTheniaFull,
            listOf("14:00", "14:04", "14:08", "14:14", "14:20", "14:26", "14:34", "14:38", "14:41", "14:43", "14:51", "14:54", "14:56", "15:01", "15:03", "15:04", "15:06", "15:11", "15:14", "15:18", "15:22", "15:34"),
            noteFr = "Ligne transversale El Affroun → Thénia"),

        // ============================================================
        // PDF 09: THÉNIA <-> ZÉRALDA (transversal, all daily)
        // ============================================================
        buildService("tB506_101", "B506/101", OperatingRule.DAILY, "zeralda_thenia", "Zéralda", "Thénia", zeraldaToTheniaFull,
            listOf("6:35", "6:38", "6:41", "6:47", "6:54", "6:59", "7:03", "7:06", "7:18", "7:21", "7:25", "7:28", "7:30", "7:31", "7:33", "7:39", "7:44", "7:48", "7:53", "8:00"),
            noteFr = "Ligne transversale Zéralda → Thénia"),
        buildService("tB508_103", "B508/103", OperatingRule.DAILY, "zeralda_thenia", "Zéralda", "Thénia", zeraldaToTheniaFull,
            listOf("12:05", "12:08", "12:11", "12:17", "12:25", "12:30", "12:35", "12:38", "12:49", "12:52", "12:55", "13:01", "13:03", "13:04", "13:07", "13:13", "13:18", "13:22", "13:26", "13:32"),
            noteFr = "Ligne transversale Zéralda → Thénia"),
        buildService("tB510_B105", "B510/B105", OperatingRule.DAILY, "zeralda_thenia", "Zéralda", "Réghaia", zeraldaToReghaia,
            listOf("16:30", "16:33", "16:36", "16:42", "16:49", "16:54", "16:58", "17:01", "17:12", "17:16", "17:19", "17:25", "17:28", "17:29", "17:30"),
            noteFr = "Terminus Réghaia"),
        buildService("tB100_505", "B100/505", OperatingRule.DAILY, "thenia_zeralda", "Thénia", "Zéralda", theniaToZeraldaFull,
            listOf("9:10", "9:15", "9:20", "9:23", "9:27", "9:32", "9:35", "9:36", "9:42", "9:46", "9:49", "9:52", "10:02", "10:06", "10:10", "10:14", "10:22", "10:27", "10:30", "10:33"),
            noteFr = "Ligne transversale Thénia → Zéralda"),
        buildService("tB102_507", "B102/507", OperatingRule.DAILY, "thenia_zeralda", "Thénia", "Zéralda", theniaToZeraldaFull,
            listOf("14:20", "14:25", "14:30", "14:35", "14:40", "14:44", "14:47", "14:48", "14:50", "14:54", "14:57", "15:01", "15:10", "15:14", "15:18", "15:23", "15:31", "15:36", "15:39", "15:43"),
            noteFr = "Ligne transversale Thénia → Zéralda"),
        buildService("tB104_509", "B104/509", OperatingRule.DAILY, "thenia_zeralda", "Réghaia", "Zéralda", reghaiaToZeralda,
            listOf("18:00", "18:01", "18:02", "18:05", "18:11", "18:14", "18:17", "18:27", "18:31", "18:35", "18:39", "18:47", "18:50", "18:52", "18:56"),
            noteFr = "Départ de Réghaia")
    )
}
