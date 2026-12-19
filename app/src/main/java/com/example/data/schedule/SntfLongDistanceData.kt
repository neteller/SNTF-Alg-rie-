package com.example.data.schedule

import com.example.data.model.OperatingRule
import com.example.data.model.RouteBranch
import com.example.data.model.Station
import com.example.data.model.TrainService
import com.example.data.model.TrainStop
import java.util.Calendar

/**
 * Official SNTF Grandes Lignes timetables (Touggourt, Batna, Oran, Annaba, Béjaïa, Béchar, Tébessa).
 * Times wrapped past midnight are stored as +1440 minutes to preserve accurate durations
 * and stop ordering while formatMinutes() displays HH:mm cleanly.
 */
object SntfLongDistanceData {

    private fun t(hhmm: String, nextDay: Boolean = false): Int {
        val parts = hhmm.split(":")
        val base = parts[0].toInt() * 60 + parts[1].toInt()
        return if (nextDay) base + 24 * 60 else base
    }

    private fun s(stationId: String, hhmm: String, nextDay: Boolean = false): TrainStop =
        TrainStop(stationId = stationId, minutes = t(hhmm, nextDay))

    val longDistanceStations: List<Station> = listOf(
        // Grandes Lignes Est / Sud (Bouira -> Annaba / Batna / Touggourt)
        Station("bouira", "Bouira", "البويرة", "BUI", RouteBranch.GRANDES_LIGNES_EST, 100),
        Station("beni_mansour", "Beni Mansour", "بني منصور", "BNM", RouteBranch.GRANDES_LIGNES_EST, 101),
        Station("mansourah", "Mansourah", "المنصورة", "MNS", RouteBranch.GRANDES_LIGNES_EST, 102),
        Station("bordj_bou_arreridj", "Bordj Bou Arréridj", "برج بوعريريج", "BBA", RouteBranch.GRANDES_LIGNES_EST, 103),
        Station("setif", "Sétif", "سطيف", "STF", RouteBranch.GRANDES_LIGNES_EST, 104),
        Station("el_eulma", "El Eulma", "العلمة", "ELM", RouteBranch.GRANDES_LIGNES_EST, 105),
        Station("tadjenanet", "Tadjenanet", "تاجنانت", "TDN", RouteBranch.GRANDES_LIGNES_EST, 106),
        Station("telerghma", "Telerghma", "تلاغمة", "TLG", RouteBranch.GRANDES_LIGNES_EST, 107),
        Station("el_gourzi", "El Gourzi", "القرزي", "GRZ", RouteBranch.GRANDES_LIGNES_EST, 108),
        Station("el_khroub", "El Khroub", "الخروب", "KHR", RouteBranch.GRANDES_LIGNES_EST, 109),
        Station("constantine", "Constantine", "قسنطينة", "CZL", RouteBranch.GRANDES_LIGNES_EST, 110),
        Station("el_harrouch", "El Harrouch", "الحروش", "HRC", RouteBranch.GRANDES_LIGNES_EST, 111),
        Station("ramdane_djamel", "Ramdane Djamel", "رمضان جمال", "RDJ", RouteBranch.GRANDES_LIGNES_EST, 112),
        Station("azzaba", "Azzaba", "عزابة", "AZB", RouteBranch.GRANDES_LIGNES_EST, 113),
        Station("annaba", "Annaba", "عنابة", "AAE", RouteBranch.GRANDES_LIGNES_EST, 114),
        Station("msila", "M'Sila", "المسيلة", "MSL", RouteBranch.GRANDES_LIGNES_EST, 115),
        Station("berhoum", "Berhoum", "برهوم", "BRH", RouteBranch.GRANDES_LIGNES_EST, 116),
        Station("barika", "Barika", "بريكة", "BRK", RouteBranch.GRANDES_LIGNES_EST, 117),
        Station("seggana", "Seggana", "سقانة", "SGN", RouteBranch.GRANDES_LIGNES_EST, 118),
        Station("ain_touta", "Aïn Touta", "عين توتة", "ATT", RouteBranch.GRANDES_LIGNES_EST, 119),
        Station("batna", "Batna", "باتنة", "BTN", RouteBranch.GRANDES_LIGNES_EST, 120),
        Station("el_kantara", "El Kantara", "القنطرة", "KNT", RouteBranch.GRANDES_LIGNES_EST, 121),
        Station("el_outaya", "El Outaya", "لوطاية", "OTY", RouteBranch.GRANDES_LIGNES_EST, 122),
        Station("biskra", "Biskra", "بسكرة", "BSK", RouteBranch.GRANDES_LIGNES_EST, 123),
        Station("el_meghaier", "El Meghaier", "المغير", "MGH", RouteBranch.GRANDES_LIGNES_EST, 124),
        Station("djamaa", "Djamaa", "جامعة", "DJM", RouteBranch.GRANDES_LIGNES_EST, 125),
        Station("touggourt", "Touggourt", "تقرت", "TGG", RouteBranch.GRANDES_LIGNES_EST, 126),

        // Grandes Lignes Ouest (Khemis Miliana -> Oran)
        Station("khemis_miliana", "Khemis Miliana", "خميس مليانة", "KML", RouteBranch.GRANDES_LIGNES_ORAN, 127),
        Station("arib", "Arib", "عريب", "ARB", RouteBranch.GRANDES_LIGNES_ORAN, 128),
        Station("ain_defla", "Aïn Defla", "عين الدفلى", "ADF", RouteBranch.GRANDES_LIGNES_ORAN, 129),
        Station("rouina", "Rouina", "روينة", "RWN", RouteBranch.GRANDES_LIGNES_ORAN, 130),
        Station("el_attaf", "El Attaf", "العطاف", "ATF", RouteBranch.GRANDES_LIGNES_ORAN, 131),
        Station("oued_fodda", "Oued Fodda", "واد الفضة", "OFD", RouteBranch.GRANDES_LIGNES_ORAN, 132),
        Station("chlef", "Chlef", "شلف", "CHF", RouteBranch.GRANDES_LIGNES_ORAN, 133),
        Station("boukadir", "Boukadir", "بوقادير", "BKD", RouteBranch.GRANDES_LIGNES_ORAN, 134),
        Station("oued_rhiou", "Oued Rhiou", "واد ارهيو", "ORH", RouteBranch.GRANDES_LIGNES_ORAN, 135),
        Station("relizane", "Relizane", "غليزان", "RLZ", RouteBranch.GRANDES_LIGNES_ORAN, 136),
        Station("mohammadia", "Mohammadia", "المحمدية", "MHD", RouteBranch.GRANDES_LIGNES_ORAN, 137),
        Station("sig", "Sig", "سيق", "SIG", RouteBranch.GRANDES_LIGNES_ORAN, 138),
        Station("oued_tlelat", "Oued Tlelat", "واد تليلات", "OTL", RouteBranch.GRANDES_LIGNES_ORAN, 139),
        Station("oran", "Oran", "وهران", "ORN", RouteBranch.GRANDES_LIGNES_ORAN, 140),

        // Régional / Grande Ligne Alger – Béjaïa
        Station("lakhdaria", "Lakhdaria", "الأخضرية", "LKD", RouteBranch.GRANDES_LIGNES_EST, 141),
        Station("draa_el_mizan", "Draâ El Mizan", "ذراع الميزان", "DEM", RouteBranch.GRANDES_LIGNES_EST, 142),
        Station("el_adjiba", "El Adjiba", "العجيبة", "EAJ", RouteBranch.GRANDES_LIGNES_EST, 143),
        Station("ahnif", "Ahnif", "أحنيف", "AHN", RouteBranch.GRANDES_LIGNES_EST, 144),
        Station("tazmalt", "Tazmalt", "تازمالت", "TZM", RouteBranch.GRANDES_LIGNES_EST, 145),
        Station("allaghan", "Allaghan", "اللاغن", "ALN", RouteBranch.GRANDES_LIGNES_EST, 146),
        Station("akbou", "Akbou", "أقبو", "AKB", RouteBranch.GRANDES_LIGNES_EST, 147),
        Station("ighzer_amokrane", "Ighzer Amokrane", "إيغزر أمقران", "IGA", RouteBranch.GRANDES_LIGNES_EST, 148),
        Station("takrietz", "Takrietz-Seddouk", "ثيغرتس", "TKR", RouteBranch.GRANDES_LIGNES_EST, 149),
        Station("sidi_aich", "Sidi Aïch", "سيدي عيش", "SAC", RouteBranch.GRANDES_LIGNES_EST, 150),
        Station("el_kseur", "El Kseur", "القصر", "EKS", RouteBranch.GRANDES_LIGNES_EST, 151),
        Station("oued_ghir", "Oued Ghir", "واد غير", "OGH", RouteBranch.GRANDES_LIGNES_EST, 152),
        Station("bejaia", "Béjaïa", "بجاية", "BJA", RouteBranch.GRANDES_LIGNES_EST, 153),

        // Grande Ligne Alger – Tébessa (branches from El Gourzi)
        Station("ain_mlila", "Aïn M'lila", "عين مليلة", "AML", RouteBranch.GRANDES_LIGNES_EST, 154),
        Station("ain_fakroun", "Aïn Fakroun", "عين فكرون", "AFK", RouteBranch.GRANDES_LIGNES_EST, 155),
        Station("oum_el_bouaghi", "Oum El Bouaghi", "أم البواقي", "OEB", RouteBranch.GRANDES_LIGNES_EST, 156),
        Station("ain_beida", "Aïn Beïda", "عين البيضاء", "ABD", RouteBranch.GRANDES_LIGNES_EST, 157),
        Station("sidi_yahia", "Sidi Yahia", "سيدي يحي", "SYH", RouteBranch.GRANDES_LIGNES_EST, 158),
        Station("morsott", "Morsott", "مرسط", "MRT", RouteBranch.GRANDES_LIGNES_EST, 159),
        Station("tebessa", "Tébessa", "تبسة", "TBS", RouteBranch.GRANDES_LIGNES_EST, 160),

        // Grande Ligne Oran – Béchar
        Station("sidi_bel_abbes", "Sidi Bel Abbès", "سيدي بلعباس", "SBA", RouteBranch.GRANDES_LIGNES_ORAN, 161),
        Station("tabia", "Tabia", "طابية", "TAB", RouteBranch.GRANDES_LIGNES_ORAN, 162),
        Station("moulay_slissen", "Moulay Slissen", "مولاي سليسن", "MLS", RouteBranch.GRANDES_LIGNES_ORAN, 163),
        Station("ras_el_ma", "Ras El Ma", "راس الماء", "REM", RouteBranch.GRANDES_LIGNES_ORAN, 164),
        Station("redjem_demouche", "Redjem Demouche", "رجم دموش", "RDM", RouteBranch.GRANDES_LIGNES_ORAN, 165),
        Station("mecheria", "Mécheria", "مشرية", "MCH", RouteBranch.GRANDES_LIGNES_ORAN, 166),
        Station("naama", "Naâma", "النعامة", "NMA", RouteBranch.GRANDES_LIGNES_ORAN, 167),
        Station("ain_sefra", "Aïn Sefra", "عين الصفراء", "ASF", RouteBranch.GRANDES_LIGNES_ORAN, 168),
        Station("tiout", "Tiout", "تيوت", "TIT", RouteBranch.GRANDES_LIGNES_ORAN, 169),
        Station("moghrar", "Moghrar", "مغرار", "MGR", RouteBranch.GRANDES_LIGNES_ORAN, 170),
        Station("djenien_bourezg", "Djenien Bourezg", "جنان بورزق", "DBZ", RouteBranch.GRANDES_LIGNES_ORAN, 171),
        Station("beni_ounif", "Béni Ounif", "بني ونيف", "BOF", RouteBranch.GRANDES_LIGNES_ORAN, 172),
        Station("bechar", "Béchar", "بشار", "CBH", RouteBranch.GRANDES_LIGNES_ORAN, 173)
    )

    val longDistanceTrains: List<TrainService> = listOf(
        // === 1. ALGER (AGHA) <-> TOUGGOURT (Train de nuit) ===
        TrainService(
            id = "gl_agha_touggourt",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "agha_touggourt",
            originLabel = "Agha",
            destinationLabel = "Touggourt",
            noteFr = "Train de nuit • Samedi, Lundi et Mercredi",
            operatingDaysLabelFr = "Sam • Lun • Mer",
            operatingDaysLabelAr = "السبت • الإثنين • الأربعاء",
            operatingDays = setOf(Calendar.SATURDAY, Calendar.MONDAY, Calendar.WEDNESDAY),
            stops = listOf(
                s("agha", "18:13"),
                s("boumerdes", "18:40"),
                s("thenia", "18:50"),
                s("bouira", "20:05"),
                s("beni_mansour", "20:53"),
                s("bordj_bou_arreridj", "21:59"),
                s("msila", "22:50"),
                s("barika", "00:32", nextDay = true),
                s("seggana", "00:48", nextDay = true),
                s("ain_touta", "01:09", nextDay = true),
                s("el_kantara", "02:31", nextDay = true),
                s("el_outaya", "02:41", nextDay = true),
                s("biskra", "03:00", nextDay = true),
                s("el_meghaier", "04:02", nextDay = true),
                s("djamaa", "04:29", nextDay = true),
                s("touggourt", "05:00", nextDay = true)
            )
        ),
        TrainService(
            id = "gl_touggourt_agha",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "touggourt_agha",
            originLabel = "Touggourt",
            destinationLabel = "Agha",
            noteFr = "Train de nuit • Dimanche, Mardi et Jeudi",
            operatingDaysLabelFr = "Dim • Mar • Jeu",
            operatingDaysLabelAr = "الأحد • الثلاثاء • الخميس",
            operatingDays = setOf(Calendar.SUNDAY, Calendar.TUESDAY, Calendar.THURSDAY),
            stops = listOf(
                s("touggourt", "17:30"),
                s("djamaa", "17:58"),
                s("el_meghaier", "18:25"),
                s("biskra", "19:25"),
                s("el_outaya", "19:54"),
                s("el_kantara", "20:24"),
                s("ain_touta", "21:03"),
                s("seggana", "21:32"),
                s("barika", "21:50"),
                s("msila", "23:12"),
                s("bordj_bou_arreridj", "00:17", nextDay = true),
                s("beni_mansour", "01:42", nextDay = true),
                s("bouira", "02:34", nextDay = true),
                s("thenia", "03:53", nextDay = true),
                s("boumerdes", "04:07", nextDay = true),
                s("agha", "04:56", nextDay = true)
            )
        ),

        // === 2. ALGER (AGHA) <-> BATNA (Quotidien) ===
        TrainService(
            id = "gl_agha_batna",
            number = "Batna",
            rule = OperatingRule.DAILY,
            lineId = "agha_batna",
            originLabel = "Agha",
            destinationLabel = "Batna",
            noteFr = "Grande ligne quotidienne Agha → Batna",
            stops = listOf(
                s("agha", "13:15"),
                s("boumerdes", "14:01"),
                s("bouira", "15:21"),
                s("beni_mansour", "16:02"),
                s("bordj_bou_arreridj", "17:04"),
                s("msila", "17:48"),
                s("berhoum", "18:24"),
                s("barika", "19:00"),
                s("seggana", "19:15"),
                s("ain_touta", "19:38"),
                s("batna", "20:04")
            )
        ),
        TrainService(
            id = "gl_batna_agha",
            number = "Batna",
            rule = OperatingRule.DAILY,
            lineId = "batna_agha",
            originLabel = "Batna",
            destinationLabel = "Agha",
            noteFr = "Grande ligne quotidienne Batna → Agha",
            stops = listOf(
                s("batna", "22:50"),
                s("ain_touta", "23:13"),
                s("seggana", "23:40"),
                s("barika", "23:51"),
                s("berhoum", "00:28", nextDay = true),
                s("msila", "01:00", nextDay = true),
                s("bordj_bou_arreridj", "01:45", nextDay = true),
                s("beni_mansour", "02:48", nextDay = true),
                s("bouira", "03:28", nextDay = true),
                s("boumerdes", "04:43", nextDay = true),
                s("agha", "05:23", nextDay = true)
            )
        ),

        // === 3. ALGER (AGHA) <-> ORAN ===
        TrainService(
            id = "gl_1001",
            number = "1001",
            rule = OperatingRule.DAILY,
            lineId = "agha_oran",
            originLabel = "Agha",
            destinationLabel = "Oran",
            noteFr = "Train grandes lignes Agha → Oran",
            stops = listOf(
                s("agha", "05:50"),
                s("el_harrach", "06:00"),
                s("blida", "06:42"),
                s("el_affroun", "07:05"),
                s("khemis_miliana", "08:00"),
                s("arib", "08:16"),
                s("ain_defla", "08:26"),
                s("rouina", "08:40"),
                s("el_attaf", "08:53"),
                s("oued_fodda", "09:06"),
                s("chlef", "09:24"),
                s("boukadir", "09:53"),
                s("oued_rhiou", "10:09"),
                s("relizane", "10:36"),
                s("mohammadia", "11:09"),
                s("sig", "11:28"),
                s("oued_tlelat", "11:45"),
                s("oran", "12:05")
            )
        ),
        TrainService(
            id = "gl_coradia_ao_0800",
            number = "Coradia",
            rule = OperatingRule.DAILY,
            lineId = "agha_oran",
            originLabel = "Agha",
            destinationLabel = "Oran",
            noteFr = "Autorail rapide Coradia • 4h38",
            stops = listOf(
                s("agha", "08:00"),
                s("blida", "08:44"),
                s("ain_defla", "09:58"),
                s("chlef", "10:38"),
                s("relizane", "11:30"),
                s("mohammadia", "11:56"),
                s("oran", "12:38")
            )
        ),
        TrainService(
            id = "gl_1003",
            number = "1003",
            rule = OperatingRule.DAILY,
            lineId = "agha_oran",
            originLabel = "Agha",
            destinationLabel = "Oran",
            noteFr = "Train grandes lignes Agha → Oran",
            stops = listOf(
                s("agha", "14:00"),
                s("el_harrach", "14:11"),
                s("blida", "14:50"),
                s("el_affroun", "15:10"),
                s("khemis_miliana", "16:02"),
                s("arib", "16:16"),
                s("ain_defla", "16:25"),
                s("rouina", "16:38"),
                s("el_attaf", "16:50"),
                s("oued_fodda", "17:01"),
                s("chlef", "17:18"),
                s("boukadir", "17:39"),
                s("oued_rhiou", "17:55"),
                s("relizane", "18:32"),
                s("mohammadia", "19:05"),
                s("sig", "19:24"),
                s("oued_tlelat", "19:41"),
                s("oran", "20:01")
            )
        ),
        TrainService(
            id = "gl_coradia_ao_1700",
            number = "Coradia",
            rule = OperatingRule.DAILY,
            lineId = "agha_oran",
            originLabel = "Agha",
            destinationLabel = "Oran",
            noteFr = "Autorail rapide Coradia • 4h49",
            stops = listOf(
                s("agha", "17:00"),
                s("blida", "17:44"),
                s("ain_defla", "18:59"),
                s("chlef", "19:42"),
                s("relizane", "20:34"),
                s("mohammadia", "21:04"),
                s("oran", "21:49")
            )
        ),
        TrainService(
            id = "gl_1002",
            number = "1002",
            rule = OperatingRule.DAILY,
            lineId = "oran_agha",
            originLabel = "Oran",
            destinationLabel = "Agha",
            noteFr = "Train grandes lignes Oran → Agha",
            stops = listOf(
                s("oran", "06:00"),
                s("oued_tlelat", "06:17"),
                s("sig", "06:34"),
                s("mohammadia", "06:52"),
                s("relizane", "07:25"),
                s("oued_rhiou", "07:53"),
                s("boukadir", "08:09"),
                s("chlef", "08:26"),
                s("oued_fodda", "08:47"),
                s("el_attaf", "08:58"),
                s("rouina", "09:10"),
                s("ain_defla", "09:22"),
                s("arib", "09:32"),
                s("khemis_miliana", "09:44"),
                s("el_affroun", "10:35"),
                s("blida", "10:53"),
                s("el_harrach", "11:31"),
                s("agha", "11:45")
            )
        ),
        TrainService(
            id = "gl_coradia_oa_0800",
            number = "Coradia",
            rule = OperatingRule.DAILY,
            lineId = "oran_agha",
            originLabel = "Oran",
            destinationLabel = "Agha",
            noteFr = "Autorail rapide Coradia • 4h38",
            stops = listOf(
                s("oran", "08:00"),
                s("mohammadia", "08:42"),
                s("relizane", "09:08"),
                s("chlef", "10:00"),
                s("ain_defla", "10:40"),
                s("blida", "11:54"),
                s("agha", "12:38")
            )
        ),
        TrainService(
            id = "gl_1004",
            number = "1004",
            rule = OperatingRule.DAILY,
            lineId = "oran_agha",
            originLabel = "Oran",
            destinationLabel = "Agha",
            noteFr = "Train grandes lignes Oran → Agha",
            stops = listOf(
                s("oran", "14:00"),
                s("oued_tlelat", "14:17"),
                s("sig", "14:34"),
                s("mohammadia", "14:52"),
                s("relizane", "15:26"),
                s("oued_rhiou", "15:55"),
                s("boukadir", "16:11"),
                s("chlef", "16:28"),
                s("oued_fodda", "16:49"),
                s("el_attaf", "17:00"),
                s("rouina", "17:12"),
                s("ain_defla", "17:24"),
                s("arib", "17:35"),
                s("khemis_miliana", "17:47"),
                s("el_affroun", "18:51"),
                s("blida", "19:09"),
                s("el_harrach", "19:47"),
                s("agha", "20:08")
            )
        ),
        TrainService(
            id = "gl_coradia_oa_1700",
            number = "Coradia",
            rule = OperatingRule.DAILY,
            lineId = "oran_agha",
            originLabel = "Oran",
            destinationLabel = "Agha",
            noteFr = "Autorail rapide Coradia • 4h53",
            stops = listOf(
                s("oran", "17:00"),
                s("mohammadia", "17:42"),
                s("relizane", "18:12"),
                s("chlef", "19:03"),
                s("ain_defla", "19:48"),
                s("blida", "21:06"),
                s("agha", "21:53")
            )
        ),

        // === 4. ALGER (AGHA) <-> ANNABA (Train de nuit) ===
        TrainService(
            id = "gl_agha_annaba",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "agha_annaba",
            originLabel = "Agha",
            destinationLabel = "Annaba",
            noteFr = "Train de nuit • Dimanche, Mardi et Jeudi",
            operatingDaysLabelFr = "Dim • Mar • Jeu",
            operatingDaysLabelAr = "الأحد • الثلاثاء • الخميس",
            operatingDays = setOf(Calendar.SUNDAY, Calendar.TUESDAY, Calendar.THURSDAY),
            stops = listOf(
                s("agha", "18:40"),
                s("thenia", "19:35"),
                s("bouira", "20:51"),
                s("beni_mansour", "21:38"),
                s("mansourah", "21:59"),
                s("bordj_bou_arreridj", "22:46"),
                s("setif", "23:37"),
                s("el_eulma", "00:06", nextDay = true),
                s("tadjenanet", "00:29", nextDay = true),
                s("telerghma", "01:02", nextDay = true),
                s("el_gourzi", "01:26", nextDay = true),
                s("el_khroub", "02:00", nextDay = true),
                s("constantine", "02:28", nextDay = true),
                s("el_harrouch", "03:44", nextDay = true),
                s("ramdane_djamel", "04:00", nextDay = true),
                s("azzaba", "04:25", nextDay = true),
                s("annaba", "05:28", nextDay = true)
            )
        ),
        TrainService(
            id = "gl_annaba_agha",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "annaba_agha",
            originLabel = "Annaba",
            destinationLabel = "Agha",
            noteFr = "Train de nuit • Lundi, Mercredi et Vendredi",
            operatingDaysLabelFr = "Lun • Mer • Ven",
            operatingDaysLabelAr = "الإثنين • الأربعاء • الجمعة",
            operatingDays = setOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY),
            stops = listOf(
                s("annaba", "21:00"),
                s("azzaba", "21:56"),
                s("ramdane_djamel", "22:21"),
                s("el_harrouch", "22:37"),
                s("constantine", "23:34"),
                s("el_khroub", "23:58"),
                s("el_gourzi", "00:14", nextDay = true),
                s("telerghma", "00:34", nextDay = true),
                s("tadjenanet", "01:05", nextDay = true),
                s("el_eulma", "01:26", nextDay = true),
                s("setif", "01:57", nextDay = true),
                s("bordj_bou_arreridj", "02:47", nextDay = true),
                s("mansourah", "03:20", nextDay = true),
                s("beni_mansour", "03:59", nextDay = true),
                s("bouira", "04:49", nextDay = true),
                s("thenia", "06:06", nextDay = true),
                s("el_harrach", "06:48", nextDay = true),
                s("agha", "07:06", nextDay = true)
            )
        ),

        // === 5. ALGER (AGHA) <-> BÉJAÏA (Quotidien) ===
        TrainService(
            id = "gl_agha_bejaia",
            number = "Béjaïa",
            rule = OperatingRule.DAILY,
            lineId = "agha_bejaia",
            originLabel = "Agha",
            destinationLabel = "Béjaïa",
            noteFr = "Train quotidien Agha → Béjaïa",
            stops = listOf(
                s("agha", "14:33"),
                s("boumerdes", "15:03"),
                s("lakhdaria", "15:30"),
                s("draa_el_mizan", "15:51"),
                s("bouira", "16:14"),
                s("ahnif", "16:45"),
                s("beni_mansour", "16:59"),
                s("tazmalt", "17:13"),
                s("allaghan", "17:20"),
                s("akbou", "17:33"),
                s("ighzer_amokrane", "17:44"),
                s("takrietz", "17:50"),
                s("sidi_aich", "17:56"),
                s("el_kseur", "18:13"),
                s("oued_ghir", "18:26"),
                s("bejaia", "18:38")
            )
        ),
        TrainService(
            id = "gl_bejaia_agha",
            number = "Béjaïa",
            rule = OperatingRule.DAILY,
            lineId = "bejaia_agha",
            originLabel = "Béjaïa",
            destinationLabel = "Agha",
            noteFr = "Train quotidien Béjaïa → Agha",
            stops = listOf(
                s("bejaia", "06:30"),
                s("oued_ghir", "06:42"),
                s("el_kseur", "06:54"),
                s("sidi_aich", "07:11"),
                s("takrietz", "07:19"),
                s("ighzer_amokrane", "07:25"),
                s("akbou", "07:35"),
                s("allaghan", "07:48"),
                s("tazmalt", "07:54"),
                s("beni_mansour", "08:03"),
                s("ahnif", "08:15"),
                s("el_adjiba", "08:25"),
                s("bouira", "08:53"),
                s("draa_el_mizan", "09:23"),
                s("lakhdaria", "09:41"),
                s("boumerdes", "10:08"),
                s("agha", "10:39")
            )
        ),

        // === 6. ORAN <-> BÉCHAR (Train de nuit quotidien) ===
        TrainService(
            id = "gl_oran_bechar",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "oran_bechar",
            originLabel = "Oran",
            destinationLabel = "Béchar",
            noteFr = "Train de nuit quotidien Oran → Béchar",
            stops = listOf(
                s("oran", "19:30"),
                s("sidi_bel_abbes", "20:41"),
                s("tabia", "21:07"),
                s("moulay_slissen", "21:28"),
                s("ras_el_ma", "22:10"),
                s("redjem_demouche", "22:21"),
                s("mecheria", "00:34", nextDay = true),
                s("naama", "01:14", nextDay = true),
                s("ain_sefra", "02:28", nextDay = true),
                s("tiout", "02:40", nextDay = true),
                s("moghrar", "03:11", nextDay = true),
                s("djenien_bourezg", "03:35", nextDay = true),
                s("beni_ounif", "04:20", nextDay = true),
                s("bechar", "05:40", nextDay = true)
            )
        ),
        TrainService(
            id = "gl_bechar_oran",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "bechar_oran",
            originLabel = "Béchar",
            destinationLabel = "Oran",
            noteFr = "Train de nuit quotidien Béchar → Oran",
            stops = listOf(
                s("bechar", "21:00"),
                s("beni_ounif", "22:15"),
                s("djenien_bourezg", "23:00"),
                s("moghrar", "23:25"),
                s("tiout", "23:58"),
                s("ain_sefra", "00:08", nextDay = true),
                s("naama", "01:20", nextDay = true),
                s("mecheria", "01:58", nextDay = true),
                s("redjem_demouche", "04:19", nextDay = true),
                s("ras_el_ma", "04:33", nextDay = true),
                s("moulay_slissen", "05:16", nextDay = true),
                s("tabia", "05:36", nextDay = true),
                s("sidi_bel_abbes", "06:02", nextDay = true),
                s("oued_tlelat", "06:54", nextDay = true),
                s("oran", "07:12", nextDay = true)
            )
        ),

        // === 7. ALGER (AGHA) <-> TÉBESSA (Train de nuit non quotidien) ===
        TrainService(
            id = "gl_agha_tebessa",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "agha_tebessa",
            originLabel = "Agha",
            destinationLabel = "Tébessa",
            noteFr = "Train de nuit • Dimanche, Mardi et Jeudi",
            operatingDaysLabelFr = "Dim • Mar • Jeu",
            operatingDaysLabelAr = "الأحد • الثلاثاء • الخميس",
            operatingDays = setOf(Calendar.SUNDAY, Calendar.TUESDAY, Calendar.THURSDAY),
            stops = listOf(
                s("agha", "19:40"),
                s("boumerdes", "20:27"),
                s("thenia", "20:37"),
                s("bouira", "21:53"),
                s("beni_mansour", "22:40"),
                s("mansourah", "23:20"),
                s("bordj_bou_arreridj", "23:48"),
                s("setif", "00:39", nextDay = true),
                s("el_eulma", "01:08", nextDay = true),
                s("tadjenanet", "01:30", nextDay = true),
                s("telerghma", "02:03", nextDay = true),
                s("el_gourzi", "02:26", nextDay = true),
                s("ain_mlila", "02:55", nextDay = true),
                s("ain_fakroun", "03:33", nextDay = true),
                s("oum_el_bouaghi", "04:10", nextDay = true),
                s("ain_beida", "04:43", nextDay = true),
                s("sidi_yahia", "06:02", nextDay = true),
                s("morsott", "06:18", nextDay = true),
                s("tebessa", "06:51", nextDay = true)
            )
        ),
        TrainService(
            id = "gl_tebessa_agha",
            number = "Nuit",
            rule = OperatingRule.DAILY,
            lineId = "tebessa_agha",
            originLabel = "Tébessa",
            destinationLabel = "Agha",
            noteFr = "Train de nuit • Samedi, Lundi et Mercredi",
            operatingDaysLabelFr = "Sam • Lun • Mer",
            operatingDaysLabelAr = "السبت • الإثنين • الأربعاء",
            operatingDays = setOf(Calendar.SATURDAY, Calendar.MONDAY, Calendar.WEDNESDAY),
            stops = listOf(
                s("tebessa", "17:30"),
                s("morsott", "18:02"),
                s("sidi_yahia", "18:18"),
                s("ain_beida", "19:33"),
                s("oum_el_bouaghi", "20:07"),
                s("ain_fakroun", "20:45"),
                s("ain_mlila", "21:23"),
                s("el_gourzi", "21:35"),
                s("telerghma", "22:18"),
                s("tadjenanet", "22:49"),
                s("el_eulma", "23:11"),
                s("setif", "23:39"),
                s("bordj_bou_arreridj", "00:28", nextDay = true),
                s("mansourah", "01:07", nextDay = true),
                s("beni_mansour", "01:45", nextDay = true),
                s("bouira", "02:37", nextDay = true),
                s("thenia", "03:57", nextDay = true),
                s("boumerdes", "04:08", nextDay = true),
                s("agha", "05:50", nextDay = true)
            )
        )
    )
}
