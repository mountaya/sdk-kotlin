package com.mountaya.geo

import java.util.Date
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A French date is set in French typography on android too, where `android.icu` writes it: the pattern ICU resolves a
 * style to is read with `platformPatternOf`, typeset by `frenchDatePattern` and written by the copy
 * `platformRepatterned` makes, so the first of a month beside its month written as a word is `1er` and every space
 * inside the date a no-break one. The words and digits are the device's ICU data, which moves with the release, so
 * a string is held whole only where CLDR has written it alike for years, and Belgian French's short date, whose data
 * differs between platforms, by its shape: a day beside a month in digits is no ordinal.
 */
class FormatDateTimeFrenchTypographyTest {
    /** 2027-01-01T00:00:00Z, a Friday. */
    private val newYear = Instant.parse("2027-01-01T00:00:00Z")
    private val nbsp = ' '

    @Test
    fun aFrenchDateOnTheFirstIsWrittenWithItsOrdinalAndNoBreakSpaces() {
        assertEquals("1er${nbsp}janv.${nbsp}2027", formatDateTime(newYear, "fr-FR", "UTC", DateLength.Medium))
        assertEquals("1er${nbsp}janvier${nbsp}2027", formatDateTime(newYear, "fr-FR", "UTC", DateLength.Long))
        assertEquals(
            "vendredi${nbsp}1er${nbsp}janvier${nbsp}2027",
            formatDateTime(newYear, "fr-FR", "UTC", DateLength.Full),
        )
        assertEquals("1er${nbsp}janv.${nbsp}2027", formatDateTime(newYear, "fr-CA", "UTC", DateLength.Medium))
        // The first is the zone's: half past eleven at night in UTC is the first of December in Paris.
        assertEquals(
            "1er${nbsp}déc.${nbsp}2026",
            formatDateTime(Instant.parse("2026-11-30T23:30:00Z"), "fr-FR", "Europe/Paris", DateLength.Medium),
        )
    }

    @Test
    fun aFrenchDayInDigitsOrBesideAMonthInDigitsIsNoOrdinal() {
        assertEquals("01/01/2027", formatDateTime(newYear, "fr-FR", "UTC", DateLength.Short))
        // Belgian French writes its short date with its day in one digit beside a month in digits.
        val belgian = formatDateTime(newYear, "fr-BE", "UTC", DateLength.Short).orEmpty()
        assertFalse("1er" in belgian, belgian)
        assertTrue(belgian.startsWith("1/"), belgian)
        val withTime = formatDateTime(newYear, "fr-BE", "UTC", DateLength.Short, TimeLength.Short).orEmpty()
        assertFalse("1er" in withTime || ' ' in withTime, withTime)
    }

    @Test
    fun theTypographyIsAppliedToThePatternIcuResolved() {
        val icu = platformDateFormat(gregorian(Locale.forLanguageTag("fr-FR")), "UTC", DateLength.Medium, null)
        val resolved = platformPatternOf(icu)
        assertEquals("d MMM y", resolved)

        val first = platformRepatterned(icu, frenchDatePattern(resolved, firstOfMonth = true))
        assertEquals("1er${nbsp}janv.${nbsp}2027", first.format(Date(newYear.toEpochMilliseconds())))
        // The copy is ICU's own, over the same locale, calendar and zone, and the formatter it was made from is left
        // as it was.
        assertEquals("1 janv. 2027", icu.format(Date(newYear.toEpochMilliseconds())))
    }

    @Test
    fun anotherLanguageIsWrittenAsIcuWritesIt() {
        assertEquals("Jan 1, 2027", formatDateTime(newYear, "en-US", "UTC", DateLength.Medium))
    }
}
