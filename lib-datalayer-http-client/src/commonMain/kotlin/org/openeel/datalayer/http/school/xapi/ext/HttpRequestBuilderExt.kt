package org.openeel.datalayer.http.school.xapi.ext

import io.ktor.client.plugins.retry
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.toHttpDate
import io.ktor.util.filter
import org.openeel.datalayer.http.schooldirectory.SchoolDirectoryEntryResourceHttpClient.Companion.DEFAULT_MAX_RETRIES
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.xapi.model.XapiDocument

/**
 * Set the given XapiDocument as the body. This will:
 *  a) set the Last-Modified header
 *  b) set the Content-Type header
 *  c) Set the body to use contents of the document (from its byte array)
 */
suspend fun HttpRequestBuilder.setXapiDocumentBody(
    document: XapiDocument
) {
    header(
        key = HttpHeaders.LastModified,
        value = document.updated.toHttpDate()
    )
    contentType(ContentType.parse(document.type))
    setBody(document.contentsAsByteArray())
}

internal fun HttpRequestBuilder.useRetryOnExceptionOrServerErrors(){
    retry {
        retryOnExceptionOrServerErrors(DEFAULT_MAX_RETRIES)
    }
}

private val EXCLUDE_HEADERS = listOf("host", "accept-encoding")

/**
 * Use the request headers and/or other settings on [DataLoadParams] on the receiver
 * [HttpRequestBuilder]. This will filter out headers that SHOULD NOT be sent e.g. host.
 */
fun HttpRequestBuilder.useDataLoadParams(
    dataLoadParams: DataLoadParams
) {
    headers.appendAll(
        stringValues = dataLoadParams.requestHeaders.filter { key, _ ->
            !EXCLUDE_HEADERS.any { it.equals(key, ignoreCase = true) }
        }
    )
}
