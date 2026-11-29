package com.mountaya.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClientIdentityTest {
    /**
     * The form the API reads a version in (`transport.client-header`): `MAJOR.MINOR.PATCH`, each part one to nine
     * ASCII digits with no leading zero but a lone `0`. A version in any other form, a prerelease's or a build's
     * suffix among them, reads as this SDK with no version.
     */
    private val release = Regex("""^(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})$""")

    @Test
    fun aRequestNamesTheSdkByItsLanguageAndTheVersionTheModulesArePublishedAt() {
        assertEquals("X-Mountaya-Client", CLIENT_HEADER)
        assertEquals("mountaya-kotlin/$CLIENT_VERSION", ClientIdentity.value)
    }

    /** The version is the SDK's own, never the contract tag, which starts with a `v`, and a header carries it. */
    @Test
    fun theVersionIsTheSdksOwnInTheFormTheApiReadsAndAHeaderCarriesIt() {
        assertTrue(release.matches(CLIENT_VERSION), CLIENT_VERSION)
        assertTrue(HeaderValue.isCarried(ClientIdentity.value))
    }

    @Test
    fun theFormTheApiReadsIsThreePartsOfOneToNineDigitsWithNoLeadingZero() {
        for (version in listOf("0.0.0", "0.2.0", "1.10.0", "999999999.999999999.999999999")) {
            assertTrue(release.matches(version), version)
        }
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
        )) {
            assertFalse(release.matches(version), version)
        }
    }
}
