package org.openeel.datalayer.ext

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.etag
import io.ktor.http.isSuccess
import org.openeel.lib.dataloadstate.DataErrorResult
import org.openeel.lib.dataloadstate.DataLoadMetaInfo
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataReadyState
import org.openeel.lib.dataloadstate.NoDataLoadedState
import org.openeel.lib.dataloadstate.throwable.HttpErrorResponseException

fun HttpResponse.dataLoadMetaInfo(
    validationInfoKey: Long = 0
): DataLoadMetaInfo{
    val varyHeader = headers.getAll(HttpHeaders.Vary)
        ?.joinToString(separator = ",")

    return DataLoadMetaInfo(
        url = request.url,
        lastModified = lastModifiedAsLong(),
        etag = etag(),
        consistentThrough = consistentThrough(),
        varyHeader = varyHeader,
        permissionsLastModified = permissionsLastModified(),
        validationInfoKey = validationInfoKey,
        headers = headers,
    )
}


suspend fun <T: Any> HttpResponse.toDataLoadState(
    validationInfoKey: Long = 0,
    bodyAdapter: suspend (HttpResponse) -> T
): DataLoadState<T> {

    val metaInfo = dataLoadMetaInfo(validationInfoKey = validationInfoKey)
    return when {
        status == HttpStatusCode.NotModified -> {
            NoDataLoadedState.notModified(metaInfo = metaInfo)
        }

        status == HttpStatusCode.NotFound -> {
            NoDataLoadedState.notFound(metaInfo = metaInfo)
        }

        status.isSuccess() -> {
            DataReadyState(
                data = bodyAdapter(this),
                metaInfo = metaInfo
            )
        }

        else -> {
            DataErrorResult(
                error = HttpErrorResponseException(status.value, status.description),
                metaInfo = metaInfo,
            )
        }
    }
}

