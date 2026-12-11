package org.openeel.lib.xapi.nanohttpd.ext

import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.Method
import io.ktor.http.Headers
import io.ktor.http.HeadersImpl
import io.ktor.http.Parameters
import io.ktor.http.ParametersImpl
import io.ktor.http.Url
import io.ktor.http.fromHttpToGmtDate
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import org.openeel.lib.dataloadstate.datetime.toGMTDate
import org.openeel.lib.xapi.exceptions.XapiException
import org.openeel.lib.xapi.model.XapiDocument
import org.openeel.lib.xapi.model.XapiDocumentByteArrayImpl
import org.openeel.lib.xapi.nanohttpd.XapiNanoHttpdApp.Companion.ENDPOINT_SEGMENT_INDEX
import org.openeel.lib.xapi.nanohttpd.request.ParsedIHTTPSession
import kotlin.time.Clock

/**
 * Determine if this request is an Alternative Request Syntax request as per:
 * https://github.com/adlnet/xAPI-Spec/blob/master/xAPI-Communication.md#13-alternate-request-syntax
 */
fun NanoHTTPD.IHTTPSession.isAlternativeRequestSyntax(): Boolean {
    if(method != Method.POST)
        return false

    //As per the spec: if this is an alternative request syntax request, then the query string
    //must contain the parameter "method" (lower case), and no other parameters.
    return queryParameterString != null && queryParameterString.contains("method=")
            && !queryParameterString.contains("&")
}

/**
 * Get the endpoint URL for this request - see [org.openeel.lib.xapi.nanohttpd.XapiNanoHttpdApp.localUrlForEndpoint]
 */
fun NanoHTTPD.IHTTPSession.endpointUrl(): Url {
    //Remove the first slash, then split into path segments. Because we are looking for the second
    //segment, the split limit is 3.
    val pathSegments = uri.substring(1).split("/", limit = 3)
    return Url(UrlEncoderUtil.decode(
        pathSegments[ENDPOINT_SEGMENT_INDEX])
    )
}

fun NanoHTTPD.IHTTPSession.headersAsKtorHeaders(): Headers {
    return HeadersImpl(headers.map { it.key to listOf(it.value) }.toMap())
}

/**
 * Convert the query parameters from the receiver IHTTPSession to Ktor
 * parameters.
 */
fun NanoHTTPD.IHTTPSession.parametersAsKtorParams(): Parameters {
    return ParametersImpl(parameters.toMap())
}

fun ParsedIHTTPSession.bodyAsXapiDocument(): XapiDocument {
    return XapiDocumentByteArrayImpl(
        type = headers["content-type"]
            ?: throw XapiException(400, "bodyAsXapiDocument: request has no content-type"),
        updated = headers["last-modified"]?.fromHttpToGmtDate() ?: Clock.System.now().toGMTDate(),
        contents = bodyBytes()
            ?: throw XapiException(400, "bodyAsXapiDocument: request has no body"),
    )
}