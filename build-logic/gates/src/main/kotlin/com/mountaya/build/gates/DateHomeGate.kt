package com.mountaya.build.gates

import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

/**
 * DateHomeGate holds every date this SDK writes for a reader to Geo's one date home (SPEC section 8).
 *
 * The home, `seams/engines/LocaleDateText.kt` with the formatters each target builds it over, writes an instant
 * through the platform's locale services and then sets a French date in French typography: the first of a month
 * beside its month is `1er`, and every space inside the date a no-break space (`geo.format.locale-services`). A
 * date written by a formatter named anywhere else compiles, reads right in English, and writes `1 janv. 2027` to
 * every French reader of the surface it sits on, beside one that writes `1er janv. 2027`. So a date formatter of
 * any platform is refused outside the home, in every main source set of every module and in Trail's, read with the
 * compiler's parser, so a comment or a string never matches.
 *
 * What is not read, and why: a duration or a moment relative to now, which names no day of a month; and a timestamp
 * written for a machine, `Instant.toString()`, which no reader is shown.
 */
object DateHomeGate {
    /** The task name the root build registers this gate under. */
    const val NAME = "checkDateHome"

    /** Why a date formatter is refused outside the home. */
    private const val BECAUSE =
        "a date a reader is shown is written by Geo's one date home, which sets a French date in French typography"

    /** The date formatters of every platform this SDK builds for, by the simple name a file names them by. */
    private val REFUSED =
        mapOf(
            "DateFormat" to "java.text's, android.icu's and android.text.format's",
            "SimpleDateFormat" to "java.text's and android.icu's",
            "DateFormatSymbols" to "java.text's and android.icu's, whose words assemble a date",
            "DateTimeFormatter" to "java.time's",
            "DateTimeFormatterBuilder" to "java.time's",
            "DateIntervalFormat" to "android.icu's",
            "DateTimePatternGenerator" to "android.icu's",
            "DateUtils" to "android.text.format's",
            "NSDateFormatter" to "Foundation's",
            "NSDateIntervalFormatter" to "Foundation's",
        )

    /**
     * The files of the home, by their module and their path below a source set's directory, on every target that
     * holds them, each with the sentence that says why it names a date formatter.
     */
    val HOME: Map<String, String> =
        mapOf(
            "mountaya-geo:com/mountaya/geo/seams/engines/LocaleDateText.kt" to
                "The home itself, the actual of each target: it builds the platform's formatter, typesets its " +
                "pattern and writes every instant Geo and the elements write for a reader.",
            "mountaya-geo:com/mountaya/geo/seams/engines/PlatformDateFormat.kt" to
                "The jvm's formatter of the home, java.text's, with the pattern it resolved to and its typeset twin.",
            "mountaya-geo:com/mountaya/geo/seams/engines/IcuDateFormat.kt" to
                "Android's formatters of the home, ICU's, a date's lengths and a time slider's moment, with the " +
                "pattern each resolved to and its typeset twin.",
        )

    /** Runs the gate over the main source sets of [trees]. */
    fun run(trees: List<SourceTree>): GateResult {
        val violations = mutableListOf<String>()
        var checked = 0
        var exempt = 0

        KotlinParser().use { parser ->
            for (source in trees.filterNot { it.isTest }.kotlinFiles()) {
                if (source.isGenerated) continue
                if ("${source.tree.module}:${source.segments.joinToString("/")}" in HOME) {
                    exempt += 1
                    continue
                }
                checked += 1
                val file = parser.parse(source.file)

                val references =
                    file.collectDescendantsOfType<KtNameReferenceExpression>().map {
                        it.getReferencedName() to it.line()
                    }
                val typeNames =
                    file.collectDescendantsOfType<KtUserType>().mapNotNull { type ->
                        type.referencedName?.let { name -> name to type.line() }
                    }
                for ((name, line) in references + typeNames) {
                    val whose = REFUSED[name] ?: continue
                    violations += "${source.display}:$line: names `$name`, $whose formatter, and $BECAUSE."
                }
            }
        }
        return GateResult(NAME, checked, exempt, violations.distinct())
    }
}
