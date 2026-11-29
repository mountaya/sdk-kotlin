package com.mountaya.geo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FrenchDatePatternTest {
    @Test
    fun everySpaceOfAFrenchDateIsANoBreakSpace() {
        assertEquals("d\u00A0MMM\u00A0y", frenchDatePattern("d MMM y", firstOfMonth = false))
        assertEquals("EEEE\u00A0d\u00A0MMMM\u00A0y", frenchDatePattern("EEEE d MMMM y", firstOfMonth = false))
        // The space that joins a date and a time is one of them.
        assertEquals("dd/MM/y\u00A0HH:mm:ss", frenchDatePattern("dd/MM/y HH:mm:ss", firstOfMonth = false))
    }

    @Test
    fun aThinAndANarrowSpaceAreNoBreakSpacesToo() {
        assertEquals("HH'\u00A0h\u00A0'mm", frenchDatePattern("HH\u2009'h'\u202Fmm", firstOfMonth = false))
    }

    @Test
    fun theFirstOfAMonthBesideItsMonthIsAnOrdinal() {
        assertEquals("'1er\u00A0'MMM\u00A0y", frenchDatePattern("d MMM y", firstOfMonth = true))
        assertEquals("EEEE'\u00A01er\u00A0'MMMM\u00A0y", frenchDatePattern("EEEE d MMMM y", firstOfMonth = true))
        assertEquals("EEE'\u00A01er\u00A0'LLL", frenchDatePattern("EEE d LLL", firstOfMonth = true))
    }

    @Test
    fun aDayInTwoDigitsIsNoOrdinal() {
        assertEquals("dd/MM/y", frenchDatePattern("dd/MM/y", firstOfMonth = true))
        assertEquals("y-MM-dd", frenchDatePattern("y-MM-dd", firstOfMonth = true))
    }

    @Test
    fun aDayBesideAMonthInDigitsIsNoOrdinalAndBesideAMonthAsAWordIsOne() {
        // Belgian French writes its short date `d/MM/yy`: its first of January is `1/01/27`.
        assertEquals("d/MM/yy", frenchDatePattern("d/MM/yy", firstOfMonth = true))
        assertEquals("d/MM/yy\u00A0HH:mm", frenchDatePattern("d/MM/yy HH:mm", firstOfMonth = true))
        assertEquals("d/M", frenchDatePattern("d/M", firstOfMonth = true))
        assertEquals("'1er\u00A0'MMM", frenchDatePattern("d MMM", firstOfMonth = true))
        assertEquals("'1er\u00A0'MMMMM", frenchDatePattern("d MMMMM", firstOfMonth = true))
    }

    @Test
    fun aDayWrittenWithNoMonthIsNoOrdinal() {
        assertEquals("EEE\u00A0d", frenchDatePattern("EEE d", firstOfMonth = true))
    }

    @Test
    fun anotherDayOfTheMonthWritesItsDayAsTheLocaleDoes() {
        assertEquals("d\u00A0MMMM\u00A0y", frenchDatePattern("d MMMM y", firstOfMonth = false))
    }

    @Test
    fun aQuotedLiteralKeepsItsWordsAndTakesNoBreakSpaces() {
        assertEquals("HH'\u00A0h\u00A0'mm", frenchDatePattern("HH 'h' mm", firstOfMonth = true))
        assertEquals(
            "HH'\u00A0h\u00A0'mm'\u00A0min\u00A0'ss'\u00A0s'",
            frenchDatePattern("HH 'h' mm 'min' ss 's'", firstOfMonth = false),
        )
        // The ordinal joins the quoted words beside it, so no two quoted literals touch.
        assertEquals("'le\u00A01er\u00A0'MMMM", frenchDatePattern("'le 'd MMMM", firstOfMonth = true))
        assertEquals("'le\u00A0'd\u00A0MMMM", frenchDatePattern("'le 'd MMMM", firstOfMonth = false))
    }

    @Test
    fun twoApostrophesAreOneApostropheInsideQuotesOrOut() {
        assertEquals("H''mm", frenchDatePattern("H''mm", firstOfMonth = false))
        assertEquals("''", frenchDatePattern("''", firstOfMonth = false))
        assertEquals("'l''an\u00A0'y", frenchDatePattern("'l''an' y", firstOfMonth = false))
    }

    @Test
    fun aPatternWithNoSpaceAndNoDayIsWrittenAsItWas() {
        assertEquals("HH:mm", frenchDatePattern("HH:mm", firstOfMonth = true))
    }

    @Test
    fun aLocaleWritesFrenchWhateverItsRegion() {
        for (tag in listOf("fr", "fr-FR", "fr-CA", "fr-CH", "FR_be")) assertTrue(writesFrench(tag), tag)
        for (tag in listOf("en-US", "en-GB", "de-DE", "frr", "")) assertFalse(writesFrench(tag), tag)
    }

    @Test
    fun theDayOfTheMonthIsTheWallClocksInTheGregorianCalendar() {
        assertEquals(1, dayOfMonthAt(1_798_761_600_000L), "2027-01-01T00:00:00")
        assertEquals(1, dayOfMonthAt(1_798_847_999_999L), "2027-01-01T23:59:59.999")
        assertEquals(31, dayOfMonthAt(1_798_761_599_999L), "2026-12-31T23:59:59.999")
        assertEquals(14, dayOfMonthAt(1_773_446_400_000L), "2026-03-14T00:00:00")
        assertEquals(29, dayOfMonthAt(951_782_400_000L), "2000-02-29T00:00:00")
        assertEquals(1, dayOfMonthAt(0L), "1970-01-01T00:00:00")
        assertEquals(31, dayOfMonthAt(-1L), "1969-12-31T23:59:59.999")
    }
}
