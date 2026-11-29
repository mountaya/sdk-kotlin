package com.mountaya.client

import com.mountaya.client.generated.DataSchema
import com.mountaya.conformance.ConformanceCase
import com.mountaya.conformance.ConformanceOutcome
import com.mountaya.conformance.ConformanceRunner
import com.mountaya.conformance.FixtureValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.TestScope
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.json.JsonElement

/**
 * `transport.client-header`: the case's requests of one kind made on the test's virtual time, each
 * answered with the next status the case lists, answered with the values every request carried under
 * `X-Mountaya-Client`, this SDK's own written as the fixture writes it, or with the class a call refused
 * before any request is refused with.
 *
 * The version a request names is [CLIENT_VERSION], which the build prints from the version catalog's
 * `mountaya`, the one version every module is published at, held to the fixture's form before the case
 * runs. A `rest` case calls its operation by its declaration, a read sent with `GET` declared
 * idempotent, a `tiles` case the printed `getTileLayers`, a `data` case the printed `directions`, a
 * stream case the printed stream's open, and a `map` case asks the client for the headers its hook
 * gives a map's own request. What a call returns or raises once a request left is the server's answer,
 * which no case asks about.
 */
object TransportClientHeaderRunner : ConformanceRunner {
    /** The code of the one entry an answer of each status but 200 carries, as the ladder codes it. */
    private val codes = mapOf(403 to "FORBIDDEN", 503 to "SERVICE_UNAVAILABLE")

    override suspend fun run(
        scope: TestScope,
        case: ConformanceCase,
    ): ConformanceOutcome {
        val constants = case.root("constants")
        val language = "kotlin"
        val identity = "mountaya-$language/$CLIENT_VERSION"
        if (constants.items("languages").none { (it as? FixtureValue.Text)?.value == language }) {
            throw AssertionError("the fixture's `languages` names no `$language`")
        }
        if (!Regex(constants.text("versionPattern")).matches(CLIENT_VERSION)) {
            throw AssertionError("the package's version $CLIENT_VERSION is not the form the API reads")
        }
        if (identity.encodeToByteArray().size > constants.number("maxValueBytes")) {
            throw AssertionError("`$identity` is longer than the API reads")
        }
        // The values a request's headers carry under the header, its name read in any letter case.
        val header = HeaderLookup.asciiLowercase(constants.text("header"))

        fun valuesOf(headers: Map<String, String>): FixtureValue =
            FixtureValue.Array(
                headers.entries.filter { HeaderLookup.asciiLowercase(it.key) == header }.map { (_, value) ->
                    FixtureValue.Text(if (value == identity) "mountaya-{language}/{version}" else value)
                },
            )

        val input = case.fields
        val request = input.text("request")
        val success =
            if (request == "data") {
                """{"data":{"directions":{"routes":[]}}}""".encodeToByteArray()
            } else {
                Scripted.emptySuccess
            }
        val replies =
            (if (input["answers"] == null) emptyList() else input.items("answers")).map { answer ->
                val status =
                    (answer as? FixtureValue.Number)?.value?.toInt()
                        ?: throw AssertionError("an answer is not a status")
                if (status == 200) {
                    Scripted.Reply.Answer(status, body = success)
                } else {
                    val code = codes[status] ?: throw AssertionError("no code is written for the status $status")
                    Scripted.Reply.Answer(status, body = Scripted.errorBody(code))
                }
            }
        val credential =
            when (val named = input.textOrNull("credential") ?: "publishable") {
                "publishable" -> Scripted.session
                "secret" -> Credential.Secret("sk_test_abc")
                else -> throw AssertionError("no credential is called `$named`")
            }
        // An attempt the script did not foresee is answered with a 404, which nothing repeats and which
        // ends either stream, so it is listed with the rest rather than waited on.
        val exchange =
            Scripted.Exchange(
                scope,
                replies,
                exhausted = Scripted.Reply.Answer(404, body = Scripted.errorBody("NOT_FOUND")),
            )
        val client = Scripted.client(scope, exchange, credential, Scripted.twoQuickRetries)
        try {
            when (request) {
                "rest" -> {
                    val method = input.text("method")
                    val declaration =
                        OperationDeclaration(
                            "callThing",
                            method,
                            idempotent = method == "GET",
                            credentials =
                                CredentialDeclaration(
                                    requiresSecretKey = Scripted.flag(input, "requiresSecretKey"),
                                    takesNoCredential = Scripted.flag(input, "takesNoCredential"),
                                ),
                        )
                    client.send(
                        declaration,
                        "/v1/things",
                        JsonElement.serializer(),
                        JsonElement.serializer().nullable,
                        headers = Scripted.headers(input),
                    )
                }

                "tiles" -> {
                    client.tiles.getTileLayers()
                }

                "data" -> {
                    client.data.directions(
                        DataSchema.DirectionsInput(
                            DataSchema.ActivitySlug("HIKING"),
                            listOf(listOf(6.86, 45.83), listOf(6.87, 45.84)),
                        ),
                    )
                }

                "agent" -> {
                    client.agent.runs
                        .getAgentRunEvents("ru")
                        .collect()
                }

                "collaboration" -> {
                    client.studio.collab
                        .getItineraryEvents("it")
                        .collect()
                }

                "map" -> {
                    return outcome(listOf(valuesOf(client.mapRequestHeaders(Url(input.text("url"))).orEmpty())), null)
                }

                else -> {
                    throw AssertionError("no request is called `$request`")
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            // A failure before any request is a refusal; one after is the server's answer.
            if (exchange.sent.isEmpty()) return outcome(emptyList(), Scripted.className(failed))
        }
        return outcome(exchange.sent.map { valuesOf(it.request.headers) }, null)
    }

    private fun outcome(
        requests: List<FixtureValue>,
        refused: String?,
    ): ConformanceOutcome =
        ConformanceOutcome.Value(
            Scripted.objectOf("refused" to Scripted.text(refused), "requests" to FixtureValue.Array(requests)),
        )
}
