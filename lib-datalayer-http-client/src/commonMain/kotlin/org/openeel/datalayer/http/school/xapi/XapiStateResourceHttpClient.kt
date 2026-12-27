package org.openeel.datalayer.http.school.xapi

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import org.openeel.datalayer.ext.bodyAsXapiDocument
import org.openeel.datalayer.ext.getAsDataLoadState
import org.openeel.datalayer.ext.getDataLoadResultAsFlow
import org.openeel.datalayer.http.school.xapi.ext.setXapiDocumentBody
import org.openeel.datalayer.http.school.xapi.ext.throwXapiExceptionIfNotSuccessful
import org.openeel.datalayer.http.school.xapi.ext.useDataLoadParams
import org.openeel.datalayer.http.school.xapi.ext.useRetryOnExceptionOrServerErrors
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.xapi.model.XapiDocument
import org.openeel.lib.xapi.resources.XapiStateResource
import org.openeel.libutil.ext.appendEndpointSegments

class XapiStateResourceHttpClient(
    private val xapiUrl: Url,
    private val httpClient: HttpClient,
    private val configureRequest: HttpRequestBuilder.() -> Unit,
    private val json: Json,
): XapiStateResource {

    private suspend fun XapiStateResource.MultiDocParams.urlWithParams(): Url {
        return URLBuilder(xapiUrl.appendEndpointSegments("activities/${XapiStateResource.ENDPOINT_NAME}")).also {
            it.parameters.appendAll(this.toParameters(json))
        }.build()
    }

    private suspend fun XapiStateResource.SingleDocumentParams.urlWithParams(): Url {
        return URLBuilder(xapiUrl.appendEndpointSegments("activities/${XapiStateResource.ENDPOINT_NAME}")).also {
            it.parameters.appendAll(this.toParameters(json))
        }.build()
    }

    override suspend fun getMultipleDocuments(
        params: XapiStateResource.MultiDocParams,
        dataLoadParams: DataLoadParams,
    ): DataLoadState<List<String>> {
        return httpClient.getAsDataLoadState<List<String>>(
            url = params.urlWithParams(),
        ) {
            useDataLoadParams(dataLoadParams)

            configureRequest()
            useRetryOnExceptionOrServerErrors()
        }
    }

    override suspend fun get(
        params: XapiStateResource.SingleDocumentParams,
        dataLoadParams: DataLoadParams,
    ): DataLoadState<XapiDocument> {
        return httpClient.getAsDataLoadState(
            url = params.urlWithParams(),
            bodyAdapter = {
                it.bodyAsXapiDocument()
            }
        ) {
            useDataLoadParams(dataLoadParams)

            configureRequest()
            useRetryOnExceptionOrServerErrors()
        }
    }

    override fun getAsFlow(
        params: XapiStateResource.SingleDocumentParams,
        dataLoadParams: DataLoadParams
    ): Flow<DataLoadState<XapiDocument>> {
        return httpClient.getDataLoadResultAsFlow(
            urlFn = { params.urlWithParams() },
            bodyAdapter = { it.bodyAsXapiDocument() },
        ) {
            useDataLoadParams(dataLoadParams)

            configureRequest()
            useRetryOnExceptionOrServerErrors()
        }
    }

    override suspend fun post(
        params: XapiStateResource.SingleDocumentParams,
        document: XapiDocument,
    ) {
        httpClient.post(params.urlWithParams()) {
            configureRequest()
            useRetryOnExceptionOrServerErrors()
            setXapiDocumentBody(document)
        }.throwXapiExceptionIfNotSuccessful()
    }

    override suspend fun put(
        params: XapiStateResource.SingleDocumentParams,
        document: XapiDocument,
    ) {
        httpClient.put(params.urlWithParams()) {
            configureRequest()
            useRetryOnExceptionOrServerErrors()
            setXapiDocumentBody(document)
        }.throwXapiExceptionIfNotSuccessful()
    }

    override suspend fun delete(params: XapiStateResource.SingleDocumentParams) {
        httpClient.delete(params.urlWithParams()) {
            configureRequest()
            useRetryOnExceptionOrServerErrors()
        }.throwXapiExceptionIfNotSuccessful()
    }
}
