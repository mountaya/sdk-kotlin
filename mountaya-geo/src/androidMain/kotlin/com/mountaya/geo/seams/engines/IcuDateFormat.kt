package com.mountaya.geo

import android.icu.text.DateFormat
import android.icu.text.DateTimePatternGenerator
import android.icu.text.SimpleDateFormat
import android.icu.util.GregorianCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import com.mountaya.client.InternalMountayaApi
import java.text.Format
import java.util.Locale

/** The fields a time slider's readout writes a moment in: the weekday, the day, the month, the hour and the minute. */
private const val MOMENT_SKELETON: String = "EEEdMMMjmm"

/**
 * The formatter android writes an instant with, for [locale] in the zone the IANA name [timeZone] names, at
 * [dateLength] and [timeLength]: ICU's, [icuDateFormat], which every release from this SDK's floor carries.
 * Android's `java.text` writes a short and a medium time on the device's 12- or 24-hour clock where the person
 * set one, and joins a date and a time with one space whatever the locale writes, where its ICU keeps the
 * locale's own clock and joins them as the locale's data joins a date of that length. The jvm declares its own
 * in `PlatformDateFormat.kt`, since the file that asks for it, `LocaleDateText.kt`, is held alike in both source
 * sets.
 */
internal fun platformDateFormat(
    locale: Locale,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): Format = icuDateFormat(locale, timeZone, dateLength, timeLength)

/** The pattern [format], a formatter this file builds, resolved its locale's style or skeleton to. */
internal fun platformPatternOf(format: Format): String = simpleDateFormatOf(format).toPattern()

/**
 * A copy of [format], a formatter this file builds, that writes [pattern] in place of its own, over the same locale,
 * calendar and zone, so a French date is typeset by the locale services' own fields.
 */
internal fun platformRepatterned(
    format: Format,
    pattern: String,
): Format = (simpleDateFormatOf(format).clone() as SimpleDateFormat).apply { applyPattern(pattern) }

/**
 * `android.icu`'s `DateFormat` for [locale] over a Gregorian calendar of the zone the IANA name [timeZone]
 * names: the date at [dateLength], the time of day at [timeLength], or both, joined as the locale's data joins a
 * date of that length and a time, and the date at [DateLength.Long] where neither is named. A time keeps the
 * locale's own clock whatever clock the device is set to, and every field is written in the locale's own
 * digits.
 */
internal fun icuDateFormat(
    locale: Locale,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): DateFormat {
    val read = ULocale.forLocale(locale)
    val calendar = GregorianCalendar(TimeZone.getTimeZone(timeZone), read)
    val dateStyle = dateLength?.let { icuStyleOf(it) } ?: if (timeLength == null) DateFormat.LONG else DateFormat.NONE
    val timeStyle = timeLength?.let { icuStyleOf(it) } ?: DateFormat.NONE
    return DateFormat.getDateTimeInstance(calendar, dateStyle, timeStyle, read)
}

/**
 * localeMomentText writes the instant [epochMilliseconds] after the epoch as a time slider's thumb reads it
 * (`geo.layers.time-readout`), for a reader of [locale], a BCP 47 language tag, in [timeZone], an IANA zone name: the
 * weekday, the day, the month, the hour and the minute, in the fields, the order, the words and the digits ICU's
 * pattern generator chooses for the locale, the hour in the locale's own cycle, in the Gregorian calendar, and set in
 * the language's typography as every date Geo writes is, so a French moment writes the first of its month `1er` and
 * every space inside it as a no-break space. Null where the platform knows no zone of that name.
 *
 * It is `InternalMountayaApi` rather than `internal` because `mountaya-elements`' time slider writes its readout with
 * it, and Kotlin's `internal` stops at its module: no app reads it, and it is no part of the published API.
 */
@InternalMountayaApi
public fun localeMomentText(
    epochMilliseconds: Long,
    locale: String,
    timeZone: String,
): String? {
    val tag = languageTagOf(locale)
    return localeShapeText("moment|$tag|$timeZone", epochMilliseconds, tag, timeZone) { read ->
        icuMomentFormat(read, timeZone)
    }
}

/**
 * ICU's formatter of a time slider's moment for [locale], over a Gregorian calendar of the zone the IANA name
 * [timeZone] names: the pattern ICU's generator gives the moment's skeleton in that locale.
 */
private fun icuMomentFormat(
    locale: Locale,
    timeZone: String,
): SimpleDateFormat {
    val read = ULocale.forLocale(locale)
    return SimpleDateFormat(DateTimePatternGenerator.getInstance(read).getBestPattern(MOMENT_SKELETON), read).apply {
        calendar = GregorianCalendar(TimeZone.getTimeZone(timeZone), read)
    }
}

/** [format] as the `SimpleDateFormat` every style and skeleton of ICU's `DateFormat` is written by. */
private fun simpleDateFormatOf(format: Format): SimpleDateFormat =
    checkNotNull(format as? SimpleDateFormat) {
        "ICU wrote a date style with ${format::class.qualifiedName}, which states no pattern to typeset."
    }

/** ICU's style of [length]. */
private fun icuStyleOf(length: DateLength): Int =
    when (length) {
        DateLength.Short -> DateFormat.SHORT
        DateLength.Medium -> DateFormat.MEDIUM
        DateLength.Long -> DateFormat.LONG
        DateLength.Full -> DateFormat.FULL
    }

/** ICU's style of [length]. */
private fun icuStyleOf(length: TimeLength): Int =
    when (length) {
        TimeLength.Short -> DateFormat.SHORT
        TimeLength.Medium -> DateFormat.MEDIUM
    }
