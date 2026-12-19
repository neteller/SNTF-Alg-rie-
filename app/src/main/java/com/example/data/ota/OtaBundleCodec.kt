package com.example.data.ota

import com.example.data.model.LineGroup
import com.example.data.model.OperatingRule
import com.example.data.model.RouteBranch
import com.example.data.model.RouteSuggestion
import com.example.data.model.Station
import com.example.data.model.TrainService
import com.example.data.model.TrainStop
import com.example.data.model.TransitLine
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure `org.json` encoder/decoder for `version.json` and the split SNTF timetable JSON files.
 * Zero extra dependencies or reflection issues, human-readable pretty-printed output.
 */
object OtaBundleCodec {

    fun decodeManifest(jsonText: String): OtaManifest {
        val obj = JSONObject(jsonText)
        val filesArray = obj.getJSONArray("files")
        val files = buildList(filesArray.length()) {
            for (i in 0 until filesArray.length()) {
                val f = filesArray.getJSONObject(i)
                add(
                    OtaFileEntry(
                        path = f.getString("path"),
                        sha256 = f.getString("sha256"),
                        sizeBytes = f.getLong("sizeBytes")
                    )
                )
            }
        }
        return OtaManifest(
            schemaVersion = obj.getInt("schemaVersion"),
            dataVersion = obj.getString("dataVersion"),
            minAppVersionCode = obj.optInt("minAppVersionCode", 1),
            publishedAt = obj.getString("publishedAt"),
            baseUrl = obj.getString("baseUrl"),
            releaseNotesFr = obj.optString("releaseNotesFr", ""),
            releaseNotesAr = obj.optString("releaseNotesAr", ""),
            files = files,
            signature = obj.optString("signature", "").takeIf { it.isNotBlank() }
        )
    }

    fun encodeManifest(manifest: OtaManifest): String {
        val obj = JSONObject()
        obj.put("schemaVersion", manifest.schemaVersion)
        obj.put("dataVersion", manifest.dataVersion)
        obj.put("minAppVersionCode", manifest.minAppVersionCode)
        obj.put("publishedAt", manifest.publishedAt)
        obj.put("baseUrl", manifest.baseUrl)
        obj.put("releaseNotesFr", manifest.releaseNotesFr)
        obj.put("releaseNotesAr", manifest.releaseNotesAr)
        if (!manifest.signature.isNullOrBlank()) {
            obj.put("signature", manifest.signature)
        }
        val filesArr = JSONArray()
        manifest.files.sortedBy { it.path }.forEach { entry ->
            filesArr.put(
                JSONObject()
                    .put("path", entry.path)
                    .put("sha256", entry.sha256)
                    .put("sizeBytes", entry.sizeBytes)
            )
        }
        obj.put("files", filesArr)
        return obj.toString(2) + "\n"
    }

    fun decodeBundleFromDirectory(
        dir: File,
        dataVersion: String,
        publishedAt: String
    ): OtaScheduleBundle {
        fun readFile(relPath: String): String {
            val safeFile = OtaValidator.resolveSafeChild(dir, relPath)
                ?: throw SecurityException("Unsafe path: $relPath")
            return safeFile.readText(Charsets.UTF_8)
        }

        val metadata = decodeMetadata(readFile(OtaConfig.FILE_METADATA))
        val stations = decodeStations(readFile(OtaConfig.FILE_STATIONS))
        val lines = decodeLines(readFile(OtaConfig.FILE_LINES))
        val suggestions = decodeSuggestions(readFile(OtaConfig.FILE_SUGGESTIONS))
        val east = decodeTrains(readFile(OtaConfig.FILE_TRAINS_EAST))
        val west = decodeTrains(readFile(OtaConfig.FILE_TRAINS_WEST))
        val longDistance = decodeTrains(readFile(OtaConfig.FILE_TRAINS_LONG_DISTANCE))

        return OtaScheduleBundle(
            dataVersion = dataVersion,
            publishedAt = publishedAt,
            metadata = metadata,
            stations = stations,
            lines = lines,
            suggestions = suggestions,
            trains = east + west + longDistance
        )
    }

    fun decodeMetadata(json: String): OtaMetadata {
        val obj = JSONObject(json)
        return OtaMetadata(
            effectiveDateFr = obj.getString("effectiveDateFr"),
            effectiveDateAr = obj.optString("effectiveDateAr", obj.getString("effectiveDateFr")),
            officialWebsite = obj.optString("officialWebsite", "https://www.sntf.dz")
        )
    }

    fun encodeMetadata(meta: OtaMetadata): String = JSONObject()
        .put("effectiveDateFr", meta.effectiveDateFr)
        .put("effectiveDateAr", meta.effectiveDateAr)
        .put("officialWebsite", meta.officialWebsite)
        .toString(2) + "\n"

    fun decodeStations(json: String): List<Station> {
        val arr = JSONArray(json)
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    Station(
                        id = o.getString("id"),
                        nameFr = o.getString("nameFr"),
                        nameAr = o.getString("nameAr"),
                        shortCode = o.getString("shortCode"),
                        branch = RouteBranch.valueOf(o.getString("branch")),
                        orderIndex = o.getInt("orderIndex")
                    )
                )
            }
        }
    }

    fun encodeStations(stations: List<Station>): String {
        val arr = JSONArray()
        for (st in stations) {
            arr.put(
                JSONObject()
                    .put("id", st.id)
                    .put("nameFr", st.nameFr)
                    .put("nameAr", st.nameAr)
                    .put("shortCode", st.shortCode)
                    .put("branch", st.branch.name)
                    .put("orderIndex", st.orderIndex)
            )
        }
        return arr.toString(2) + "\n"
    }

    fun decodeLines(json: String): List<TransitLine> {
        val arr = JSONArray(json)
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    TransitLine(
                        id = o.getString("id"),
                        titleFr = o.getString("titleFr"),
                        titleAr = o.getString("titleAr"),
                        subtitleFr = o.getString("subtitleFr"),
                        subtitleAr = o.optString("subtitleAr", o.getString("subtitleFr")),
                        originStationId = o.getString("originStationId"),
                        destinationStationId = o.getString("destinationStationId"),
                        reverseLineId = o.getString("reverseLineId"),
                        isEastbound = o.getBoolean("isEastbound"),
                        isKabylieBranch = o.getBoolean("isKabylieBranch"),
                        group = LineGroup.valueOf(o.optString("group", LineGroup.EAST.name))
                    )
                )
            }
        }
    }

    fun encodeLines(lines: List<TransitLine>): String {
        val arr = JSONArray()
        for (line in lines) {
            arr.put(
                JSONObject()
                    .put("id", line.id)
                    .put("titleFr", line.titleFr)
                    .put("titleAr", line.titleAr)
                    .put("subtitleFr", line.subtitleFr)
                    .put("subtitleAr", line.subtitleAr)
                    .put("originStationId", line.originStationId)
                    .put("destinationStationId", line.destinationStationId)
                    .put("reverseLineId", line.reverseLineId)
                    .put("isEastbound", line.isEastbound)
                    .put("isKabylieBranch", line.isKabylieBranch)
                    .put("group", line.group.name)
            )
        }
        return arr.toString(2) + "\n"
    }

    fun decodeSuggestions(json: String): List<RouteSuggestion> {
        val arr = JSONArray(json)
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    RouteSuggestion(
                        fromId = o.getString("fromId"),
                        toId = o.getString("toId"),
                        tagFr = o.getString("tagFr"),
                        tagAr = o.optString("tagAr", o.getString("tagFr"))
                    )
                )
            }
        }
    }

    fun encodeSuggestions(suggestions: List<RouteSuggestion>): String {
        val arr = JSONArray()
        for (s in suggestions) {
            arr.put(
                JSONObject()
                    .put("fromId", s.fromId)
                    .put("toId", s.toId)
                    .put("tagFr", s.tagFr)
                    .put("tagAr", s.tagAr)
            )
        }
        return arr.toString(2) + "\n"
    }

    fun decodeTrains(json: String): List<TrainService> {
        val arr = JSONArray(json)
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val stopsArr = o.getJSONArray("stops")
                val stops = buildList(stopsArr.length()) {
                    for (j in 0 until stopsArr.length()) {
                        val s = stopsArr.getJSONObject(j)
                        val dep = s.getInt("minutes")
                        add(
                            TrainStop(
                                stationId = s.getString("stationId"),
                                minutes = dep,
                                arrivalMinutes = s.optInt("arrivalMinutes", dep)
                            )
                        )
                    }
                }
                val opDays = if (o.has("operatingDays") && !o.isNull("operatingDays")) {
                    val dArr = o.getJSONArray("operatingDays")
                    buildSet(dArr.length()) {
                        for (k in 0 until dArr.length()) add(dArr.getInt(k))
                    }
                } else {
                    null
                }
                add(
                    TrainService(
                        id = o.getString("id"),
                        number = o.getString("number"),
                        rule = OperatingRule.valueOf(o.getString("rule")),
                        lineId = o.getString("lineId"),
                        originLabel = o.getString("originLabel"),
                        destinationLabel = o.getString("destinationLabel"),
                        stops = stops,
                        noteFr = o.optString("noteFr", "").takeIf { it.isNotBlank() },
                        operatingDaysLabelFr = o.optString("operatingDaysLabelFr", "").takeIf { it.isNotBlank() },
                        operatingDaysLabelAr = o.optString("operatingDaysLabelAr", "").takeIf { it.isNotBlank() },
                        operatingDays = opDays
                    )
                )
            }
        }
    }

    fun encodeTrains(trains: List<TrainService>): String {
        val arr = JSONArray()
        for (tr in trains) {
            val obj = JSONObject()
                .put("id", tr.id)
                .put("number", tr.number)
                .put("rule", tr.rule.name)
                .put("lineId", tr.lineId)
                .put("originLabel", tr.originLabel)
                .put("destinationLabel", tr.destinationLabel)
            if (tr.noteFr != null) obj.put("noteFr", tr.noteFr)
            if (tr.operatingDaysLabelFr != null) obj.put("operatingDaysLabelFr", tr.operatingDaysLabelFr)
            if (tr.operatingDaysLabelAr != null) obj.put("operatingDaysLabelAr", tr.operatingDaysLabelAr)
            if (tr.operatingDays != null) {
                val daysArr = JSONArray()
                tr.operatingDays.sorted().forEach { daysArr.put(it) }
                obj.put("operatingDays", daysArr)
            }
            val stopsArr = JSONArray()
            for (s in tr.stops) {
                val so = JSONObject()
                    .put("stationId", s.stationId)
                    .put("minutes", s.minutes)
                if (s.arrivalMinutes != s.minutes) {
                    so.put("arrivalMinutes", s.arrivalMinutes)
                }
                stopsArr.put(so)
            }
            obj.put("stops", stopsArr)
            arr.put(obj)
        }
        return arr.toString(2) + "\n"
    }
}
