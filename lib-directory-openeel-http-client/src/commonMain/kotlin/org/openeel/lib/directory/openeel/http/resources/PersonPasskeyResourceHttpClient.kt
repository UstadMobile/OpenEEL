package org.openeel.lib.directory.openeel.http.resources

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.contentType
import kotlinx.coroutines.flow.Flow
import org.openeel.datalayer.ext.getAsDataLoadState
import org.openeel.datalayer.ext.getDataLoadResultAsFlow
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.model.PersonPasskey
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.libutil.ext.appendEndpointSegments

class PersonPasskeyResourceHttpClient(
    private val apiUrl: Url,
    private val httpClient: HttpClient,
    private val configureRequest: HttpRequestBuilder.() -> Unit,
) : PersonPasskeyResource {

    private fun PersonPasskeyResource.GetListParams.urlWithParams(): Url {
        return URLBuilder(
            apiUrl.appendEndpointSegments(PersonPasskeyResource.ENDPOINT_NAME)
        ).apply {
            parameters.append(
                PersonPasskeyResource.PARAM_INCLUDE_REVOKED,
                includeRevoked.toString()
            )
        }.build()
    }


    override suspend fun listAll(
        listParams: PersonPasskeyResource.GetListParams
    ): DataLoadState<List<PersonPasskey>> {
        return httpClient.getAsDataLoadState<List<PersonPasskey>>(
            url = listParams.urlWithParams(),
        ) {
            configureRequest()
        }
    }

    override fun listAllAsFlow(
        listParams: PersonPasskeyResource.GetListParams
    ): Flow<DataLoadState<List<PersonPasskey>>> {
        return httpClient.getDataLoadResultAsFlow<List<PersonPasskey>>(
            urlFn = { listParams.urlWithParams() },
            dataLoadParams = DataLoadParams(),
        ) {
            configureRequest()
        }
    }

    override suspend fun store(list: List<PersonPasskey>) {
        httpClient.post(apiUrl.appendEndpointSegments(PersonPasskeyResource.ENDPOINT_NAME)) {
            configureRequest()
            contentType(ContentType.Application.Json)
            setBody(list)
        }
    }

}