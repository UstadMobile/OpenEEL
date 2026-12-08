package org.openeel.lib.xapi.nanohttpd

import fi.iki.elonen.NanoHTTPD.Response
import org.openeel.lib.xapi.nanohttpd.request.ParsedIHTTPSession

/**
 * Interface for NanoHttpdXapiResource respnoders
 */
interface NanoHttpdXapiResponder {

    suspend fun serveXapiEndpoint(
        session: ParsedIHTTPSession,
        pathSegments: List<String>,
    ): Response

}