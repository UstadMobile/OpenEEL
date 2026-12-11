package org.openeel.lib.xapi.nanohttpd.request

import fi.iki.elonen.NanoHTTPD

/**
 * Interface represents [NanoHTTPD.IHTTPSession] where [NanoHTTPD.IHTTPSession.parseBody] has been
 * called if the method supports a request body.
 *
 * When a request is received by NanoHTTPD that has a body and parseBody is not called then these
 * bytes remain unread in the stream (through keep-alive) and this will cause errors on subsequent
 * requests.
 */
interface ParsedIHTTPSession: NanoHTTPD.IHTTPSession {

    fun bodyBytes(): ByteArray?

}