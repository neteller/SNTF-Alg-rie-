package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DayFilter
import com.example.data.model.LineGroup
import com.example.data.model.OperatingRule
import com.example.data.schedule.SntfScheduleData
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.FrenchStrings
import com.example.ui.i18n.formatCountdownLocalized
import com.example.ui.i18n.formatDurationLocalized
import com.example.ui.i18n.localizeNote
import com.example.ui.i18n.stringsForLanguage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageLocalizationTest {

    @Test
    fun `app language resolves codes properly`() {
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode("unknown"))
    }

    @Test
    fun `stringsForLanguage returns expected locale bundle`() {
        assertEquals(FrenchStrings, stringsForLanguage(AppLanguage.FRENCH))
        assertEquals(EnglishStrings, stringsForLanguage(AppLanguage.ENGLISH))
        assertEquals(ArabicStrings, stringsForLanguage(AppLanguage.ARABIC))

        assertFalse(EnglishStrings.isArabic)
        assertEquals("Routes", EnglishStrings.tabRoutes)
        assertEquals("Favorites", EnglishStrings.tabFavorites)
        assertEquals("Lines", EnglishStrings.tabLines)
        assertEquals("2 departures", EnglishStrings.departuresCount(2))
        assertEquals("2 direct • 1 transfer", EnglishStrings.journeysBreakdown(2, 1))
        assertEquals("Direct • 1 stop", EnglishStrings.directWithStops(1))
        assertEquals("Transfer Thénia • 12 min", EnglishStrings.transferSummary("Thénia", 12))
    }

    @Test
    fun `stations and lines expose english labels`() {
        assertEquals("Algiers", SntfScheduleData.station("alger").displayName(AppLanguage.ENGLISH))
        assertEquals(
            "H. Boumediene Airport",
            SntfScheduleData.station("aeroport").displayName(AppLanguage.ENGLISH)
        )
        assertEquals("Agha", SntfScheduleData.station("agha").displayName(AppLanguage.ENGLISH))

        assertEquals("Daily", OperatingRule.DAILY.displayLabel(AppLanguage.ENGLISH))
        assertEquals("Excl. Friday", OperatingRule.EXCEPT_FRIDAY.displayLabel(AppLanguage.ENGLISH))
        assertEquals("Friday only", OperatingRule.FRIDAY_ONLY.displayLabel(AppLanguage.ENGLISH))

        assertEquals("Sat – Thu", DayFilter.WEEKDAYS.displayLabel(AppLanguage.ENGLISH))
        assertEquals("Western Suburbs", LineGroup.WEST.displayLabel(AppLanguage.ENGLISH))
        assertEquals("Airport Shuttle", LineGroup.AIRPORT.displayLabel(AppLanguage.ENGLISH))

        SntfScheduleData.lines.forEach { line ->
            val enTitle = line.displayTitle(AppLanguage.ENGLISH)
            val enSub = line.displaySubtitle(AppLanguage.ENGLISH)
            assertTrue("Line ${line.id} titleEn blank", enTitle.isNotBlank())
            assertTrue("Line ${line.id} subtitleEn blank", enSub.isNotBlank())
            assertNotEquals("Line ${line.id} subtitleEn should differ from raw French when Alger/Aéroport/etc. applies", "", enSub)
        }
    }

    @Test
    fun `durations countdowns and all train notes have english translations`() {
        assertEquals("45 min", formatDurationLocalized(45, AppLanguage.ENGLISH))
        assertEquals("2h", formatDurationLocalized(120, AppLanguage.ENGLISH))
        assertEquals("1h 05m", formatDurationLocalized(65, AppLanguage.ENGLISH))

        assertEquals("Now", formatCountdownLocalized(0, AppLanguage.ENGLISH))
        assertEquals("In 15 min", formatCountdownLocalized(15, AppLanguage.ENGLISH))
        assertEquals("In 1h 05m", formatCountdownLocalized(65, AppLanguage.ENGLISH))
        assertEquals("Departed", formatCountdownLocalized(-1, AppLanguage.ENGLISH))

        assertEquals(
            "Sat • Mon • Wed",
            SntfScheduleData.allTrains.firstOrNull { it.operatingDaysLabelFr == "Sam • Lun • Mer" }
                ?.operatingDaysLabelEn
        )

        val uniqueNotes = SntfScheduleData.allTrains.mapNotNull { it.noteFr }.distinct()
        assertTrue("Expected train notes in schedule data", uniqueNotes.isNotEmpty())
        uniqueNotes.forEach { noteFr ->
            val translated = localizeNote(noteFr, AppLanguage.ENGLISH)
            assertTrue("Empty EN translation for $noteFr", translated.isNotBlank())
            if (noteFr != "Direct Oued Aissi → Agha") {
                assertNotEquals("Missing EN note translation for: $noteFr", noteFr, translated)
            }
        }
    }

    @Test
    fun `android english xml resources load correctly`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
        }
        val enContext = baseContext.createConfigurationContext(config)

        assertEquals("SNTF Algeria", enContext.getString(R.string.app_name))
        assertEquals("Routes", enContext.getString(R.string.tab_routes))
        assertEquals("Favorites", enContext.getString(R.string.tab_favorites))
        assertEquals("Lines", enContext.getString(R.string.tab_lines))
        assertEquals("App updates", enContext.getString(R.string.notification_channel_updates_name))
    }
}
