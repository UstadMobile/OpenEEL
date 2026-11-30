package org.openeel.lib.dataloadstate.throwable

const val HTTP_STATUS_UNWRAP_MAX_DEPTH_COUNT = 20

internal val PERMANENT_ERROR_CODES = listOf(
    400, 401, 403, 404, 405, 422, 451
)


/**
 * Some exceptions map to a particular http status code This interface makes it easier for http
 * server and client components to handle exceptions e.g. an http server's exception handling can
 * simply catch the exception and then set the status code directly.
 */
interface ExceptionWithHttpStatusCode {

    val statusCode: Int

}

class ExceptionWithHttpStatusCodeWrapper internal constructor(
    cause: Throwable?,
    message: String?,
    override val statusCode: Int
): Exception(message, cause), ExceptionWithHttpStatusCode

fun Throwable.withHttpStatus(statusCode: Int): Exception {
    return ExceptionWithHttpStatusCodeWrapper(this, message, statusCode)
}

fun Throwable.unwrapHttpStatusCode(
    maxDepth: Int = HTTP_STATUS_UNWRAP_MAX_DEPTH_COUNT,
): Int? {
    var throwable: Throwable? = this

    var depthCount: Int = 0
    while (throwable != null && depthCount < maxDepth) {
        if (throwable is ExceptionWithHttpStatusCode) {
            return throwable.statusCode
        }
        throwable = throwable.cause
        depthCount++
    }

    return null
}

/**
 * Check if this throwable has an underlying http error code, and if so, if the error is permanent
 *
 * @return true if there is an underlying http status code that represents a permanent error (e.g.
 *         the request should not be retried), false if there is an http status code that does not
 *         represent a permanent error, null otherwise.
 */
fun Throwable.isPermanentHttpError(): Boolean? {
    return unwrapHttpStatusCode()?.let { it in PERMANENT_ERROR_CODES }
}

