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
import org.openeel.datalayer.http.ext.appendIfNotNull
import org.openeel.datalayer.http.shared.paging.OffsetLimitHttpPagingSource
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.ext.firstOrNotFound
import org.openeel.lib.directory.model.Clazz
import org.openeel.lib.directory.paging.IPagingSourceFactory
import org.openeel.lib.directory.params.GetListCommonParams
import org.openeel.lib.directory.resources.ClassDirectoryResource
import org.openeel.lib.directory.resources.ClassDirectoryResource.Companion.PARAM_NAME_INVITE_CODE
import org.openeel.libutil.ext.appendEndpointSegments

class ClassDirectoryResourceHttpClient(
    private val apiUrl: Url,
    private val httpClient: HttpClient,
    private val configureRequest: HttpRequestBuilder.() -> Unit,
) : ClassDirectoryResource {

    private fun ClassDirectoryResource.GetListParams.urlWithParams(): Url {
        return URLBuilder(apiUrl.appendEndpointSegments(ClassDirectoryResource.ENDPOINT_NAME))
            .apply {
                parameters.appendCommonListParams(common)
                parameters.appendIfNotNull(PARAM_NAME_INVITE_CODE, inviteGuid)
            }
            .build()
    }

    override fun findByGuidAsFlow(guid: String): Flow<DataLoadState<Clazz>> {
        return httpClient.getDataLoadResultAsFlow<List<Clazz>>(
            urlFn = {
                ClassDirectoryResource.GetListParams(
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

    override suspend fun findByGuid(
        params: DataLoadParams,
        guid: String
    ): DataLoadState<Clazz> {
        return httpClient.getAsDataLoadState<List<Clazz>>(
            ClassDirectoryResource.GetListParams(
                GetListCommonParams(guid = guid)
            ).urlWithParams()
        ) {
            configureRequest()
        }.firstOrNotFound()
    }

    override fun listAsPagingSource(
        loadParams: DataLoadParams,
        params: ClassDirectoryResource.GetListParams
    ): IPagingSourceFactory<Int, Clazz> {
        return IPagingSourceFactory {
            OffsetLimitHttpPagingSource(
                baseUrlProvider = { params.urlWithParams() },
                httpClient = httpClient,
                typeInfo = typeInfo<List<Clazz>>(),
                requestBuilder = {
                    configureRequest()
                }
            )
        }
    }

    override suspend fun list(
        loadParams: DataLoadParams,
        params: ClassDirectoryResource.GetListParams
    ): DataLoadState<List<Clazz>> {
        return httpClient.getAsDataLoadState(
            url = params.urlWithParams()
        ) {
            configureRequest()
        }
    }

    override suspend fun store(list: List<Clazz>) {
        httpClient.post(
            apiUrl.appendEndpointSegments(ClassDirectoryResource.ENDPOINT_NAME)
        ) {
            configureRequest()
            contentType(ContentType.Application.Json)
            setBody(list)
        }
    }
}