package org.openeel.lib.xapi.nanohttpd.ext

import fi.iki.elonen.NanoHTTPD
import org.openeel.lib.xapi.XapiResourceFactory
import org.openeel.lib.xapi.resources.XapiResource

suspend fun XapiResourceFactory.provideXapiResourceForSession(
    session: NanoHTTPD.IHTTPSession
): XapiResource {
    return getXapiResource(
        endpoint = session.endpointUrl(),
        authentication = session.headers["authorization"]
    )
}
