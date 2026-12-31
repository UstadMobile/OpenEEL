package org.openeel.lib.directory.openeel.http.resources

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.util.reflect.typeInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.openeel.datalayer.ext.getAsDataLoadState
import org.openeel.datalayer.ext.getDataLoadResultAsFlow
import org.openeel.datalayer.http.ext.appendCommonListParams
import org.openeel.datalayer.http.shared.paging.OffsetLimitHttpPagingSource
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.ext.firstOrNotFound
import org.openeel.lib.directory.model.SchoolPermissionGrant
import org.openeel.lib.directory.paging.IPagingSourceFactory
import org.openeel.lib.directory.params.GetListCommonParams
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource
import org.openeel.libutil.ext.appendEndpointSegments

/**
 * @property configureRequest block that will apply request authentication etc as required
 */
class SchoolPermissionGrantResourceHttpClient(
    private val apiUrl: Url,
    private val httpClient: HttpClient,
    private val configureRequest: HttpRequestBuilder.() -> Unit,
) : SchoolPermissionGrantResource {

    private fun SchoolPermissionGrantResource.GetListParams.urlWithParams(): Url {
        return URLBuilder(apiUrl.appendEndpointSegments(SchoolPermissionGrantResource.ENDPOINT_NAME))
            .apply {
                parameters.appendCommonListParams(common)
            }
            .build()
    }

    override fun findByGuidAsFlow(guid: String): Flow<DataLoadState<SchoolPermissionGrant>> {
        return httpClient.getDataLoadResultAsFlow<List<SchoolPermissionGrant>>(
            urlFn = {
                SchoolPermissionGrantResource.GetListParams(
                    GetListCommonParams(guid = guid)
                ).urlWithParams()
            },
            dataLoadParams = DataLoadParams()
        ) {
            configureRequest()
        }.map {
            it.firstOrNotFound()
        }
    }

    override suspend fun findByGuid(params: DataLoadParams, guid: String): DataLoadState<SchoolPermissionGrant> {
        return httpClient.getAsDataLoadState<List<SchoolPermissionGrant>>(
            SchoolPermissionGrantResource.GetListParams(
                GetListCommonParams(guid = guid)
            ).urlWithParams()
        ) {
            configureRequest()
        }.firstOrNotFound()
    }

    override fun listAsPagingSource(
        loadParams: DataLoadParams,
        params: SchoolPermissionGrantResource.GetListParams,
    ): IPagingSourceFactory<Int, SchoolPermissionGrant> {
        return IPagingSourceFactory {
            OffsetLimitHttpPagingSource(
                baseUrlProvider = { params.urlWithParams() },
                httpClient = httpClient,
                typeInfo = typeInfo<List<SchoolPermissionGrant>>(),
                requestBuilder = {
                    configureRequest()
                }
            )
        }
    }

    override suspend fun list(
        loadParams: DataLoadParams,
        params: SchoolPermissionGrantResource.GetListParams,
    ): DataLoadState<List<SchoolPermissionGrant>> {
        return httpClient.getAsDataLoadState(
            url = params.urlWithParams()
        ) {
            configureRequest()
        }
    }

    override suspend fun store(list: List<SchoolPermissionGrant>) {
        httpClient.post(
            apiUrl.appendEndpointSegments(SchoolPermissionGrantResource.ENDPOINT_NAME)
        ) {
            configureRequest()
            contentType(ContentType.Application.Json)
            setBody(list)
        }
    }
}
