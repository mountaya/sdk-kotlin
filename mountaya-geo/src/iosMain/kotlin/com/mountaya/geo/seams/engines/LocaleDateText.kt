package com.mountaya.geo

import platform.Foundation.NSCache
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterFullStyle
import platform.Foundation.NSDateFormatterLongStyle
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSDateFormatterStyle
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneWithName

/** How many writers the cache holds; it evicts past that on its own. */
private const val CACHE_LIMIT = 64UL

/** The milliseconds in a second, which Foundation counts an instant in. */
private const val MILLISECONDS_PER_SECOND = 1_000.0

/** The milliseconds in a second, as a whole number, which a zone's offset in seconds is scaled by. */
private const val MILLISECONDS_PER_WHOLE_SECOND = 1_000L

/**
 * One writer per locale, pair of lengths and zone, built once. Foundation's formatters are safe to share across
 * threads, and so is the cache.
 */
private val writers = NSCache().apply { countLimit = CACHE_LIMIT }

/**
 * DateWriter writes one pair of lengths' instants for one locale in one zone: by [plain], the formatter Foundation
 * built, set in French typography where the locale writes French ([frenchDatePattern]), and on the first of a month
 * by [first], its twin that writes that day `1er`, where the date writes its day beside its month. Both are built with
 * the writer, so a write builds no formatter.
 */
private class DateWriter(
    /** The formatter every instant is written by, but the first of a month's where [first] is not null. */
    val plain: NSDateFormatter,
    /** The formatter the first of a month is written by, or null where it writes as any other day. */
    val first: NSDateFormatter?,
    /** The zone the instant is placed in, which says which day of its month it falls on. */
    val zone: NSTimeZone,
)

/**
 * Foundation's `NSDateFormatter` for the locale the tag names, as [platformLocale] reads it: its date
 * style the one of [dateLength], its time style the one of [timeLength], each none where its length is
 * not named, and the date's long style where neither is. The locale is built from the tag's components
 * and never from the user's current locale, so a time keeps the locale's own clock and not the device's
 * 12- or 24-hour setting. The calendar is always the Gregorian one, whatever calendar the locale keeps or
 * a `-u-ca-` extension of the tag names, set after the locale, which would set its own over one set first:
 * so a Thai date carries the year 2026 and a Persian one the Gregorian date in Persian's words and digits.
 * A French date is set in French typography, `1er janv. 2027` with no-break spaces, by a twin of the
 * formatter that writes the pattern it resolved to so typeset (`geo.format.locale-services`).
 */
internal actual fun localeDateText(
    epochMilliseconds: Long,
    languageTag: String,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): String? {
    val key = "$languageTag|$dateLength|$timeLength|$timeZone"
    val writer =
        writers.objectForKey(key) as? DateWriter ?: run {
            val zone = NSTimeZone.timeZoneWithName(timeZone) ?: return null
            val built =
                NSDateFormatter().also { built ->
                    built.locale = platformLocale(languageTag)
                    built.calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
                    built.timeZone = zone
                    val unnamed = if (timeLength == null) NSDateFormatterLongStyle else NSDateFormatterNoStyle
                    built.dateStyle = dateLength?.let { styleOf(it) } ?: unnamed
                    built.timeStyle = timeLength?.let { styleOf(it) } ?: NSDateFormatterNoStyle
                }
            typeset(languageTag, built, zone).also { writers.setObject(it, forKey = key) }
        }
    val date = NSDate.dateWithTimeIntervalSince1970(epochMilliseconds / MILLISECONDS_PER_SECOND)
    val wall = epochMilliseconds + writer.zone.secondsFromGMTForDate(date) * MILLISECONDS_PER_WHOLE_SECOND
    val first = writer.first?.takeIf { dayOfMonthAt(wall) == 1 }
    return (first ?: writer.plain).stringFromDate(date)
}

/**
 * A writer over [built], the formatter Foundation made for [languageTag] in [zone]: [built] itself where the tag
 * writes no French, and otherwise the pattern it resolved to set in French typography, with a twin for the first of a
 * month where that day reads otherwise.
 */
private fun typeset(
    languageTag: String,
    built: NSDateFormatter,
    zone: NSTimeZone,
): DateWriter {
    if (!writesFrench(languageTag)) return DateWriter(built, null, zone)
    val pattern = built.dateFormat
    val plain = frenchDatePattern(pattern, firstOfMonth = false)
    val first = frenchDatePattern(pattern, firstOfMonth = true)
    return DateWriter(repatterned(built, plain), if (first == plain) null else repatterned(built, first), zone)
}

/** A formatter over [built]'s locale, calendar and zone that writes [pattern]. */
private fun repatterned(
    built: NSDateFormatter,
    pattern: String,
): NSDateFormatter =
    NSDateFormatter().also { twin ->
        twin.locale = built.locale
        twin.calendar = built.calendar
        twin.timeZone = built.timeZone
        twin.dateFormat = pattern
    }

/** Foundation's style of [length]. */
private fun styleOf(length: DateLength): NSDateFormatterStyle =
    when (length) {
        DateLength.Short -> NSDateFormatterShortStyle
        DateLength.Medium -> NSDateFormatterMediumStyle
        DateLength.Long -> NSDateFormatterLongStyle
        DateLength.Full -> NSDateFormatterFullStyle
    }

/** Foundation's style of [length]. */
private fun styleOf(length: TimeLength): NSDateFormatterStyle =
    when (length) {
        TimeLength.Short -> NSDateFormatterShortStyle
        TimeLength.Medium -> NSDateFormatterMediumStyle
    }
