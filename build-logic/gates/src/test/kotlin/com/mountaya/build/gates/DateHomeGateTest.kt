package com.mountaya.build.gates

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DateHomeGateTest {
    @Test
    fun aDateFormatterNamedOutsideTheHomeFails() {
        val moment =
            """
            package com.mountaya.elements

            import android.text.format.DateFormat
            import java.text.SimpleDateFormat
            import java.util.Locale

            fun moment(locale: Locale) = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEdMMMjmm"), locale)
            """
        val stamp =
            """
            package com.mountaya.geo

            fun stamp(at: java.time.Instant) = java.time.format.DateTimeFormatter.ISO_DATE.format(at)
            """
        val apple =
            """
            package com.mountaya.client

            import platform.Foundation.NSDateFormatter

            val written = NSDateFormatter()
            """
        val found =
            DateHomeGate
                .run(
                    Trees()
                        .add(
                            "mountaya-elements",
                            "androidMain",
                            mapOf("com/mountaya/elements/renderer/rules/Moment.kt" to moment),
                        ).add("mountaya-geo", "commonMain", mapOf("com/mountaya/geo/layers/rules/Stamp.kt" to stamp))
                        .add(
                            "mountaya-client",
                            "iosMain",
                            mapOf("com/mountaya/client/seams/engines/Written.kt" to apple),
                        ).build(),
                ).violations
                .joinToString("\n")

        for (named in listOf("`DateFormat`", "`SimpleDateFormat`", "`DateTimeFormatter`", "`NSDateFormatter`")) {
            assertTrue(named in found, "expected $named, got:\n$found")
        }
        assertTrue("mountaya-elements/androidMain/com/mountaya/elements/renderer/rules/Moment.kt:3" in found, found)
    }

    /** A sample app is held to the home as a module is: Trail writes its dates with Geo's `formatDateTime`. */
    @Test
    fun anExampleIsHeldToTheHomeToo() {
        val result =
            DateHomeGate.run(
                Trees()
                    .add(
                        "trail",
                        "main",
                        mapOf(
                            "com/example/trail/Cutoff.kt" to
                                "package com.example.trail\nval written = java.text.DateFormat.getDateInstance()",
                        ),
                    ).build(),
            )

        assertEquals(1, result.violations.size, result.violations.joinToString("\n"))
        assertTrue(result.violations.single().startsWith("trail/main/com/example/trail/Cutoff.kt:2"))
    }

    @Test
    fun theHomeOnEveryTargetAndTestsMayNameAFormatter() {
        val formatter = "package com.mountaya.geo\nimport java.text.SimpleDateFormat\nval format = SimpleDateFormat()"
        val result =
            DateHomeGate.run(
                Trees()
                    .add(
                        "mountaya-geo",
                        "jvmMain",
                        mapOf(
                            "com/mountaya/geo/seams/engines/LocaleDateText.kt" to formatter,
                            "com/mountaya/geo/seams/engines/PlatformDateFormat.kt" to formatter,
                        ),
                    ).add(
                        "mountaya-geo",
                        "androidMain",
                        mapOf("com/mountaya/geo/seams/engines/IcuDateFormat.kt" to formatter),
                    ).add(
                        "mountaya-geo",
                        "commonTest",
                        mapOf("com/mountaya/geo/format/rules/FormatDateTimeTest.kt" to formatter),
                    ).build(),
            )

        assertEquals(emptyList(), result.violations)
        assertEquals(0, result.checked)
        assertEquals(3, result.exempt)
    }

    /**
     * The home is a file, never a directory or a package: another seam beside it that names a formatter fails, and so
     * does a file of another module at the home's path.
     */
    @Test
    fun theHomeIsItsFilesAndNoFileBesideThem() {
        val formatter = "package com.mountaya.geo\nval format = java.text.DateFormat.getDateInstance()"
        val result =
            DateHomeGate.run(
                Trees()
                    .add(
                        "mountaya-geo",
                        "jvmMain",
                        mapOf("com/mountaya/geo/seams/engines/LocaleNumberText.kt" to formatter),
                    ).add(
                        "mountaya-elements",
                        "androidMain",
                        mapOf("com/mountaya/geo/seams/engines/LocaleDateText.kt" to formatter),
                    ).build(),
            )

        assertEquals(2, result.violations.size, result.violations.joinToString("\n"))
    }

    /** A comment or a string that names a formatter is no formatter. */
    @Test
    fun aCommentOrAStringNamesNoFormatter() {
        val prose =
            """
            package com.mountaya.geo

            /** Written by the home, never by `SimpleDateFormat` or `NSDateFormatter`. */
            val about = "DateTimeFormatter"
            """
        val result =
            DateHomeGate.run(
                Trees()
                    .add("mountaya-geo", "commonMain", mapOf("com/mountaya/geo/format/rules/About.kt" to prose))
                    .build(),
            )

        assertEquals(emptyList(), result.violations)
        assertEquals(1, result.checked)
    }
}
