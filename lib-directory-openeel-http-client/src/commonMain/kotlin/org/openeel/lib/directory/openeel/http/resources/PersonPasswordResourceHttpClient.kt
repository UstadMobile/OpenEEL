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
import org.openeel.datalayer.http.ext.appendCommonListParams
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.model.PersonPassword
import org.openeel.lib.directory.resources.PersonPasswordResource
import org.openeel.libutil.ext.appendEndpointSegments

class PersonPasswordResourceHttpClient(
    private val apiUrl: Url,
    private val httpClient: HttpClient,
    private val configureRequest: HttpRequestBuilder.() -> Unit,
) : PersonPasswordResource {

    private fun PersonPasswordResource.GetListParams.urlWithParams(): Url {
        return URLBuilder(apiUrl.appendEndpointSegments(PersonPasswordResource.ENDPOINT_NAME)).apply {
            parameters.appendCommonListParams(common)
        }.build()
    }

    override suspend fun listAll(listParams: PersonPasswordResource.GetListParams): DataLoadState<List<PersonPassword>> {
        return httpClient.getAsDataLoadState(
            url = listParams.urlWithParams(),
        ) {
            configureRequest()
        }
    }

    override fun listAllAsFlow(
        loadParams: DataLoadParams,
        listParams: PersonPasswordResource.GetListParams
    ): Flow<DataLoadState<List<PersonPassword>>> {
        return httpClient.getDataLoadResultAsFlow(
            urlFn = { listParams.urlWithParams() },
            dataLoadParams = loadParams,
        ) {
            configureRequest()
        }
    }


    override suspend fun store(list: List<PersonPassword>) {
        httpClient.post(
            apiUrl.appendEndpointSegments(PersonPasswordResource.ENDPOINT_NAME)
        ) {
            configureRequest()
            contentType(ContentType.Application.Json)
            setBody(list)
        }
    }

}