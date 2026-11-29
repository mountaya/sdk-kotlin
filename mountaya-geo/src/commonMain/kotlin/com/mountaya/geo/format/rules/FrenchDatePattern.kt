package com.mountaya.geo

/** The space a French date sets in place of every space inside it, so that it never breaks across two lines. */
private const val NO_BREAK_SPACE = '\u00A0'

/** The spaces a locale's pattern writes inside a date: the plain one, the thin one and the narrow no-break one. */
private val innerSpaces = setOf(' ', '\u2009', '\u202F')

/** What a French date writes for its day on the first of a month, beside the month. */
private const val FIRST_OF_MONTH = "1er"

/** The one field a day written in one digit is, the only one the first of a month is written `1er` in. */
private const val DAY_IN_ONE_DIGIT = "d"

/** The letters of the fields that write a month: its form in a date, and its form on its own. */
private val monthFields = setOf('M', 'L')

/** The fewest letters of a month's field that write it as a word, `MMM`; one or two write its digits. */
private const val MONTH_AS_A_WORD = 3

/** The apostrophe that opens and closes a quoted literal of a pattern, and that two of in a row write. */
private const val QUOTE = '\''

/** The milliseconds in a day. */
private const val MILLISECONDS_PER_DAY = 86_400_000L

/** The days from 0000-03-01 to the epoch, in the proleptic Gregorian calendar. */
private const val DAYS_FROM_MARCH_ZERO_TO_EPOCH = 719_468L

/** The days in a Gregorian era of 400 years. */
private const val DAYS_PER_ERA = 146_097L

/** PatternRun is one run of a pattern as it reads: a field, written as its letters are, or literal text, unquoted. */
private class PatternRun(
    /** The field's letters, or the literal text as it reads. */
    val text: String,
    /** Whether the run is a field. */
    val isField: Boolean,
)

/**
 * Returns whether [languageTag] names a locale that writes French, whatever its region: `fr`, `fr-FR`, `fr-CA` and
 * `fr-CH` alike, a date in which is set in French typography ([frenchDatePattern]).
 */
internal fun writesFrench(languageTag: String): Boolean = primaryLanguageOf(languageTag) == "fr"

/**
 * Returns [pattern], the pattern a platform's locale services resolved a French date, time of day or moment to, set
 * in French typography, which no platform's locale services apply (`geo.format.locale-services`): every space of its
 * literal text, quoted or not, plain, thin or narrow, is a no-break space, so the date never breaks across two
 * lines, the space that joins a date and a time among them; and, where [firstOfMonth] says the instant falls on the
 * first of its month in the zone it is placed in and the pattern writes its month as a word, `MMM`, `MMMM` or the
 * narrow `MMMMM` (or the `L` forms), its day written in one digit, `d`, is the ordinal `1er`, `1er janv. 2027` and
 * `vendredi 1er janvier 2027`. A day written in two digits, `dd`, stays as the locale writes it, `01/01/2027`, and so
 * does a day beside a month in digits, `d/MM/yy` writing `1/01/27` in Belgian French. Every field keeps its letters, so the locale services still write each one:
 * the typography is applied to what they write, and nothing is assembled.
 *
 * The pattern is read as ICU and Foundation read one: an ASCII letter outside quotes is a field, a run of one letter
 * being one field, `'` opens and closes a quoted literal, and `''` is one apostrophe, inside quotes or out. The
 * pattern answered quotes each run of literal text that holds a letter, and no other.
 */
internal fun frenchDatePattern(
    pattern: String,
    firstOfMonth: Boolean,
): String {
    val runs = patternRuns(pattern)
    val ordinal =
        firstOfMonth && runs.any { it.isField && it.text.first() in monthFields && it.text.length >= MONTH_AS_A_WORD }
    val written = StringBuilder()
    val literal = StringBuilder()
    for (run in runs) {
        when {
            run.isField && ordinal && run.text == DAY_IN_ONE_DIGIT -> {
                literal.append(FIRST_OF_MONTH)
            }

            run.isField -> {
                written.append(quoted(literal))
                literal.clear()
                written.append(run.text)
            }

            else -> {
                for (char in run.text) literal.append(if (char in innerSpaces) NO_BREAK_SPACE else char)
            }
        }
    }
    return written.append(quoted(literal)).toString()
}

/**
 * Returns the day of its month that [wallMilliseconds] falls on, a wall clock's reading in milliseconds since the
 * epoch, the offset of the zone it is read in already added, in the proleptic Gregorian calendar: 1 for
 * 2027-01-01T00:00:00 and for its last millisecond, 31 for the millisecond before it.
 */
internal fun dayOfMonthAt(wallMilliseconds: Long): Int {
    // The civil date of a count of days, as Howard Hinnant's `civil_from_days` reads it: the year is counted from
    // March, so a leap day is the last day of its year, and an era is the 400 years the calendar repeats over.
    val days = wallMilliseconds.floorDiv(MILLISECONDS_PER_DAY) + DAYS_FROM_MARCH_ZERO_TO_EPOCH
    val era = days.floorDiv(DAYS_PER_ERA)
    val dayOfEra = days - era * DAYS_PER_ERA
    val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthFromMarch = (5 * dayOfYear + 2) / 153
    return (dayOfYear - (153 * monthFromMarch + 2) / 5 + 1).toInt()
}

/** The runs [pattern] reads as, in order, each quoted literal unquoted and each `''` read as one apostrophe. */
private fun patternRuns(pattern: String): List<PatternRun> {
    val runs = mutableListOf<PatternRun>()
    val literal = StringBuilder()
    var quoted = false
    var at = 0
    while (at < pattern.length) {
        val char = pattern[at]
        when {
            char == QUOTE && pattern.getOrNull(at + 1) == QUOTE -> {
                literal.append(QUOTE)
                at += 2
            }

            char == QUOTE -> {
                quoted = !quoted
                at += 1
            }

            !quoted && char.isAsciiLetter() -> {
                if (literal.isNotEmpty()) runs += PatternRun(literal.toString(), isField = false)
                literal.clear()
                var end = at
                while (end < pattern.length && pattern[end] == char) end += 1
                runs += PatternRun(pattern.substring(at, end), isField = true)
                at = end
            }

            else -> {
                literal.append(char)
                at += 1
            }
        }
    }
    if (literal.isNotEmpty()) runs += PatternRun(literal.toString(), isField = false)
    return runs
}

/** Returns [literal] as a pattern writes it: its apostrophes doubled, and quoted where it holds a letter. */
private fun quoted(literal: CharSequence): String {
    val apostrophes = literal.toString().replace("$QUOTE", "$QUOTE$QUOTE")
    return if (literal.any { it.isAsciiLetter() }) "$QUOTE$apostrophes$QUOTE" else apostrophes
}

/** Whether the character is an ASCII letter, which a pattern reads as a field outside quotes. */
private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'
