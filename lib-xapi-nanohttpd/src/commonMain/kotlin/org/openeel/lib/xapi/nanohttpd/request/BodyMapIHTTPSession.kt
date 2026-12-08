package org.openeel.lib.xapi.nanohttpd.request

import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.Method
import java.io.File

/**
 * Implementation of [ParsedIHTTPSession]
 */
class BodyMapIHTTPSession(
    private val session: NanoHTTPD.IHTTPSession
) : NanoHTTPD.IHTTPSession by session, ParsedIHTTPSession {

    private val bodyMap = mutableMapOf<String, String>()

    init {
        if(method in METHODS_WITH_BODY_EXPECTED)
            parseBody(bodyMap)
    }

    override fun bodyBytes(): ByteArray? {
        return if(method == Method.PUT) {
            //NanoHTTPD will always put the content of a PUT body into a temp file, with the path in the "content" key
            //As per:
            // https://github.com/NanoHttpd/nanohttpd/blob/nanohttpd-project-2.3.1/core/src/main/java/fi/iki/elonen/NanoHTTPD.java#L1188
            val tmpFileName = bodyMap["content"]
            tmpFileName?.let { File(it).readBytes() }
        }else if(method == Method.POST) {
            //NanoHTTPD will put small (less than 1024 bytes) content into the memory, otherwise it will make a file
            //As per:
            // https://github.com/NanoHttpd/nanohttpd/blob/nanohttpd-project-2.3.1/core/src/main/java/fi/iki/elonen/NanoHTTPD.java#L1136
            val mapContent = bodyMap["postData"] ?: return null
            val tmpFile = File(mapContent)
            if(tmpFile.exists()) {
                tmpFile.readBytes()
            }else {
                mapContent.encodeToByteArray()
            }
        }else {
            null
        }
    }

    companion object {

        val METHODS_WITH_BODY_EXPECTED = listOf(
            Method.PUT, Method.POST, Method.PATCH,
        )

    }
}