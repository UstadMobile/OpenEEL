package org.openeel.datalayer.http.school.xapi

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.lib.xapi.resources.XapiActivitiesResource
import org.openeel.lib.xapi.resources.XapiActivityProfileResource
import org.openeel.lib.xapi.resources.XapiAgentProfileResource
import org.openeel.lib.xapi.resources.XapiAgentsResource
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.xapi.resources.XapiStateResource
import org.openeel.lib.xapi.resources.XapiStatementsResource

/**
 * An KTOR HTTP Client implementation of [XapiResource].
 *
 * @param xapiUrl the URL of the xAPI endpoint to connect to e.g. https://example.org/xapi
 * @param httpClient KTOR [HttpClient] to use to send requests
 * @param configureRequest function block used to provide authentication / adjust a request.
 * @param json [Json] instance to use for serialization/deserialization
 *
 */
class XapiResourceHttpClient(
    private val xapiUrl: Url,
    private val httpClient: HttpClient,
    private val configureRequest: HttpRequestBuilder.() -> Unit,
    private val json: Json,
): XapiResource {

    override val statements: XapiStatementsResource by lazy {
        XapiStatementsResourceHttpClient(
            xapiUrl = xapiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
            json = json,
        )
    }

    override val agents: XapiAgentsResource
        get() = TODO("Not yet implemented")

    override val activities: XapiActivitiesResource
        get() = TODO("Not yet implemented")

    override val state: XapiStateResource by lazy {
        XapiStateResourceHttpClient(
            xapiUrl = xapiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
            json = json,
        )
    }

    override val activityProfile: XapiActivityProfileResource by lazy {
        XapiActivityProfileResourceHttpClient(
            xapiUrl = xapiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val agentProfile: XapiAgentProfileResource by lazy {
        XapiAgentProfileResourceHttpClient(
            xapiUrl = xapiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
            json = json,
        )
    }

    override fun close() {
        //Does nothing yet
    }
}