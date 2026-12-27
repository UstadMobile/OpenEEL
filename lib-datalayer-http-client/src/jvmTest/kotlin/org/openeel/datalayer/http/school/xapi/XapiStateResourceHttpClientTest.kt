package org.openeel.datalayer.http.school.xapi

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.routing.route
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.openeel.libxapi.test.AbstractXapiStateResourceTest
import org.openeel.datalayer.http.server.XapiStateResourceRoute
import org.openeel.datalayer.ext.useTokenProvider
import org.openeel.datalayer.school.model.AuthToken
import org.openeel.lib.test.clientservertest.withEmbeddedDataSourceServer
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.lib.xapi.resources.XapiStateResource
import org.openeel.libutil.util.time.systemTimeInMillis
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ContentNegotiationClient

class XapiStateResourceHttpClientTest : AbstractXapiStateResourceTest() {

    @Rule
    @JvmField
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    val json = Json

    val httpClient = HttpClient(OkHttp) {
        install(ContentNegotiationClient) {
            json(json = json)
        }
    }

    override suspend fun withXapiDocumentResource(
        authenticatedAgents: GetAuthenticatedXapiAgentsUseCase,
        block: suspend (XapiStateResource) -> Unit
    ) {
        withEmbeddedDataSourceServer(
            dbDir = temporaryFolder.newFolder(),
            getAuthenticatedXapiAgentsUseCase =  authenticatedAgents,
            routingConfig = { context ->
                route("activities") {
                    XapiStateResourceRoute(
                        stateResource = {
                            context.datasourceContext.xapiResource.state
                        },
                        json = json,
                    )
                }
            }
        ) {
            val stateResource = XapiStateResourceHttpClient(
                xapiUrl = this.schoolUrl,
                httpClient = httpClient,
                configureRequest = {
                    useTokenProvider {
                        AuthToken("secret", systemTimeInMillis(), 3600)
                    }
                },
                json = json,
            )
            block(stateResource)
        }
    }

    @Test
    fun testMe() {

    }

}
