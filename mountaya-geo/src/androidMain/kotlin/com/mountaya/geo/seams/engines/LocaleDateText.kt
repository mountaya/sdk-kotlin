package com.mountaya.geo

import java.text.DateFormat
import java.text.Format
import java.util.Calendar
import java.util.Date
import java.util.IllformedLocaleException
import java.util.Locale
import java.util.TimeZone

/** How many writers a thread keeps, the one it used least recently dropped past it. */
private const val CACHE_LIMIT = 64

/**
 * The writers each thread writes an instant with, one per locale, shape and zone, built once and kept in the order
 * the thread last used them. Neither a `java.text` formatter nor an ICU one is thread-safe, so a thread formats with
 * its own alone, and none is shared or copied; past [CACHE_LIMIT] the one the thread used least recently is dropped,
 * and a locale still in use stays.
 */
private val writers =
    object : ThreadLocal<LinkedHashMap<String, DateWriter>>() {
        override fun initialValue(): LinkedHashMap<String, DateWriter> =
            object : LinkedHashMap<String, DateWriter>(CACHE_LIMIT, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DateWriter>?): Boolean =
                    size > CACHE_LIMIT
            }
    }

/**
 * The zones the runtime knows. `TimeZone.getTimeZone` answers GMT for a name it does not know,
 * so a name is looked up here first and an unknown one answers no date.
 */
private val zones: Set<String> by lazy { TimeZone.getAvailableIDs().toSet() }

/**
 * DateWriter writes one shape's instants for one locale in one zone, the date home every instant Geo writes for a
 * reader is written through: by [plain], the formatter the platform's locale services built, set in French typography
 * where the locale writes French ([frenchDatePattern]), and on the first of a month by [first], its twin that writes
 * that day `1er`, where the shape writes its day beside its month. Both are built with the writer, so a write builds
 * no formatter.
 */
internal class DateWriter(
    /** The formatter every instant is written by, but the first of a month's where [first] is not null. */
    private val plain: Format,
    /** The formatter the first of a month is written by, or null where it writes as any other day. */
    private val first: Format?,
    /** The zone the instant is placed in, which says which day of its month it falls on. */
    private val zone: TimeZone,
) {
    /** Writes the instant [epochMilliseconds] after the epoch. */
    fun write(epochMilliseconds: Long): String {
        val onTheFirst = first?.takeIf { dayOfMonthAt(epochMilliseconds + zone.getOffset(epochMilliseconds)) == 1 }
        return (onTheFirst ?: plain).format(Date(epochMilliseconds))
    }
}

/**
 * The instant written by the formatter this source set's `platformDateFormat` builds for the locale the tag names, at
 * the lengths named, in the zone named, set in its language's typography. The jvm and android hold this file twice,
 * alike, and each declares its own `platformDateFormat`, `platformPatternOf` and `platformRepatterned`: the jvm's, in
 * `PlatformDateFormat.kt`, over `java.text`, and android's, in `IcuDateFormat.kt`, over `android.icu`, since android's
 * `java.text` follows the device's 12- or 24-hour setting and joins a date and a time with one space. The calendar is
 * always the Gregorian one, whatever calendar the locale keeps or its tag names: the locale is read with its `ca`
 * keyword set to `gregory`, since the pattern a locale's style writes is chosen by the locale's calendar, and a
 * Gregorian `Calendar` set on a Buddhist pattern would still write Thai's year without its era. So a Thai date carries
 * the year 2026 and the era that names it. A French date is set in French typography, `1er janv. 2027` with no-break
 * spaces (`geo.format.locale-services`).
 */
internal actual fun localeDateText(
    epochMilliseconds: Long,
    languageTag: String,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): String? {
    if (timeZone !in zones) return null
    return dateFormatOf(languageTag, timeZone, dateLength, timeLength).write(epochMilliseconds)
}

/**
 * The instant [epochMilliseconds] after the epoch written for [languageTag] in [timeZone] by the writer the calling
 * thread keeps under [key], built over the formatter [build] makes for the tag's Gregorian locale where it has none
 * ([writerOf]), or null where the runtime knows no zone of that name. A shape other than a date's lengths, a time
 * slider's moment on android, is written through here, so it is typeset as a date is.
 */
internal fun localeShapeText(
    key: String,
    epochMilliseconds: Long,
    languageTag: String,
    timeZone: String,
    build: (Locale) -> Format,
): String? {
    if (timeZone !in zones) return null
    return writerOf(key, languageTag, timeZone, build).write(epochMilliseconds)
}

/**
 * The writer the calling thread writes [languageTag]'s instants with at [dateLength] and [timeLength] in [timeZone], a
 * zone the runtime knows: the one it built before, which is then the one it used most recently, or one built now and
 * kept.
 */
internal fun dateFormatOf(
    languageTag: String,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): DateWriter =
    writerOf("$languageTag|$dateLength|$timeLength|$timeZone", languageTag, timeZone) { locale ->
        platformDateFormat(locale, timeZone, dateLength, timeLength)
    }

/**
 * The writer the calling thread keeps under [key] for [languageTag] in [timeZone], a zone the runtime knows: the one it
 * built before, or one built now over the formatter [build] makes for the tag's Gregorian locale, set in its
 * language's typography, and kept. Every shape an instant is written in goes through here, so every one is typeset
 * alike.
 */
internal fun writerOf(
    key: String,
    languageTag: String,
    timeZone: String,
    build: (Locale) -> Format,
): DateWriter {
    // Every thread holds a map from its first read on, which android annotates and the jvm does not.
    val held = checkNotNull(writers.get()) { "A thread holds its writers from its first read on." }
    return held[key] ?: typeset(languageTag, timeZone, build(gregorian(Locale.forLanguageTag(languageTag))))
        .also { built -> held[key] = built }
}

/**
 * A writer over [built], the formatter the locale services made for [languageTag] in [timeZone]: [built] itself where
 * the tag writes no French, and otherwise its pattern set in French typography, with a twin for the first of a month
 * where that day reads otherwise.
 */
private fun typeset(
    languageTag: String,
    timeZone: String,
    built: Format,
): DateWriter {
    val zone = TimeZone.getTimeZone(timeZone)
    if (!writesFrench(languageTag)) return DateWriter(built, null, zone)
    val pattern = platformPatternOf(built)
    val plain = frenchDatePattern(pattern, firstOfMonth = false)
    val first = frenchDatePattern(pattern, firstOfMonth = true)
    return DateWriter(
        platformRepatterned(built, plain),
        if (first == plain) null else platformRepatterned(built, first),
        zone,
    )
}

/**
 * `java.text`'s `DateFormat` for [locale] in the zone the IANA name [timeZone] names: the date at [dateLength],
 * the time of day at [timeLength], or both, joined as `getDateTimeInstance` joins them, and the date at
 * [DateLength.Long] where neither is named. Both the jvm and android carry it, and it writes the locale's own
 * digits.
 */
internal fun javaTextDateFormat(
    locale: Locale,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): DateFormat {
    val zone = TimeZone.getTimeZone(timeZone)
    val built =
        when {
            timeLength == null -> DateFormat.getDateInstance(styleOf(dateLength ?: DateLength.Long), locale)
            dateLength == null -> DateFormat.getTimeInstance(styleOf(timeLength), locale)
            else -> DateFormat.getDateTimeInstance(styleOf(dateLength), styleOf(timeLength), locale)
        }
    built.calendar = Calendar.getInstance(zone, locale)
    built.timeZone = zone
    return built
}

/**
 * [locale] with its calendar keyword set to the Gregorian calendar, `ca=gregory`, in place of any it
 * names, or [locale] itself where the builder refuses it, which no locale a language tag reads to is.
 */
internal fun gregorian(locale: Locale): Locale =
    try {
        Locale
            .Builder()
            .setLocale(locale)
            .setUnicodeLocaleKeyword("ca", "gregory")
            .build()
    } catch (refused: IllformedLocaleException) {
        locale
    }

/** The `java.text` style of [length]. */
private fun styleOf(length: DateLength): Int =
    when (length) {
        DateLength.Short -> DateFormat.SHORT
        DateLength.Medium -> DateFormat.MEDIUM
        DateLength.Long -> DateFormat.LONG
        DateLength.Full -> DateFormat.FULL
    }

/** The `java.text` style of [length]. */
private fun styleOf(length: TimeLength): Int =
    when (length) {
        TimeLength.Short -> DateFormat.SHORT
        TimeLength.Medium -> DateFormat.MEDIUM
    }
