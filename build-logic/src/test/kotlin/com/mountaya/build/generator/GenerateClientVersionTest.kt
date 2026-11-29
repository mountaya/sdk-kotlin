package com.mountaya.build.generator

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GenerateClientVersionTest {
    @Test
    fun theVersionIsPrintedAsAnInternalConstantOfThePackageItIsGiven() {
        assertEquals(
            """
            // GENERATED FILE. DO NOT EDIT.
            //
            // Printed by `generateClientVersion` from `mountaya` in gradle/libs.versions.toml,
            // which every build prints again.

            package com.mountaya.client

            /** The version every module of this SDK is published at, the catalog's `mountaya`. */
            internal const val CLIENT_VERSION: String = "0.1.0"

            """.trimIndent(),
            GenerateClientVersion.source("com.mountaya.client", "0.1.0"),
        )
    }

    /** Every version in the form the API reads is printed as the catalog writes it. */
    @Test
    fun aVersionInTheFormTheApiReadsIsPrintedAsTheCatalogWritesIt() {
        for (version in listOf("0.0.0", "0.2.0", "1.10.0", "999999999.999999999.999999999")) {
            val printed = GenerateClientVersion.source("com.example", version)

            assertTrue(printed.endsWith("internal const val CLIENT_VERSION: String = \"$version\"\n"), printed)
        }
    }

    /**
     * The version rides every request in a header the API reads only as `MAJOR.MINOR.PATCH`, each part one to nine
     * digits with no leading zero, so any other, a prerelease's or a build's suffix among them, is refused at the build.
     */
    @Test
    fun aVersionTheApiDoesNotReadIsRefused() {
        for (version in listOf(
            "0.2.0-SNAPSHOT",
            "1.2.0-rc.1",
            "1.2.0+build.7",
            "v0.2.0",
            "01.2.0",
            "1.02.0",
            "1.2",
            "1.2.0.0",
            "1000000000.0.0",
            "1.2.0\n",
            "",
            " 0.1.0",
            "\"0.1.0\"",
        )) {
            val error =
                assertFailsWith<IllegalArgumentException> { GenerateClientVersion.source("com.example", version) }

            assertTrue(error.message.orEmpty().contains("no MAJOR.MINOR.PATCH"), version)
        }
    }
}
