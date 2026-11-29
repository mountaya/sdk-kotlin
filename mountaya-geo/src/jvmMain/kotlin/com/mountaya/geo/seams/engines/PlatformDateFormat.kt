package com.mountaya.geo

import java.text.Format
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * The formatter the jvm writes an instant with, for [locale] in the zone the IANA name [timeZone] names, at
 * [dateLength] and [timeLength]: `java.text`'s, [javaTextDateFormat], which reads no setting of the machine it
 * runs on, so a time keeps the locale's own clock. Android declares its own in `IcuDateFormat.kt`, since the
 * file that asks for it, `LocaleDateText.kt`, is held alike in both source sets.
 */
internal fun platformDateFormat(
    locale: Locale,
    timeZone: String,
    dateLength: DateLength?,
    timeLength: TimeLength?,
): Format = javaTextDateFormat(locale, timeZone, dateLength, timeLength)

/** The pattern [format], a formatter [platformDateFormat] built, resolved its locale's style to. */
internal fun platformPatternOf(format: Format): String = simpleDateFormatOf(format).toPattern()

/**
 * A copy of [format], a formatter [platformDateFormat] built, that writes [pattern] in place of its own, over the same
 * locale, calendar and zone, so a French date is typeset by the locale services' own fields.
 */
internal fun platformRepatterned(
    format: Format,
    pattern: String,
): Format = (simpleDateFormatOf(format).clone() as SimpleDateFormat).apply { applyPattern(pattern) }

/** [format] as the `SimpleDateFormat` every style of `java.text`'s `DateFormat` is. */
private fun simpleDateFormatOf(format: Format): SimpleDateFormat =
    checkNotNull(format as? SimpleDateFormat) {
        "java.text wrote a date style with ${format::class.qualifiedName}, which states no pattern to typeset."
    }
