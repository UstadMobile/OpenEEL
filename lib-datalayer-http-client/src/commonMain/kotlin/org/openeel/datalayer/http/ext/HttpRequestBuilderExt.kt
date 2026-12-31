package org.openeel.datalayer.http.ext

import io.ktor.client.plugins.retry
import io.ktor.client.request.HttpRequestBuilder

private const val DEFAULT_MAX_RETRIES = 3

internal fun HttpRequestBuilder.useRetryOnExceptionOrServerErrors() {
    retry {
        retryOnExceptionOrServerErrors(DEFAULT_MAX_RETRIES)
    }
}