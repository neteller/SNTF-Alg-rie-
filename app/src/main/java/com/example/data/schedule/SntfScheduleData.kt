package com.example.data.schedule

import com.example.data.model.AppLanguage
import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.LineGroup
import com.example.data.model.OperatingRule
import com.example.data.model.RouteBranch
import com.example.data.model.RouteSuggestion
import com.example.data.model.Station
import com.example.data.model.TrainService
import com.example.data.model.TrainStop
import com.example.data.model.TransitLine

/**
 * Official SNTF Banlieue d'Alger & Grandes Lignes timetables.
 * Suburban effective date: 19 septembre 2026.
 */
object SntfScheduleData {

    const val EFFECTIVE_DATE_FR = "19 septembre 2026"
    const val EFFECTIVE_DATE_AR = "19 سبتمبر 2026"
    const val OFFICIAL_WEBSITE = "https://www.sntf.dz"

    val stations: List<Station> = listOf(
        // Central shared trunk (Alger - El Harrach)
        Station("alger", "Alger", "الجزائر", "ALG", RouteBranch.CENTRAL, 0, nameEn = "Algiers"),
        Station("agha", "Agha", "آغا", "AGH", RouteBranch.CENTRAL, 1),
        Station("ateliers", "Les Ateliers", "الورشات", "ATL", RouteBranch.CENTRAL, 2),
        Station("hussein_dey", "Hussein Dey", "حسين داي", "HDY", RouteBranch.CENTRAL, 3),
        Station("caroubier", "Caroubier", "خروبة", "CRB", RouteBranch.CENTRAL, 4),
        Station("el_harrach", "El Harrach", "الحراش", "HRH", RouteBranch.CENTRAL, 5),

        // East branch (Oued Smar - Thénia)
        Station("oued_smar", "Oued Smar", "وادي السمار", "OSM", RouteBranch.ALGER_THENIA, 6),
        Station("bab_ezzouar", "Bab Ezzouar", "باب الزوار", "BZR", RouteBranch.ALGER_THENIA, 7),
        Station("dar_el_beida", "Dar El Beida", "الدار البيضاء", "DEB", RouteBranch.ALGER_THENIA, 8),
        Station("rouiba", "Rouiba", "رويبة", "RBA", RouteBranch.ALGER_THENIA, 9),
        Station("rouiba_ind", "Rouiba Ind.", "رويبة صناعية", "RBI", RouteBranch.ALGER_THENIA, 10),
        Station("reghaia_ind", "Réghaia Ind.", "رغاية صناعية", "RGI", RouteBranch.ALGER_THENIA, 11),
        Station("reghaia", "Réghaia", "رغاية", "RGA", RouteBranch.ALGER_THENIA, 12),
        Station("boudouaou", "Boudouaou", "بودواو", "BDW", RouteBranch.ALGER_THENIA, 13),
        Station("corso", "Corso", "قورصو", "CRS", RouteBranch.ALGER_THENIA, 14),
        Station("boumerdes", "Boumerdès", "بومرداس", "BMD", RouteBranch.ALGER_THENIA, 15),
        Station("tidjelabine", "Tidjelabine", "تيجلابين", "TDJ", RouteBranch.ALGER_THENIA, 16),
        Station("thenia", "Thénia", "الثنية", "THN", RouteBranch.HUB, 17),

        // Kabylie branch (Si Mustapha - Oued Aissi)
        Station("si_mustapha", "Si Mustapha", "سي مصطفى", "SMP", RouteBranch.THENIA_OUED_AISSI, 18),
        Station("isser", "Isser", "يسر", "ISR", RouteBranch.THENIA_OUED_AISSI, 19),
        Station("bordj_menaiel", "Bordj Ménaiel", "برج منايل", "BMN", RouteBranch.THENIA_OUED_AISSI, 20),
        Station("naciria", "Naciria", "ناصرية", "NCR", RouteBranch.THENIA_OUED_AISSI, 21),
        Station("tadmait", "Tadmait", "تادميت", "TDM", RouteBranch.THENIA_OUED_AISSI, 22),
        Station("draa_ben_khedda", "Draa Ben Khedda", "ذراع بن خدة", "DBK", RouteBranch.THENIA_OUED_AISSI, 23),
        Station("boukhalfa", "Boukhalfa", "بوخالفة", "BKH", RouteBranch.THENIA_OUED_AISSI, 24),
        Station("tizi_ouzou", "Tizi Ouzou", "تيزي وزو", "TZO", RouteBranch.THENIA_OUED_AISSI, 25),
        Station("kef_naadja", "Kef Naadja", "كاف النعجة", "KFN", RouteBranch.THENIA_OUED_AISSI, 26),
        Station("oued_aissi_univ", "Oued Aissi – Univ.", "واد عيسى-جامعة", "OAU", RouteBranch.THENIA_OUED_AISSI, 27),
        Station("oued_aissi", "Oued Aissi", "واد عيسى", "OAS", RouteBranch.THENIA_OUED_AISSI, 28),

        // West shared trunk (Gué de Constantine - Birtouta)
        Station("gue_de_constantine", "Gué de Constantine", "جسر قسنطينة", "GDC", RouteBranch.WEST_TRUNK, 29),
        Station("ain_naadja", "Ain Naadja", "عين النعجة", "ANJ", RouteBranch.WEST_TRUNK, 30),
        Station("baba_ali", "Baba Ali", "بابا علي", "BBA", RouteBranch.WEST_TRUNK, 31),
        Station("birtouta", "Birtouta", "بئر توتة", "BRT", RouteBranch.WEST_TRUNK, 32),

        // El Affroun branch (Boufarik - El Affroun)
        Station("boufarik", "Boufarik", "بوفاريك", "BFK", RouteBranch.EL_AFFROUN, 33),
        Station("beni_mered", "Beni Mered", "بني مراد", "BMR", RouteBranch.EL_AFFROUN, 34),
        Station("blida", "Blida", "البليدة", "BLD", RouteBranch.EL_AFFROUN, 35),
        Station("chiffa", "Chiffa", "شفة", "CHF", RouteBranch.EL_AFFROUN, 36),
        Station("mouzaia", "Mouzaia", "موزاية", "MZA", RouteBranch.EL_AFFROUN, 37),
        Station("el_affroun", "El Affroun", "العفرون", "AFR", RouteBranch.EL_AFFROUN, 38),

        // Zéralda branch (Tessala El Merdja - Zéralda)
        Station("tessala_el_merdja", "Tessala El Merdja", "تسالة المرجة", "TEM", RouteBranch.ZERALDA, 39),
        Station("sidi_abdellah", "Sidi Abdellah", "سيدي عبد الله", "SAB", RouteBranch.ZERALDA, 40),
        Station("sidi_abdellah_univ", "Sidi Abdellah – Univ.", "سيدي عبد الله-ج", "SAU", RouteBranch.ZERALDA, 41),
        Station("zeralda", "Zéralda", "زرالدة", "ZRL", RouteBranch.ZERALDA, 42),

        // Airport branch
        Station(
            "aeroport",
            "Aéroport H. Boumediene",
            "مطار هواري بومدين",
            "ALG-A",
            RouteBranch.AIRPORT,
            43,
            nameEn = "H. Boumediene Airport"
        )
    ) + SntfLongDistanceData.longDistanceStations

    val stationById: Map<String, Station> = stations.associateBy { it.id }

    fun station(id: String): Station = stationById.getValue(id)

    private val labelArMap: Map<String, String> by lazy {
        buildMap {
            stations.forEach { put(it.nameFr, it.nameAr) }
            put("Bouira", "البويرة")
            put("Aéroport", "مطار هواري بومدين")
            put("Oued Aissi", "واد عيسى")
            put("Thénia", "الثنية")
            put("Alger", "الجزائر")
            put("Agha", "آغا")
            put("Réghaia", "رغاية")
            put("El Affroun", "العفرون")
            put("Zéralda", "زرالدة")
            put("Touggourt", "تقرت")
            put("Batna", "باتنة")
            put("Oran", "وهران")
            put("Annaba", "عنابة")
            put("Béjaïa", "بجاية")
            put("Tébessa", "تبسة")
            put("Béchar", "بشار")
            put("Coradia", "كوراديا")
            put("Nuit", "ليلي")
        }
    }

    private val labelEnMap: Map<String, String> by lazy {
        buildMap {
            stations.forEach { if (it.nameEn != it.nameFr) put(it.nameFr, it.nameEn) }
            put("Aéroport", "H. Boumediene Airport")
            put("Alger", "Algiers")
            put("Nuit", "Night")
        }
    }

    fun localizeLabel(labelFr: String, language: AppLanguage): String = when (language) {
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEnMap[labelFr] ?: labelFr
        AppLanguage.ARABIC -> labelArMap[labelFr] ?: labelFr
    }

    fun localizeLabel(labelFr: String, isArabic: Boolean): String =
        localizeLabel(labelFr, if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

    val lines: List<TransitLine> = listOf(
        // Thénia & Tizi-Ouzou
        TransitLine(
            id = "alger_thenia",
            titleFr = "Alger → Thénia",
            titleEn = "Algiers → Thénia",
            titleAr = "الجزائر ← الثنية",
            subtitleFr = "Thénia • incl. Oued Aissi, Annaba, Touggourt, Tébessa",
            subtitleEn = "Thénia • incl. Oued Aissi, Annaba, Touggourt, Tébessa",
            subtitleAr = "الثنية • يشمل واد عيسى، عنابة، تقرت، تبسة",
            originStationId = "alger",
            destinationStationId = "thenia",
            reverseLineId = "thenia_alger",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.EAST
        ),
        TransitLine(
            id = "thenia_alger",
            titleFr = "Thénia → Alger",
            titleEn = "Thénia → Algiers",
            titleAr = "الثنية ← الجزائر",
            subtitleFr = "Thénia • incl. Oued Aissi, Annaba, Touggourt, Tébessa",
            subtitleEn = "Thénia • incl. Oued Aissi, Annaba, Touggourt, Tébessa",
            subtitleAr = "الثنية • يشمل واد عيسى، عنابة، تقرت، تبسة",
            originStationId = "thenia",
            destinationStationId = "alger",
            reverseLineId = "alger_thenia",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.EAST
        ),
        TransitLine(
            id = "thenia_oued_aissi",
            titleFr = "Alger / Thénia → Oued Aissi",
            titleEn = "Algiers / Thénia → Oued Aissi",
            titleAr = "الجزائر / الثنية ← واد عيسى",
            subtitleFr = "Ligne Tizi-Ouzou via Thénia",
            subtitleEn = "Tizi-Ouzou line via Thénia",
            subtitleAr = "خط تيزي وزو عبر الثنية",
            originStationId = "thenia",
            destinationStationId = "oued_aissi",
            reverseLineId = "oued_aissi_thenia",
            isEastbound = true,
            isKabylieBranch = true,
            group = LineGroup.EAST
        ),
        TransitLine(
            id = "oued_aissi_thenia",
            titleFr = "Oued Aissi → Thénia / Agha",
            titleEn = "Oued Aissi → Thénia / Agha",
            titleAr = "واد عيسى ← الثنية / آغا",
            subtitleFr = "Ligne Tizi-Ouzou via Thénia",
            subtitleEn = "Tizi-Ouzou line via Thénia",
            subtitleAr = "خط تيزي وزو عبر الثنية",
            originStationId = "oued_aissi",
            destinationStationId = "thenia",
            reverseLineId = "thenia_oued_aissi",
            isEastbound = false,
            isKabylieBranch = true,
            group = LineGroup.EAST
        ),

        // West (El Affroun & Zéralda)
        TransitLine(
            id = "alger_el_affroun",
            titleFr = "Alger → El Affroun",
            titleEn = "Algiers → El Affroun",
            titleAr = "الجزائر ← العفرون",
            subtitleFr = "Via Blida, Boufarik • incl. directs Oran",
            subtitleEn = "Via Blida, Boufarik • incl. direct Oran trains",
            subtitleAr = "عبر البليدة وبوفاريك • يشمل قطارات وهران",
            originStationId = "alger",
            destinationStationId = "el_affroun",
            reverseLineId = "el_affroun_alger",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.WEST
        ),
        TransitLine(
            id = "el_affroun_alger",
            titleFr = "El Affroun → Alger",
            titleEn = "El Affroun → Algiers",
            titleAr = "العفرون ← الجزائر",
            subtitleFr = "Via Blida, Boufarik • incl. directs Oran",
            subtitleEn = "Via Blida, Boufarik • incl. direct Oran trains",
            subtitleAr = "عبر البليدة وبوفاريك • يشمل قطارات وهران",
            originStationId = "el_affroun",
            destinationStationId = "alger",
            reverseLineId = "alger_el_affroun",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.WEST
        ),
        TransitLine(
            id = "agha_zeralda",
            titleFr = "Agha → Zéralda",
            titleEn = "Agha → Zéralda",
            titleAr = "آغا ← زرالدة",
            subtitleFr = "Via Birtouta & Sidi Abdellah",
            subtitleEn = "Via Birtouta & Sidi Abdellah",
            subtitleAr = "عبر بئر توتة وسيدي عبد الله",
            originStationId = "agha",
            destinationStationId = "zeralda",
            reverseLineId = "zeralda_agha",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.WEST
        ),
        TransitLine(
            id = "zeralda_agha",
            titleFr = "Zéralda → Agha",
            titleEn = "Zéralda → Agha",
            titleAr = "زرالدة ← آغا",
            subtitleFr = "Via Sidi Abdellah & Birtouta",
            subtitleEn = "Via Sidi Abdellah & Birtouta",
            subtitleAr = "عبر سيدي عبد الله وبئر توتة",
            originStationId = "zeralda",
            destinationStationId = "agha",
            reverseLineId = "agha_zeralda",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.WEST
        ),

        // Airport shuttle
        TransitLine(
            id = "agha_aeroport",
            titleFr = "Agha → Aéroport",
            titleEn = "Agha → Airport",
            titleAr = "آغا ← مطار هواري بومدين",
            subtitleFr = "Navette rapide 20 min • El Harrach, Bab Ezzouar",
            subtitleEn = "20-min express shuttle • El Harrach, Bab Ezzouar",
            subtitleAr = "رحلة سريعة 20 د • الحراش، باب الزوار",
            originStationId = "agha",
            destinationStationId = "aeroport",
            reverseLineId = "aeroport_agha",
            isEastbound = true,
            isKabylieBranch = true,
            group = LineGroup.AIRPORT
        ),
        TransitLine(
            id = "aeroport_agha",
            titleFr = "Aéroport → Agha",
            titleEn = "Airport → Agha",
            titleAr = "مطار هواري بومدين ← آغا",
            subtitleFr = "Navette rapide 20 min • Bab Ezzouar, El Harrach",
            subtitleEn = "20-min express shuttle • Bab Ezzouar, El Harrach",
            subtitleAr = "رحلة سريعة 20 د • باب الزوار، الحراش",
            originStationId = "aeroport",
            destinationStationId = "agha",
            reverseLineId = "agha_aeroport",
            isEastbound = false,
            isKabylieBranch = true,
            group = LineGroup.AIRPORT
        ),

        // Transversal lines
        TransitLine(
            id = "thenia_el_affroun",
            titleFr = "Thénia → El Affroun",
            titleEn = "Thénia → El Affroun",
            titleAr = "الثنية ← العفرون",
            subtitleFr = "Transversale Thénia ↔ Ouest via Bab Ezzouar",
            subtitleEn = "Cross-city Thénia ↔ West via Bab Ezzouar",
            subtitleAr = "خط عابر الثنية ↔ غرب عبر باب الزوار",
            originStationId = "thenia",
            destinationStationId = "el_affroun",
            reverseLineId = "el_affroun_thenia",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.TRANSVERSAL
        ),
        TransitLine(
            id = "el_affroun_thenia",
            titleFr = "El Affroun → Thénia",
            titleEn = "El Affroun → Thénia",
            titleAr = "العفرون ← الثنية",
            subtitleFr = "Transversale Ouest ↔ Thénia via Bab Ezzouar",
            subtitleEn = "Cross-city West ↔ Thénia via Bab Ezzouar",
            subtitleAr = "خط عابر غرب ↔ الثنية عبر باب الزوار",
            originStationId = "el_affroun",
            destinationStationId = "thenia",
            reverseLineId = "thenia_el_affroun",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.TRANSVERSAL
        ),
        TransitLine(
            id = "thenia_zeralda",
            titleFr = "Thénia → Zéralda",
            titleEn = "Thénia → Zéralda",
            titleAr = "الثنية ← زرالدة",
            subtitleFr = "Transversale Thénia ↔ Zéralda via Birtouta",
            subtitleEn = "Cross-city Thénia ↔ Zéralda via Birtouta",
            subtitleAr = "خط عابر الثنية ↔ زرالدة عبر بئر توتة",
            originStationId = "thenia",
            destinationStationId = "zeralda",
            reverseLineId = "zeralda_thenia",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.TRANSVERSAL
        ),
        TransitLine(
            id = "zeralda_thenia",
            titleFr = "Zéralda → Thénia",
            titleEn = "Zéralda → Thénia",
            titleAr = "زرالدة ← الثنية",
            subtitleFr = "Transversale Zéralda ↔ Thénia via Birtouta",
            subtitleEn = "Cross-city Zéralda ↔ Thénia via Birtouta",
            subtitleAr = "خط عابر زرالدة ↔ الثنية عبر بئر توتة",
            originStationId = "zeralda",
            destinationStationId = "thenia",
            reverseLineId = "thenia_zeralda",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.TRANSVERSAL
        ),

        // Grandes Lignes (Oran, Annaba, Batna, Touggourt)
        TransitLine(
            id = "agha_oran",
            titleFr = "Alger (Agha) → Oran",
            titleEn = "Algiers (Agha) → Oran",
            titleAr = "الجزائر (آغا) ← وهران",
            subtitleFr = "Quotidien • Trains 1001, 1003 & Coradia",
            subtitleEn = "Daily • Trains 1001, 1003 & Coradia",
            subtitleAr = "يومي • القطارات 1001، 1003 وكوراديا",
            originStationId = "agha",
            destinationStationId = "oran",
            reverseLineId = "oran_agha",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "oran_agha",
            titleFr = "Oran → Alger (Agha)",
            titleEn = "Oran → Algiers (Agha)",
            titleAr = "وهران ← الجزائر (آغا)",
            subtitleFr = "Quotidien • Trains 1002, 1004 & Coradia",
            subtitleEn = "Daily • Trains 1002, 1004 & Coradia",
            subtitleAr = "يومي • القطارات 1002، 1004 وكوراديا",
            originStationId = "oran",
            destinationStationId = "agha",
            reverseLineId = "agha_oran",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "agha_annaba",
            titleFr = "Alger (Agha) → Annaba",
            titleEn = "Algiers (Agha) → Annaba",
            titleAr = "الجزائر (آغا) ← عنابة",
            subtitleFr = "Train de nuit • Dim, Mar, Jeu via Constantine",
            subtitleEn = "Night train • Sun, Tue, Thu via Constantine",
            subtitleAr = "قطار ليلي • الأحد، الثلاثاء، الخميس عبر قسنطينة",
            originStationId = "agha",
            destinationStationId = "annaba",
            reverseLineId = "annaba_agha",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "annaba_agha",
            titleFr = "Annaba → Alger (Agha)",
            titleEn = "Annaba → Algiers (Agha)",
            titleAr = "عنابة ← الجزائر (آغا)",
            subtitleFr = "Train de nuit • Lun, Mer, Ven via Constantine",
            subtitleEn = "Night train • Mon, Wed, Fri via Constantine",
            subtitleAr = "قطار ليلي • الإثنين، الأربعاء، الجمعة عبر قسنطينة",
            originStationId = "annaba",
            destinationStationId = "agha",
            reverseLineId = "agha_annaba",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "agha_batna",
            titleFr = "Alger (Agha) → Batna",
            titleEn = "Algiers (Agha) → Batna",
            titleAr = "الجزائر (آغا) ← باتنة",
            subtitleFr = "Quotidien • Via Bouira, BBA & M'Sila",
            subtitleEn = "Daily • Via Bouira, BBA & M'Sila",
            subtitleAr = "يومي • عبر البويرة، برج بوعريريج والمسيلة",
            originStationId = "agha",
            destinationStationId = "batna",
            reverseLineId = "batna_agha",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "batna_agha",
            titleFr = "Batna → Alger (Agha)",
            titleEn = "Batna → Algiers (Agha)",
            titleAr = "باتنة ← الجزائر (آغا)",
            subtitleFr = "Quotidien • Via M'Sila, BBA & Bouira",
            subtitleEn = "Daily • Via M'Sila, BBA & Bouira",
            subtitleAr = "يومي • عبر المسيلة، برج بوعريريج والبويرة",
            originStationId = "batna",
            destinationStationId = "agha",
            reverseLineId = "agha_batna",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "agha_touggourt",
            titleFr = "Alger (Agha) → Touggourt",
            titleEn = "Algiers (Agha) → Touggourt",
            titleAr = "الجزائر (آغا) ← تقرت",
            subtitleFr = "Train de nuit • Sam, Lun, Mer via Biskra",
            subtitleEn = "Night train • Sat, Mon, Wed via Biskra",
            subtitleAr = "قطار ليلي • السبت، الإثنين، الأربعاء عبر بسكرة",
            originStationId = "agha",
            destinationStationId = "touggourt",
            reverseLineId = "touggourt_agha",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "touggourt_agha",
            titleFr = "Touggourt → Alger (Agha)",
            titleEn = "Touggourt → Algiers (Agha)",
            titleAr = "تقرت ← الجزائر (آغا)",
            subtitleFr = "Train de nuit • Dim, Mar, Jeu via Biskra",
            subtitleEn = "Night train • Sun, Tue, Thu via Biskra",
            subtitleAr = "قطار ليلي • الأحد، الثلاثاء، الخميس عبر بسكرة",
            originStationId = "touggourt",
            destinationStationId = "agha",
            reverseLineId = "agha_touggourt",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "agha_bejaia",
            titleFr = "Alger (Agha) → Béjaïa",
            titleEn = "Algiers (Agha) → Béjaïa",
            titleAr = "الجزائر (آغا) ← بجاية",
            subtitleFr = "Quotidien • Via Bouira, Akbou & Sidi Aïch",
            subtitleEn = "Daily • Via Bouira, Akbou & Sidi Aïch",
            subtitleAr = "يومي • عبر البويرة، أقبو وسيدي عيش",
            originStationId = "agha",
            destinationStationId = "bejaia",
            reverseLineId = "bejaia_agha",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "bejaia_agha",
            titleFr = "Béjaïa → Alger (Agha)",
            titleEn = "Béjaïa → Algiers (Agha)",
            titleAr = "بجاية ← الجزائر (آغا)",
            subtitleFr = "Quotidien • Via Sidi Aïch, Akbou & Bouira",
            subtitleEn = "Daily • Via Sidi Aïch, Akbou & Bouira",
            subtitleAr = "يومي • عبر سيدي عيش، أقبو والبويرة",
            originStationId = "bejaia",
            destinationStationId = "agha",
            reverseLineId = "agha_bejaia",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "agha_tebessa",
            titleFr = "Alger (Agha) → Tébessa",
            titleEn = "Algiers (Agha) → Tébessa",
            titleAr = "الجزائر (آغا) ← تبسة",
            subtitleFr = "Train de nuit • Dim, Mar, Jeu via Sétif",
            subtitleEn = "Night train • Sun, Tue, Thu via Sétif",
            subtitleAr = "قطار ليلي • الأحد، الثلاثاء، الخميس عبر سطيف",
            originStationId = "agha",
            destinationStationId = "tebessa",
            reverseLineId = "tebessa_agha",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "tebessa_agha",
            titleFr = "Tébessa → Alger (Agha)",
            titleEn = "Tébessa → Algiers (Agha)",
            titleAr = "تبسة ← الجزائر (آغا)",
            subtitleFr = "Train de nuit • Sam, Lun, Mer via Sétif",
            subtitleEn = "Night train • Sat, Mon, Wed via Sétif",
            subtitleAr = "قطار ليلي • السبت، الإثنين، الأربعاء عبر سطيف",
            originStationId = "tebessa",
            destinationStationId = "agha",
            reverseLineId = "agha_tebessa",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "oran_bechar",
            titleFr = "Oran → Béchar",
            titleEn = "Oran → Béchar",
            titleAr = "وهران ← بشار",
            subtitleFr = "Train de nuit quotidien • Via Sidi Bel Abbès",
            subtitleEn = "Daily night train • Via Sidi Bel Abbès",
            subtitleAr = "قطار ليلي يومي • عبر سيدي بلعباس",
            originStationId = "oran",
            destinationStationId = "bechar",
            reverseLineId = "bechar_oran",
            isEastbound = false,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        ),
        TransitLine(
            id = "bechar_oran",
            titleFr = "Béchar → Oran",
            titleEn = "Béchar → Oran",
            titleAr = "بشار ← وهران",
            subtitleFr = "Train de nuit quotidien • Via Sidi Bel Abbès",
            subtitleEn = "Daily night train • Via Sidi Bel Abbès",
            subtitleAr = "قطار ليلي يومي • عبر سيدي بلعباس",
            originStationId = "bechar",
            destinationStationId = "oran",
            reverseLineId = "oran_bechar",
            isEastbound = true,
            isKabylieBranch = false,
            group = LineGroup.LONG_DISTANCE
        )
    )

    val popularSuggestions: List<RouteSuggestion> = listOf(
        RouteSuggestion("alger", "thenia", "Thénia", "الثنية", tagEn = "Thénia"),
        RouteSuggestion("agha", "aeroport", "Navette 20 min", "قطار المطار 20 د", tagEn = "20-min shuttle"),
        RouteSuggestion("agha", "oran", "Grandes lignes • Coradia", "خطوط كبرى • كوراديا", tagEn = "Long distance • Coradia"),
        RouteSuggestion("agha", "bejaia", "Quotidien", "يومي", tagEn = "Daily"),
        RouteSuggestion("agha", "annaba", "Train de nuit", "قطار ليلي", tagEn = "Night train"),
        RouteSuggestion("agha", "batna", "Quotidien", "يومي", tagEn = "Daily"),
        RouteSuggestion("agha", "touggourt", "Train de nuit • via Biskra", "قطار ليلي • عبر بسكرة", tagEn = "Night train • via Biskra"),
        RouteSuggestion("agha", "tebessa", "Train de nuit • Dim/Mar/Jeu", "قطار ليلي • أحد/ثلاثاء/خميس", tagEn = "Night train • Sun/Tue/Thu"),
        RouteSuggestion("oran", "bechar", "Train de nuit quotidien", "قطار ليلي يومي", tagEn = "Daily night train"),
        RouteSuggestion("alger", "blida", "Banlieue Ouest", "الضاحية الغربية", tagEn = "Western suburbs"),
        RouteSuggestion("agha", "zeralda", "Via Sidi Abdellah", "عبر سيدي عبد الله", tagEn = "Via Sidi Abdellah"),
        RouteSuggestion("agha", "tizi_ouzou", "Direct & corresp.", "مباشر وتحويل", tagEn = "Direct & transfers")
    )

    private fun t(hhmm: String): Int {
        val parts = hhmm.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    private fun stop(stationId: String, dep: String, arr: String = dep): TrainStop =
        TrainStop(stationId = stationId, minutes = t(dep), arrivalMinutes = t(arr))

    // Complete trains transcribed from all 4 official PDFs (19 septembre 2026)
    val allTrains: List<TrainService> = buildList {
        // ============================================================
        // PDF 2: ALGER -> THÉNIA (local & Bouira) + direct Oued Aissi merged below
        // ============================================================
        add(
            TrainService(
                id = "t27", number = "27", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "6:25"), stop("agha", "6:28"), stop("ateliers", "6:31"),
                    stop("hussein_dey", "6:35"), stop("caroubier", "6:38"), stop("el_harrach", "6:41"),
                    stop("oued_smar", "6:46"), stop("bab_ezzouar", "6:49"), stop("dar_el_beida", "6:52"),
                    stop("rouiba", "6:57"), stop("rouiba_ind", "6:59"), stop("reghaia", "7:02"),
                    stop("boudouaou", "7:08"), stop("corso", "7:11"), stop("boumerdes", "7:15"),
                    stop("tidjelabine", "7:19"), stop("thenia", "7:24")
                )
            )
        )
        add(
            TrainService(
                id = "t33", number = "33", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "7:30"), stop("agha", "7:33"), stop("ateliers", "7:37"),
                    stop("hussein_dey", "7:41"), stop("caroubier", "7:44"), stop("el_harrach", "7:47"),
                    stop("oued_smar", "7:53"), stop("bab_ezzouar", "7:56"), stop("dar_el_beida", "8:00"),
                    stop("rouiba", "8:05"), stop("rouiba_ind", "8:07"), stop("reghaia_ind", "8:09"),
                    stop("reghaia", "8:10"), stop("boudouaou", "8:13"), stop("corso", "8:16"),
                    stop("boumerdes", "8:20"), stop("tidjelabine", "8:24"), stop("thenia", "8:29")
                )
            )
        )
        add(
            TrainService(
                id = "t35", number = "35", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "8:30"), stop("agha", "8:33"), stop("ateliers", "8:36"),
                    stop("hussein_dey", "8:40"), stop("caroubier", "8:43"), stop("el_harrach", "8:46"),
                    stop("oued_smar", "8:51"), stop("bab_ezzouar", "8:54"), stop("dar_el_beida", "8:57"),
                    stop("rouiba", "9:02"), stop("rouiba_ind", "9:04"), stop("reghaia_ind", "9:06"),
                    stop("reghaia", "9:07"), stop("boudouaou", "9:13"), stop("corso", "9:16"),
                    stop("boumerdes", "9:20"), stop("tidjelabine", "9:24"), stop("thenia", "9:29")
                )
            )
        )
        add(
            TrainService(
                id = "t41", number = "41", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "9:45"), stop("agha", "9:48"), stop("ateliers", "9:51"),
                    stop("hussein_dey", "9:55"), stop("caroubier", "9:58"), stop("el_harrach", "10:01"),
                    stop("oued_smar", "10:06"), stop("bab_ezzouar", "10:09"), stop("dar_el_beida", "10:12"),
                    stop("rouiba", "10:17"), stop("reghaia", "10:22"), stop("boudouaou", "10:28"),
                    stop("corso", "10:31"), stop("boumerdes", "10:35"), stop("tidjelabine", "10:39"),
                    stop("thenia", "10:44")
                )
            )
        )
        add(
            TrainService(
                id = "t47", number = "47", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "11:20"), stop("agha", "11:23"), stop("ateliers", "11:26"),
                    stop("hussein_dey", "11:30"), stop("caroubier", "11:33"), stop("el_harrach", "11:36"),
                    stop("oued_smar", "11:41"), stop("bab_ezzouar", "11:44"), stop("dar_el_beida", "11:47"),
                    stop("rouiba", "11:52"), stop("rouiba_ind", "11:54"), stop("reghaia", "11:57"),
                    stop("boudouaou", "12:03"), stop("corso", "12:06"), stop("boumerdes", "12:10"),
                    stop("tidjelabine", "12:14"), stop("thenia", "12:19")
                )
            )
        )
        add(
            TrainService(
                id = "t51", number = "51", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "12:35"), stop("agha", "12:38"), stop("ateliers", "12:42"),
                    stop("hussein_dey", "12:46"), stop("caroubier", "12:49"), stop("el_harrach", "12:52"),
                    stop("oued_smar", "12:58"), stop("bab_ezzouar", "13:01"), stop("dar_el_beida", "13:05"),
                    stop("rouiba", "13:10"), stop("rouiba_ind", "13:12"), stop("reghaia_ind", "13:14"),
                    stop("reghaia", "13:15"), stop("boudouaou", "13:21"), stop("corso", "13:24"),
                    stop("boumerdes", "13:28"), stop("tidjelabine", "13:32"), stop("thenia", "13:37")
                )
            )
        )
        add(
            TrainService(
                id = "t57", number = "57", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "14:00"), stop("agha", "14:03"), stop("ateliers", "14:06"),
                    stop("hussein_dey", "14:10"), stop("caroubier", "14:13"), stop("el_harrach", "14:16"),
                    stop("oued_smar", "14:21"), stop("bab_ezzouar", "14:24"), stop("dar_el_beida", "14:27"),
                    stop("rouiba", "14:32"), stop("reghaia", "14:37"), stop("boudouaou", "14:43"),
                    stop("corso", "14:46"), stop("boumerdes", "14:50"), stop("tidjelabine", "14:54"),
                    stop("thenia", "14:59")
                )
            )
        )
        add(
            TrainService(
                id = "t61", number = "61", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "15:05"), stop("agha", "15:08"), stop("ateliers", "15:12"),
                    stop("hussein_dey", "15:16"), stop("caroubier", "15:19"), stop("el_harrach", "15:22"),
                    stop("oued_smar", "15:28"), stop("bab_ezzouar", "15:31"), stop("dar_el_beida", "15:35"),
                    stop("rouiba", "15:40"), stop("rouiba_ind", "15:42"), stop("reghaia_ind", "15:44"),
                    stop("reghaia", "15:45"), stop("boudouaou", "15:51"), stop("corso", "15:54"),
                    stop("boumerdes", "15:58"), stop("tidjelabine", "16:02"), stop("thenia", "16:07")
                )
            )
        )
        add(
            TrainService(
                id = "t67", number = "67", rule = OperatingRule.DAILY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "16:05"), stop("agha", "16:08"), stop("ateliers", "16:11"),
                    stop("hussein_dey", "16:15"), stop("caroubier", "16:18"), stop("el_harrach", "16:21"),
                    stop("oued_smar", "16:26"), stop("bab_ezzouar", "16:29"), stop("dar_el_beida", "16:32"),
                    stop("rouiba", "16:37"), stop("rouiba_ind", "16:39"), stop("reghaia_ind", "16:41"),
                    stop("reghaia", "16:42"), stop("boudouaou", "16:48"), stop("corso", "16:51"),
                    stop("boumerdes", "16:55"), stop("tidjelabine", "16:59"), stop("thenia", "17:04")
                )
            )
        )
        add(
            TrainService(
                id = "t15", number = "15", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Agha", destinationLabel = "Bouira",
                noteFr = "Train régional direct Agha → Bouira (arrêt à Thénia à 17:43)",
                stops = listOf(
                    stop("agha", "16:48"), stop("el_harrach", "16:59"), stop("dar_el_beida", "17:08"),
                    stop("rouiba", "17:14"), stop("reghaia", "17:21"), stop("boumerdes", "17:33"),
                    stop("thenia", "17:43")
                )
            )
        )
        add(
            TrainService(
                id = "t71", number = "71", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "17:05"), stop("agha", "17:08"), stop("ateliers", "17:12"),
                    stop("hussein_dey", "17:16"), stop("caroubier", "17:19"), stop("el_harrach", "17:22"),
                    stop("oued_smar", "17:28"), stop("bab_ezzouar", "17:31"), stop("dar_el_beida", "17:35"),
                    stop("rouiba", "17:40"), stop("rouiba_ind", "17:42"), stop("reghaia_ind", "17:44"),
                    stop("reghaia", "17:45"), stop("boudouaou", "17:51"), stop("corso", "17:54"),
                    stop("boumerdes", "17:58"), stop("tidjelabine", "18:02"), stop("thenia", "18:07")
                )
            )
        )
        add(
            TrainService(
                id = "t73", number = "73", rule = OperatingRule.FRIDAY_ONLY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "17:40"), stop("agha", "17:43"), stop("ateliers", "17:46"),
                    stop("hussein_dey", "17:50"), stop("caroubier", "17:53"), stop("el_harrach", "17:56"),
                    stop("oued_smar", "18:02"), stop("bab_ezzouar", "18:05"), stop("dar_el_beida", "18:09"),
                    stop("rouiba", "18:14"), stop("rouiba_ind", "18:16"), stop("reghaia_ind", "18:18"),
                    stop("reghaia", "18:19"), stop("boudouaou", "18:25"), stop("corso", "18:28"),
                    stop("boumerdes", "18:32"), stop("tidjelabine", "18:36"), stop("thenia", "18:41")
                )
            )
        )
        add(
            TrainService(
                id = "t75_w", number = "75", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "18:05"), stop("agha", "18:08"), stop("ateliers", "18:12"),
                    stop("hussein_dey", "18:16"), stop("caroubier", "18:19"), stop("el_harrach", "18:22"),
                    stop("oued_smar", "18:28"), stop("bab_ezzouar", "18:31"), stop("dar_el_beida", "18:35"),
                    stop("rouiba", "18:40"), stop("reghaia", "18:45"), stop("boudouaou", "18:51"),
                    stop("corso", "18:54"), stop("boumerdes", "18:58"), stop("tidjelabine", "19:02"),
                    stop("thenia", "19:07")
                )
            )
        )
        add(
            TrainService(
                id = "t75_f", number = "75", rule = OperatingRule.FRIDAY_ONLY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "18:30"), stop("agha", "18:33"), stop("ateliers", "18:36"),
                    stop("hussein_dey", "18:40"), stop("caroubier", "18:43"), stop("el_harrach", "18:46"),
                    stop("oued_smar", "18:51"), stop("bab_ezzouar", "18:54"), stop("dar_el_beida", "18:57"),
                    stop("rouiba", "19:02"), stop("rouiba_ind", "19:04"), stop("reghaia_ind", "19:06"),
                    stop("reghaia", "19:07"), stop("boudouaou", "19:13"), stop("corso", "19:16"),
                    stop("boumerdes", "19:20"), stop("tidjelabine", "19:24"), stop("thenia", "19:29")
                )
            )
        )
        add(
            TrainService(
                id = "t77", number = "77", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Réghaia",
                noteFr = "Terminus Réghaia",
                stops = listOf(
                    stop("alger", "18:40"), stop("agha", "18:43"), stop("ateliers", "18:46"),
                    stop("hussein_dey", "18:50"), stop("caroubier", "18:53"), stop("el_harrach", "18:56"),
                    stop("oued_smar", "19:02"), stop("bab_ezzouar", "19:05"), stop("dar_el_beida", "19:09"),
                    stop("rouiba", "19:14"), stop("rouiba_ind", "19:16"), stop("reghaia_ind", "19:18"),
                    stop("reghaia", "19:19")
                )
            )
        )
        add(
            TrainService(
                id = "t79", number = "79", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "alger_thenia", originLabel = "Alger", destinationLabel = "Thénia",
                stops = listOf(
                    stop("alger", "19:00"), stop("agha", "19:03"), stop("ateliers", "19:06"),
                    stop("hussein_dey", "19:10"), stop("caroubier", "19:13"), stop("el_harrach", "19:16"),
                    stop("oued_smar", "19:22"), stop("bab_ezzouar", "19:25"), stop("dar_el_beida", "19:29"),
                    stop("rouiba", "19:34"), stop("rouiba_ind", "19:36"), stop("reghaia_ind", "19:38"),
                    stop("reghaia", "19:39"), stop("boudouaou", "19:45"), stop("corso", "19:48"),
                    stop("boumerdes", "19:52"), stop("tidjelabine", "19:56"), stop("thenia", "20:01")
                )
            )
        )

        // ============================================================
        // PDF 1: THÉNIA / AGHA -> OUED AISSI
        // ============================================================
        add(
            TrainService(
                id = "t103", number = "103", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "5:15"), stop("si_mustapha", "5:19"), stop("isser", "5:22"),
                    stop("bordj_menaiel", "5:26"), stop("naciria", "5:33"), stop("tadmait", "5:38"),
                    stop("draa_ben_khedda", "5:42"), stop("boukhalfa", "5:47"), stop("tizi_ouzou", "5:50"),
                    stop("kef_naadja", "6:01"), stop("oued_aissi_univ", "6:06"), stop("oued_aissi", "6:09")
                )
            )
        )
        add(
            TrainService(
                id = "tB133", number = "B133", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "6:25"), stop("si_mustapha", "6:29"), stop("isser", "6:34"),
                    stop("bordj_menaiel", "6:39"), stop("naciria", "6:46"), stop("tadmait", "6:52"),
                    stop("draa_ben_khedda", "6:57"), stop("boukhalfa", "7:03"), stop("tizi_ouzou", "7:07"),
                    stop("kef_naadja", "7:11"), stop("oued_aissi_univ", "7:16"), stop("oued_aissi", "7:19")
                )
            )
        )
        add(
            TrainService(
                id = "t105", number = "105", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Agha", destinationLabel = "Oued Aissi",
                noteFr = "Direct Agha → Oued Aissi (correspondance / arrêt Thénia 07:29 – 07:32)",
                stops = listOf(
                    stop("agha", "6:45"), stop("el_harrach", "6:52"), stop("dar_el_beida", "7:01"),
                    stop("rouiba", "7:05"), stop("reghaia", "7:10"), stop("boumerdes", "7:21"),
                    stop("thenia", dep = "7:32", arr = "7:29"),
                    stop("si_mustapha", "7:36"), stop("isser", "7:40"), stop("bordj_menaiel", "7:45"),
                    stop("naciria", "7:52"), stop("tadmait", "7:58"), stop("draa_ben_khedda", "8:03"),
                    stop("boukhalfa", "8:07"), stop("tizi_ouzou", "8:11"), stop("kef_naadja", "8:15"),
                    stop("oued_aissi_univ", "8:20"), stop("oued_aissi", "8:23")
                )
            )
        )
        add(
            TrainService(
                id = "tB135", number = "B135", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "9:20"), stop("si_mustapha", "9:24"), stop("isser", "9:28"),
                    stop("bordj_menaiel", "9:33"), stop("naciria", "9:40"), stop("tadmait", "9:46"),
                    stop("draa_ben_khedda", "9:51"), stop("boukhalfa", "9:56"), stop("tizi_ouzou", "10:00"),
                    stop("kef_naadja", "10:04"), stop("oued_aissi_univ", "10:09"), stop("oued_aissi", "10:12")
                )
            )
        )
        add(
            TrainService(
                id = "tB137", number = "B137", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "11:05"), stop("si_mustapha", "11:09"), stop("isser", "11:13"),
                    stop("bordj_menaiel", "11:18"), stop("naciria", "11:30"), stop("tadmait", "11:36"),
                    stop("draa_ben_khedda", "11:41"), stop("boukhalfa", "11:45"), stop("tizi_ouzou", "11:49"),
                    stop("kef_naadja", "11:53"), stop("oued_aissi_univ", "11:58"), stop("oued_aissi", "12:01")
                )
            )
        )
        add(
            TrainService(
                id = "tB139", number = "B139", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "12:05"), stop("si_mustapha", "12:09"), stop("isser", "12:13"),
                    stop("bordj_menaiel", "12:18"), stop("naciria", "12:25"), stop("tadmait", "12:31"),
                    stop("draa_ben_khedda", "12:36"), stop("boukhalfa", "12:44"), stop("tizi_ouzou", "12:48"),
                    stop("kef_naadja", "12:52"), stop("oued_aissi_univ", "12:57"), stop("oued_aissi", "13:00")
                )
            )
        )
        add(
            TrainService(
                id = "tB141", number = "B141", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "13:45"), stop("si_mustapha", "13:49"), stop("isser", "13:53"),
                    stop("bordj_menaiel", "13:58"), stop("naciria", "14:05"), stop("tadmait", "14:11"),
                    stop("draa_ben_khedda", "14:16"), stop("boukhalfa", "14:24"), stop("tizi_ouzou", "14:28"),
                    stop("kef_naadja", "14:32"), stop("oued_aissi_univ", "14:37"), stop("oued_aissi", "14:40")
                )
            )
        )
        add(
            TrainService(
                id = "tB143", number = "B143", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "15:05"), stop("si_mustapha", "15:09"), stop("isser", "15:13"),
                    stop("bordj_menaiel", "15:18"), stop("naciria", "15:25"), stop("tadmait", "15:31"),
                    stop("draa_ben_khedda", "15:36"), stop("boukhalfa", "15:44"), stop("tizi_ouzou", "15:48"),
                    stop("kef_naadja", "15:52"), stop("oued_aissi_univ", "15:57"), stop("oued_aissi", "16:00")
                )
            )
        )
        add(
            TrainService(
                id = "tB145", number = "B145", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Thénia", destinationLabel = "Oued Aissi",
                stops = listOf(
                    stop("thenia", "16:10"), stop("si_mustapha", "16:14"), stop("isser", "16:18"),
                    stop("bordj_menaiel", "16:23"), stop("naciria", "16:30"), stop("tadmait", "16:36"),
                    stop("draa_ben_khedda", "16:41"), stop("boukhalfa", "16:49"), stop("tizi_ouzou", "16:53"),
                    stop("kef_naadja", "16:57"), stop("oued_aissi_univ", "17:02"), stop("oued_aissi", "17:05")
                )
            )
        )
        add(
            TrainService(
                id = "t119", number = "119", rule = OperatingRule.DAILY,
                lineId = "thenia_oued_aissi", originLabel = "Agha", destinationLabel = "Oued Aissi",
                noteFr = "Direct Agha → Oued Aissi • Agha 16:21 (fiche Alger–Thénia) / 16:24 (fiche Oued Aissi)",
                stops = listOf(
                    stop("agha", "16:24"), stop("el_harrach", "16:31"), stop("dar_el_beida", "16:40"),
                    stop("rouiba", "16:44"), stop("reghaia", "16:49"), stop("boumerdes", "17:00"),
                    stop("thenia", dep = "17:12", arr = "17:09"),
                    stop("si_mustapha", "17:16"), stop("isser", "17:20"), stop("bordj_menaiel", "17:25"),
                    stop("naciria", "17:32"), stop("tadmait", "17:38"), stop("draa_ben_khedda", "17:43"),
                    stop("boukhalfa", "17:47"), stop("tizi_ouzou", "17:51"), stop("kef_naadja", "17:55"),
                    stop("oued_aissi_univ", "18:00"), stop("oued_aissi", "18:03")
                )
            )
        )
        add(
            TrainService(
                id = "t121", number = "121", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_oued_aissi", originLabel = "Agha", destinationLabel = "Oued Aissi",
                noteFr = "Direct Agha → Oued Aissi • Agha 17:33 (fiche Alger–Thénia) / 17:35 (fiche Oued Aissi)",
                stops = listOf(
                    stop("agha", "17:35"), stop("el_harrach", "17:44"), stop("dar_el_beida", "17:53"),
                    stop("rouiba", "17:57"), stop("reghaia", "18:02"), stop("boumerdes", "18:13"),
                    stop("thenia", dep = "18:22", arr = "18:21"),
                    stop("si_mustapha", "18:26"), stop("isser", "18:30"), stop("bordj_menaiel", "18:35"),
                    stop("naciria", "18:42"), stop("tadmait", "18:48"), stop("draa_ben_khedda", "18:53"),
                    stop("boukhalfa", "18:57"), stop("tizi_ouzou", "19:01"), stop("kef_naadja", "19:05"),
                    stop("oued_aissi_univ", "19:10"), stop("oued_aissi", "19:13")
                )
            )
        )

        // ============================================================
        // PDF 3: THÉNIA -> ALGER (local & Bouira) + direct Oued Aissi merged below
        // ============================================================
        add(
            TrainService(
                id = "t22", number = "22", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "6:00"), stop("tidjelabine", "6:04"), stop("boumerdes", "6:08"),
                    stop("corso", "6:12"), stop("boudouaou", "6:15"), stop("reghaia", "6:21"),
                    stop("reghaia_ind", "6:23"), stop("rouiba_ind", "6:25"), stop("rouiba", "6:26"),
                    stop("dar_el_beida", "6:32"), stop("bab_ezzouar", "6:35"), stop("oued_smar", "6:39"),
                    stop("el_harrach", "6:44"), stop("caroubier", "6:47"), stop("hussein_dey", "6:50"),
                    stop("ateliers", "6:54"), stop("agha", "6:57"), stop("alger", "7:02")
                )
            )
        )
        add(
            TrainService(
                id = "t24", number = "24", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_alger", originLabel = "Réghaia", destinationLabel = "Alger",
                noteFr = "Départ de Réghaia",
                stops = listOf(
                    stop("reghaia", "6:50"), stop("reghaia_ind", "6:52"), stop("rouiba_ind", "6:55"),
                    stop("rouiba", "6:56"), stop("dar_el_beida", "7:02"), stop("bab_ezzouar", "7:05"),
                    stop("oued_smar", "7:09"), stop("el_harrach", "7:14"), stop("caroubier", "7:17"),
                    stop("hussein_dey", "7:20"), stop("ateliers", "7:24"), stop("agha", "7:27"),
                    stop("alger", "7:32")
                )
            )
        )
        add(
            TrainService(
                id = "t28", number = "28", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "6:45"), stop("tidjelabine", "6:49"), stop("boumerdes", "6:53"),
                    stop("corso", "6:58"), stop("boudouaou", "7:01"), stop("reghaia", "7:07"),
                    stop("reghaia_ind", "7:09"), stop("rouiba_ind", "7:11"), stop("rouiba", "7:12"),
                    stop("dar_el_beida", "7:18"), stop("bab_ezzouar", "7:21"), stop("oued_smar", "7:24"),
                    stop("el_harrach", "7:29"), stop("caroubier", "7:32"), stop("hussein_dey", "7:35"),
                    stop("ateliers", "7:39"), stop("agha", "7:42"), stop("alger", "7:47")
                )
            )
        )
        add(
            TrainService(
                id = "t12", number = "12", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_alger", originLabel = "Bouira", destinationLabel = "Agha",
                noteFr = "Train régional en provenance de Bouira",
                stops = listOf(
                    stop("thenia", "7:00"), stop("boumerdes", "7:08"), stop("reghaia", "7:18"),
                    stop("rouiba", "7:24"), stop("dar_el_beida", "7:30"), stop("el_harrach", "7:38"),
                    stop("agha", "7:48")
                )
            )
        )
        add(
            TrainService(
                id = "t34", number = "34", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "8:05"), stop("tidjelabine", "8:09"), stop("boumerdes", "8:13"),
                    stop("corso", "8:17"), stop("boudouaou", "8:20"), stop("reghaia", "8:26"),
                    stop("reghaia_ind", "8:28"), stop("rouiba_ind", "8:30"), stop("rouiba", "8:31"),
                    stop("dar_el_beida", "8:37"), stop("bab_ezzouar", "8:40"), stop("oued_smar", "8:43"),
                    stop("el_harrach", "8:48"), stop("caroubier", "8:51"), stop("hussein_dey", "8:54"),
                    stop("ateliers", "8:58"), stop("agha", "9:01"), stop("alger", "9:05")
                )
            )
        )
        add(
            TrainService(
                id = "t40", number = "40", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "9:25"), stop("tidjelabine", "9:29"), stop("boumerdes", "9:33"),
                    stop("corso", "9:37"), stop("boudouaou", "9:40"), stop("reghaia", "9:46"),
                    stop("rouiba", "9:51"), stop("dar_el_beida", "9:57"), stop("bab_ezzouar", "10:00"),
                    stop("oued_smar", "10:03"), stop("el_harrach", "10:08"), stop("caroubier", "10:12"),
                    stop("hussein_dey", "10:15"), stop("ateliers", "10:19"), stop("agha", "10:22"),
                    stop("alger", "10:27")
                )
            )
        )
        add(
            TrainService(
                id = "t44", number = "44", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "10:35"), stop("tidjelabine", "10:39"), stop("boumerdes", "10:43"),
                    stop("corso", "10:47"), stop("boudouaou", "10:50"), stop("reghaia", "10:56"),
                    stop("rouiba", "11:01"), stop("dar_el_beida", "11:07"), stop("bab_ezzouar", "11:10"),
                    stop("oued_smar", "11:13"), stop("el_harrach", "11:23"), stop("caroubier", "11:27"),
                    stop("hussein_dey", "11:30"), stop("ateliers", "11:34"), stop("agha", "11:37"),
                    stop("alger", "11:42")
                )
            )
        )
        add(
            TrainService(
                id = "t46", number = "46", rule = OperatingRule.FRIDAY_ONLY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "11:00"), stop("tidjelabine", "11:04"), stop("boumerdes", "11:08"),
                    stop("corso", "11:12"), stop("boudouaou", "11:15"), stop("reghaia", "11:21"),
                    stop("rouiba", "11:26"), stop("dar_el_beida", "11:32"), stop("bab_ezzouar", "11:35"),
                    stop("oued_smar", "11:39"), stop("el_harrach", "11:44"), stop("caroubier", "11:47"),
                    stop("hussein_dey", "11:50"), stop("ateliers", "11:54"), stop("agha", "11:57"),
                    stop("alger", "12:02")
                )
            )
        )
        add(
            TrainService(
                id = "t50", number = "50", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "12:00"), stop("tidjelabine", "12:04"), stop("boumerdes", "12:08"),
                    stop("corso", "12:12"), stop("boudouaou", "12:15"), stop("reghaia", "12:21"),
                    stop("rouiba", "12:26"), stop("dar_el_beida", "12:32"), stop("bab_ezzouar", "12:35"),
                    stop("oued_smar", "12:39"), stop("el_harrach", "12:44"), stop("caroubier", "12:48"),
                    stop("hussein_dey", "12:51"), stop("ateliers", "12:55"), stop("agha", "12:58"),
                    stop("alger", "13:03")
                )
            )
        )
        add(
            TrainService(
                id = "t56", number = "56", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "13:30"), stop("tidjelabine", "13:34"), stop("boumerdes", "13:38"),
                    stop("corso", "13:42"), stop("boudouaou", "13:45"), stop("reghaia", "13:51"),
                    stop("rouiba", "13:56"), stop("dar_el_beida", "14:02"), stop("bab_ezzouar", "14:05"),
                    stop("oued_smar", "14:08"), stop("el_harrach", "14:13"), stop("caroubier", "14:17"),
                    stop("hussein_dey", "14:20"), stop("ateliers", "14:24"), stop("agha", "14:27"),
                    stop("alger", "14:32")
                )
            )
        )
        add(
            TrainService(
                id = "t58", number = "58", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "14:15"), stop("tidjelabine", "14:19"), stop("boumerdes", "14:23"),
                    stop("corso", "14:27"), stop("boudouaou", "14:30"), stop("reghaia", "14:36"),
                    stop("rouiba", "14:41"), stop("dar_el_beida", "14:47"), stop("bab_ezzouar", "14:50"),
                    stop("oued_smar", "14:53"), stop("el_harrach", "14:58"), stop("caroubier", "15:02"),
                    stop("hussein_dey", "15:05"), stop("ateliers", "15:09"), stop("agha", "15:12"),
                    stop("alger", "15:17")
                )
            )
        )
        add(
            TrainService(
                id = "t62", number = "62", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "15:35"), stop("tidjelabine", "15:39"), stop("boumerdes", "15:43"),
                    stop("corso", "15:47"), stop("boudouaou", "15:50"), stop("reghaia", "15:56"),
                    stop("reghaia_ind", "15:58"), stop("rouiba_ind", "16:00"), stop("rouiba", "16:01"),
                    stop("dar_el_beida", "16:07"), stop("bab_ezzouar", "16:10"), stop("oued_smar", "16:13"),
                    stop("el_harrach", "16:23"), stop("caroubier", "16:27"), stop("hussein_dey", "16:30"),
                    stop("ateliers", "16:34"), stop("agha", "16:37"), stop("alger", "16:42")
                )
            )
        )
        add(
            TrainService(
                id = "t66", number = "66", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "16:35"), stop("tidjelabine", "16:39"), stop("boumerdes", "16:43"),
                    stop("corso", "16:47"), stop("boudouaou", "16:50"), stop("reghaia", "16:56"),
                    stop("reghaia_ind", "16:58"), stop("rouiba_ind", "17:00"), stop("rouiba", "17:01"),
                    stop("dar_el_beida", "17:07"), stop("bab_ezzouar", "17:10"), stop("oued_smar", "17:13"),
                    stop("el_harrach", "17:23"), stop("caroubier", "17:27"), stop("hussein_dey", "17:30"),
                    stop("ateliers", "17:34"), stop("agha", "17:37"), stop("alger", "17:42")
                )
            )
        )
        add(
            TrainService(
                id = "t74", number = "74", rule = OperatingRule.DAILY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "17:45"), stop("tidjelabine", "17:49"), stop("boumerdes", "17:53"),
                    stop("corso", "17:57"), stop("boudouaou", "18:00"), stop("reghaia", "18:06"),
                    stop("rouiba", "18:11"), stop("dar_el_beida", "18:17"), stop("bab_ezzouar", "18:20"),
                    stop("oued_smar", "18:23"), stop("el_harrach", "18:28"), stop("caroubier", "18:32"),
                    stop("hussein_dey", "18:35"), stop("ateliers", "18:39"), stop("agha", "18:42"),
                    stop("alger", "18:46")
                )
            )
        )
        add(
            TrainService(
                id = "t78", number = "78", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "thenia_alger", originLabel = "Thénia", destinationLabel = "Alger",
                stops = listOf(
                    stop("thenia", "18:50"), stop("tidjelabine", "18:54"), stop("boumerdes", "18:58"),
                    stop("corso", "19:02"), stop("boudouaou", "19:05"), stop("reghaia", "19:11"),
                    stop("rouiba", "19:16"), stop("dar_el_beida", "19:22"), stop("bab_ezzouar", "19:25"),
                    stop("oued_smar", "19:28"), stop("el_harrach", "19:33"), stop("caroubier", "19:36"),
                    stop("hussein_dey", "19:39"), stop("ateliers", "19:43"), stop("agha", "19:46"),
                    stop("alger", "19:51")
                )
            )
        )

        // ============================================================
        // PDF 4: OUED AISSI -> THÉNIA / AGHA
        // ============================================================
        add(
            TrainService(
                id = "tB114", number = "B114", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Agha",
                noteFr = "Direct Oued Aissi → Agha • arrêt Bab Ezzouar 06:53 (fiche Thénia–Alger)",
                stops = listOf(
                    stop("oued_aissi", "5:30"), stop("oued_aissi_univ", "5:32"), stop("kef_naadja", "5:37"),
                    stop("tizi_ouzou", "5:41"), stop("boukhalfa", "5:45"), stop("draa_ben_khedda", "5:49"),
                    stop("tadmait", "5:54"), stop("naciria", "6:00"), stop("bordj_menaiel", "6:07"),
                    stop("isser", "6:13"), stop("si_mustapha", "6:17"),
                    stop("thenia", dep = "6:23", arr = "6:21"),
                    stop("boumerdes", "6:29"), stop("reghaia", "6:39"), stop("rouiba", "6:45"),
                    stop("dar_el_beida", "6:51"), stop("bab_ezzouar", "6:53"),
                    stop("el_harrach", "7:00"), stop("agha", "7:10")
                )
            )
        )
        add(
            TrainService(
                id = "t104", number = "104", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Agha",
                noteFr = "Direct Oued Aissi → Agha • arrêt Bab Ezzouar 08:04 (fiche Thénia–Alger)",
                stops = listOf(
                    stop("oued_aissi", "6:40"), stop("oued_aissi_univ", "6:42"), stop("kef_naadja", "6:47"),
                    stop("tizi_ouzou", "6:51"), stop("boukhalfa", "6:55"), stop("draa_ben_khedda", "6:58"),
                    stop("tadmait", "7:03"), stop("naciria", "7:09"), stop("bordj_menaiel", "7:16"),
                    stop("isser", "7:21"), stop("si_mustapha", "7:25"),
                    stop("thenia", dep = "7:34", arr = "7:30"),
                    stop("boumerdes", "7:40"), stop("reghaia", "7:50"), stop("rouiba", "7:56"),
                    stop("dar_el_beida", "8:02"), stop("bab_ezzouar", "8:04"),
                    stop("el_harrach", "8:10"), stop("agha", "8:20")
                )
            )
        )
        add(
            TrainService(
                id = "tB134", number = "B134", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "7:40"), stop("oued_aissi_univ", "7:42"), stop("kef_naadja", "7:47"),
                    stop("tizi_ouzou", "7:51"), stop("boukhalfa", "7:55"), stop("draa_ben_khedda", "7:59"),
                    stop("tadmait", "8:09"), stop("naciria", "8:15"), stop("bordj_menaiel", "8:22"),
                    stop("isser", "8:28"), stop("si_mustapha", "8:32"), stop("thenia", "8:37")
                )
            )
        )
        add(
            TrainService(
                id = "tB136", number = "B136", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "9:30"), stop("oued_aissi_univ", "9:32"), stop("kef_naadja", "9:37"),
                    stop("tizi_ouzou", "9:41"), stop("boukhalfa", "9:45"), stop("draa_ben_khedda", "9:49"),
                    stop("tadmait", "9:57"), stop("naciria", "10:03"), stop("bordj_menaiel", "10:08"),
                    stop("isser", "10:14"), stop("si_mustapha", "10:18"), stop("thenia", "10:23")
                )
            )
        )
        add(
            TrainService(
                id = "tB138", number = "B138", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "10:45"), stop("oued_aissi_univ", "10:47"), stop("kef_naadja", "10:52"),
                    stop("tizi_ouzou", "10:56"), stop("boukhalfa", "11:00"), stop("draa_ben_khedda", "11:04"),
                    stop("tadmait", "11:09"), stop("naciria", "11:15"), stop("bordj_menaiel", "11:22"),
                    stop("isser", "11:28"), stop("si_mustapha", "11:32"), stop("thenia", "11:37")
                )
            )
        )
        add(
            TrainService(
                id = "tB140", number = "B140", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "12:20"), stop("oued_aissi_univ", "12:22"), stop("kef_naadja", "12:27"),
                    stop("tizi_ouzou", "12:31"), stop("boukhalfa", "12:35"), stop("draa_ben_khedda", "12:39"),
                    stop("tadmait", "12:44"), stop("naciria", "12:50"), stop("bordj_menaiel", "12:57"),
                    stop("isser", "13:03"), stop("si_mustapha", "13:07"), stop("thenia", "13:12")
                )
            )
        )
        add(
            TrainService(
                id = "tB142", number = "B142", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "13:35"), stop("oued_aissi_univ", "13:37"), stop("kef_naadja", "13:42"),
                    stop("tizi_ouzou", "13:46"), stop("boukhalfa", "13:50"), stop("draa_ben_khedda", "13:54"),
                    stop("tadmait", "14:07"), stop("naciria", "14:13"), stop("bordj_menaiel", "14:20"),
                    stop("isser", "14:26"), stop("si_mustapha", "14:30"), stop("thenia", "14:35")
                )
            )
        )
        add(
            TrainService(
                id = "tB144", number = "B144", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "14:55"), stop("oued_aissi_univ", "14:57"), stop("kef_naadja", "15:02"),
                    stop("tizi_ouzou", "15:06"), stop("boukhalfa", "15:10"), stop("draa_ben_khedda", "15:14"),
                    stop("tadmait", "15:19"), stop("naciria", "15:25"), stop("bordj_menaiel", "15:32"),
                    stop("isser", "15:38"), stop("si_mustapha", "15:42"), stop("thenia", "15:47")
                )
            )
        )
        add(
            TrainService(
                id = "t118", number = "118", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Agha",
                noteFr = "Direct Oued Aissi → Agha",
                stops = listOf(
                    stop("oued_aissi", "16:20"), stop("oued_aissi_univ", "16:22"), stop("kef_naadja", "16:27"),
                    stop("tizi_ouzou", "16:31"), stop("boukhalfa", "16:35"), stop("draa_ben_khedda", "16:39"),
                    stop("tadmait", "16:44"), stop("naciria", "16:50"), stop("bordj_menaiel", "16:57"),
                    stop("isser", "17:02"), stop("si_mustapha", "17:06"),
                    stop("thenia", "17:11"),
                    stop("boumerdes", "17:19"), stop("reghaia", "17:29"), stop("rouiba", "17:35"),
                    stop("dar_el_beida", "17:39"), stop("el_harrach", "17:48"), stop("agha", "17:58")
                )
            )
        )
        add(
            TrainService(
                id = "tB146", number = "B146", rule = OperatingRule.DAILY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "17:35"), stop("oued_aissi_univ", "17:37"), stop("kef_naadja", "17:42"),
                    stop("tizi_ouzou", "17:46"), stop("boukhalfa", "17:56"), stop("draa_ben_khedda", "18:00"),
                    stop("tadmait", "18:05"), stop("naciria", "18:10"), stop("bordj_menaiel", "18:16"),
                    stop("isser", "18:21"), stop("si_mustapha", "18:25"), stop("thenia", "18:32")
                )
            )
        )
        add(
            TrainService(
                id = "t120", number = "120", rule = OperatingRule.EXCEPT_FRIDAY,
                lineId = "oued_aissi_thenia", originLabel = "Oued Aissi", destinationLabel = "Thénia",
                stops = listOf(
                    stop("oued_aissi", "18:30"), stop("oued_aissi_univ", "18:32"), stop("kef_naadja", "18:37"),
                    stop("tizi_ouzou", "18:41"), stop("boukhalfa", "18:45"), stop("draa_ben_khedda", "18:49"),
                    stop("tadmait", "18:59"), stop("naciria", "19:05"), stop("bordj_menaiel", "19:12"),
                    stop("isser", "19:17"), stop("si_mustapha", "19:21"), stop("thenia", "19:26")
                )
            )
        )
        addAll(SntfWestScheduleData.allWestAndAirportTrains)
        addAll(SntfLongDistanceData.longDistanceTrains)
    }

    /**
     * Trains belonging to a line sheet (including cross-corridor directs that traverse the line).
     */
    fun trainsForLine(lineId: String, dayFilter: DayFilter): List<TrainService> {
        val matching = when (lineId) {
            "alger_thenia" -> allTrains.filter { tr ->
                tr.lineId == "alger_thenia" || tr.id in setOf(
                    "t105", "t119", "t121",
                    "gl_agha_touggourt", "gl_agha_annaba", "gl_agha_tebessa"
                )
            }
            "thenia_alger" -> allTrains.filter { tr ->
                tr.lineId == "thenia_alger" || tr.id in setOf(
                    "tB114", "t104", "t118",
                    "gl_touggourt_agha", "gl_annaba_agha", "gl_tebessa_agha"
                )
            }
            "alger_el_affroun" -> allTrains.filter { tr ->
                tr.lineId == "alger_el_affroun" || tr.id in setOf("gl_1001", "gl_1003")
            }
            "el_affroun_alger" -> allTrains.filter { tr ->
                tr.lineId == "el_affroun_alger" || tr.id in setOf("gl_1002", "gl_1004")
            }
            else -> allTrains.filter { it.lineId == lineId }
        }
        return matching
            .filter { it.rule.runsOn(dayFilter) }
            .sortedBy { it.stops.first().minutes }
    }

    fun stationsForLine(lineId: String): List<Station> = when (lineId) {
        "alger_thenia" -> stations.filter { it.orderIndex in 0..17 }
        "thenia_alger" -> stations.filter { it.orderIndex in 0..17 }.reversed()
        "thenia_oued_aissi" -> stations.filter { it.orderIndex in 17..28 }
        "oued_aissi_thenia" -> stations.filter { it.orderIndex in 17..28 }.reversed()
        "alger_el_affroun" -> listOf(
            "alger", "agha", "ateliers", "hussein_dey", "caroubier", "el_harrach",
            "gue_de_constantine", "ain_naadja", "baba_ali", "birtouta",
            "boufarik", "beni_mered", "blida", "chiffa", "mouzaia", "el_affroun"
        ).map { station(it) }
        "el_affroun_alger" -> stationsForLine("alger_el_affroun").reversed()
        "agha_zeralda" -> listOf(
            "agha", "ateliers", "hussein_dey", "caroubier", "el_harrach",
            "gue_de_constantine", "ain_naadja", "baba_ali", "birtouta",
            "tessala_el_merdja", "sidi_abdellah", "sidi_abdellah_univ", "zeralda"
        ).map { station(it) }
        "zeralda_agha" -> stationsForLine("agha_zeralda").reversed()
        "agha_aeroport" -> listOf("agha", "el_harrach", "bab_ezzouar", "aeroport").map { station(it) }
        "aeroport_agha" -> stationsForLine("agha_aeroport").reversed()
        "thenia_el_affroun" -> listOf(
            "thenia", "tidjelabine", "boumerdes", "corso", "boudouaou",
            "reghaia", "reghaia_ind", "rouiba_ind", "rouiba", "dar_el_beida",
            "bab_ezzouar", "oued_smar", "gue_de_constantine", "ain_naadja",
            "baba_ali", "birtouta", "boufarik", "beni_mered", "blida",
            "chiffa", "mouzaia", "el_affroun"
        ).map { station(it) }
        "el_affroun_thenia" -> stationsForLine("thenia_el_affroun").reversed()
        "thenia_zeralda" -> listOf(
            "thenia", "tidjelabine", "boumerdes", "corso", "boudouaou",
            "reghaia", "reghaia_ind", "rouiba_ind", "rouiba", "dar_el_beida",
            "bab_ezzouar", "oued_smar", "gue_de_constantine", "ain_naadja",
            "baba_ali", "birtouta", "tessala_el_merdja", "sidi_abdellah",
            "sidi_abdellah_univ", "zeralda"
        ).map { station(it) }
        "zeralda_thenia" -> stationsForLine("thenia_zeralda").reversed()
        "agha_touggourt" -> listOf(
            "agha", "boumerdes", "thenia", "bouira", "beni_mansour", "bordj_bou_arreridj",
            "msila", "barika", "seggana", "ain_touta", "el_kantara", "el_outaya",
            "biskra", "el_meghaier", "djamaa", "touggourt"
        ).map { station(it) }
        "touggourt_agha" -> stationsForLine("agha_touggourt").reversed()
        "agha_batna" -> listOf(
            "agha", "boumerdes", "bouira", "beni_mansour", "bordj_bou_arreridj",
            "msila", "berhoum", "barika", "seggana", "ain_touta", "batna"
        ).map { station(it) }
        "batna_agha" -> stationsForLine("agha_batna").reversed()
        "agha_oran" -> listOf(
            "agha", "el_harrach", "blida", "el_affroun", "khemis_miliana", "arib",
            "ain_defla", "rouina", "el_attaf", "oued_fodda", "chlef", "boukadir",
            "oued_rhiou", "relizane", "mohammadia", "sig", "oued_tlelat", "oran"
        ).map { station(it) }
        "oran_agha" -> stationsForLine("agha_oran").reversed()
        "agha_annaba" -> listOf(
            "agha", "thenia", "bouira", "beni_mansour", "mansourah", "bordj_bou_arreridj",
            "setif", "el_eulma", "tadjenanet", "telerghma", "el_gourzi", "el_khroub",
            "constantine", "el_harrouch", "ramdane_djamel", "azzaba", "annaba"
        ).map { station(it) }
        "annaba_agha" -> listOf(
            "annaba", "azzaba", "ramdane_djamel", "el_harrouch", "constantine", "el_khroub",
            "el_gourzi", "telerghma", "tadjenanet", "el_eulma", "setif", "bordj_bou_arreridj",
            "mansourah", "beni_mansour", "bouira", "thenia", "el_harrach", "agha"
        ).map { station(it) }
        "agha_bejaia" -> listOf(
            "agha", "boumerdes", "lakhdaria", "draa_el_mizan", "bouira", "ahnif",
            "beni_mansour", "tazmalt", "allaghan", "akbou", "ighzer_amokrane",
            "takrietz", "sidi_aich", "el_kseur", "oued_ghir", "bejaia"
        ).map { station(it) }
        "bejaia_agha" -> listOf(
            "bejaia", "oued_ghir", "el_kseur", "sidi_aich", "takrietz", "ighzer_amokrane",
            "akbou", "allaghan", "tazmalt", "beni_mansour", "ahnif", "el_adjiba",
            "bouira", "draa_el_mizan", "lakhdaria", "boumerdes", "agha"
        ).map { station(it) }
        "agha_tebessa" -> listOf(
            "agha", "boumerdes", "thenia", "bouira", "beni_mansour", "mansourah",
            "bordj_bou_arreridj", "setif", "el_eulma", "tadjenanet", "telerghma",
            "el_gourzi", "ain_mlila", "ain_fakroun", "oum_el_bouaghi", "ain_beida",
            "sidi_yahia", "morsott", "tebessa"
        ).map { station(it) }
        "tebessa_agha" -> stationsForLine("agha_tebessa").reversed()
        "oran_bechar" -> listOf(
            "oran", "sidi_bel_abbes", "tabia", "moulay_slissen", "ras_el_ma",
            "redjem_demouche", "mecheria", "naama", "ain_sefra", "tiout",
            "moghrar", "djenien_bourezg", "beni_ounif", "bechar"
        ).map { station(it) }
        "bechar_oran" -> listOf(
            "bechar", "beni_ounif", "djenien_bourezg", "moghrar", "tiout",
            "ain_sefra", "naama", "mecheria", "redjem_demouche", "ras_el_ma",
            "moulay_slissen", "tabia", "sidi_bel_abbes", "oued_tlelat", "oran"
        ).map { station(it) }
        else -> emptyList()
    }

    /**
     * Returns all valid transfer hub stations discovered dynamically from the network schedule.
     */
    fun transferHubsFor(fromId: String, toId: String): List<String> =
        SntfTransferEngine.transferHubsFor(fromId, toId)

    /**
     * Finds optimal direct journeys and clean, non-redundant 1-transfer connections.
     */
    fun findJourneys(
        fromId: String,
        toId: String,
        dayFilter: DayFilter,
        includeTransfers: Boolean
    ): List<JourneyOption> = SntfTransferEngine.findJourneys(
        fromId = fromId,
        toId = toId,
        dayFilter = dayFilter,
        includeTransfers = includeTransfers
    )

    fun nextDepartureForRoute(
        fromId: String,
        toId: String,
        currentMinutes: Int,
        todayFilter: DayFilter
    ): JourneyOption? {
        val todayDow = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        val journeys = findJourneys(fromId, toId, todayFilter, includeTransfers = true)
        return journeys.firstOrNull { option ->
            option.runsOnDayOfWeek(todayDow, todayFilter) && option.departureMinutes >= currentMinutes
        }
    }
}
