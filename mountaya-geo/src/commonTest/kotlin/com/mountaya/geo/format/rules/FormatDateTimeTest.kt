package com.mountaya.geo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class FormatDateTimeTest {
    private val piDay = Instant.parse("2026-03-14T00:00:00Z")

    @Test
    fun aDateIsWrittenInTheLocaleAtTheLengthAskedAndAtLongWhereNoLengthIsNamed() {
        assertEquals("March 14, 2026", formatDateTime(piDay, "en-US", "UTC"))
        assertEquals("14\u00A0mars\u00A02026", formatDateTime(piDay, "fr_FR", "UTC", DateLength.Long))
        assertEquals("3/14/26", formatDateTime(piDay, "en-US", "UTC", dateLength = DateLength.Short))
    }

    /**
     * A French date is set in French typography, whatever the locale's region: the first of a month beside its month
     * is `1er`, the first in the zone named, and every space a no-break space. English writes the first as `1`.
     */
    @Test
    fun aFrenchDateIsSetInFrenchTypography() {
        val first = Instant.parse("2027-01-01T00:00:00Z")
        assertEquals("1er\u00A0janv.\u00A02027", formatDateTime(first, "fr-FR", "UTC", DateLength.Medium))
        assertEquals(
            "vendredi\u00A01er\u00A0janvier\u00A02027",
            formatDateTime(first, "fr-FR", "UTC", DateLength.Full),
        )
        assertEquals("01/01/2027", formatDateTime(first, "fr-FR", "UTC", DateLength.Short))
        assertEquals("1er\u00A0janvier\u00A02027", formatDateTime(first, "fr-CA", "UTC", DateLength.Long))
        val lateNovember = Instant.parse("2026-11-30T23:30:00Z")
        assertEquals(
            "1er\u00A0déc.\u00A02026",
            formatDateTime(lateNovember, "fr-FR", "Europe/Paris", DateLength.Medium),
        )
        assertEquals("30\u00A0nov.\u00A02026", formatDateTime(lateNovember, "fr-FR", "UTC", DateLength.Medium))
        assertEquals("Jan 1, 2027", formatDateTime(first, "en-US", "UTC", DateLength.Medium))
        assertEquals("1 January 2027", formatDateTime(first, "en-GB", "UTC", DateLength.Long))
    }

    /** Midnight in UTC is 13:00 in Auckland: German keeps a 24-hour clock, Korean a 12-hour one. */
    @Test
    fun aTimeOfDayAloneIsWrittenOnTheLocalesOwnClock() {
        assertEquals("13:00", formatDateTime(piDay, "de-DE", "Pacific/Auckland", timeLength = TimeLength.Short))
        assertEquals("오후 1:00", formatDateTime(piDay, "ko-KR", "Pacific/Auckland", timeLength = TimeLength.Short))
        assertEquals("9:00:00", formatDateTime(piDay, "ja-JP", "Asia/Tokyo", timeLength = TimeLength.Medium))
        assertEquals("०५:४५", formatDateTime(piDay, "ne-NP", "Asia/Kathmandu", timeLength = TimeLength.Short))
    }

    /** German joins a medium date and a time with a comma, which android's java.text would join with one space. */
    @Test
    fun aDateWithATimeIsTheZonesDateJoinedAsTheLocaleJoinsThem() {
        assertEquals(
            "2026年3月13日 20:00",
            formatDateTime(piDay, "zh-CN", "America/New_York", DateLength.Medium, TimeLength.Short),
        )
        assertEquals(
            "13.03.2026, 20:00",
            formatDateTime(piDay, "de-DE", "America/New_York", DateLength.Medium, TimeLength.Short),
        )
    }

    @Test
    fun theDayIsTheZonesAndAZoneThePlatformDoesNotKnowWritesNothing() {
        assertEquals("March 13, 2026", formatDateTime(piDay, "en-US", "America/Los_Angeles"))
        assertNull(formatDateTime(piDay, "en-US", "Mars/Olympus_Mons"))
        assertNull(formatDateTime(piDay, "en-US", "Mars/Olympus_Mons", timeLength = TimeLength.Short))
    }
}
