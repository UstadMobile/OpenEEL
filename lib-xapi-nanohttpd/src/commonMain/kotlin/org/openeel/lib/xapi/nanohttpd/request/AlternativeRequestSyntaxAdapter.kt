package org.openeel.lib.xapi.nanohttpd.request

import fi.iki.elonen.NanoHTTPD
import io.ktor.http.ParametersImpl
import io.ktor.http.formUrlEncode
import io.ktor.http.parseQueryString

/**
 * As per the xAPI spec requests can use an Alternate Request Syntax to facilitate
 * cross-domain tracking for browsers that don't implement Cross Origin Resource Sharing:
 *
 * https://github.com/adlnet/xAPI-Spec/blob/master/xAPI-Communication.md#13-alternate-request-syntax
 *
 * From the point of view of code that is handling an incoming request: this adapter is intended to
 * be transparent, e.g.
 * - getMethod will return the value specified on the method parameter
 * - bodyBytes() will return the content from the "content" form parameter.
 * - getHeaders() will use the form parameters to override the original headers as per the spec
 */
class AlternativeRequestSyntaxAdapter(
    val src: NanoHTTPD.IHTTPSession
) : ParsedIHTTPSession, NanoHTTPD.IHTTPSession by src {

    init {
        src.parseBody(mutableMapOf())
    }

    /**
     * As per the spec: return the "contents" form parameter string encoded into a ByteArray.
     *
     * "The LRS MUST interpret this content as a UTF-8 string. Storing binary data is not supported
     * with this syntax."
     */
    override fun bodyBytes(): ByteArray? {
        return src.parameters
            ?.get(CONTENT_PARAMETER)
            ?.firstOrNull()
            ?.encodeToByteArray()
    }

    /**
     * Return the method specified in the query parameter.
     *
     * As per spec:
     * "The intended xAPI method MUST be included as the value of the "method" query string parameter."
     */
    override fun getMethod(): NanoHTTPD.Method {
        return src.queryParameterString?.let {
            parseQueryString(it)
        }?.get(METHOD_PARAMETER)?.let {
            NanoHTTPD.Method.valueOf(it.uppercase())
        } ?: throw IllegalArgumentException("Alternative Request Syntax request MUST have method parameter")
    }

    /**
     * As per:
     * https://github.com/adlnet/xAPI-Spec/blob/master/xAPI-Communication.md#13-alternate-request-syntax
     *
     * "The Learning Record Provider MAY include any header parameters required by this
     * specification which are expected to appear in the HTTP header as form parameters with the
     * same names. This applies to the following parameters: Authorization, X-Experience-API-Version,
     * Content-Type, Content-Length, If-Match and If-None-Match.
     * It does not apply to Content-Transfer-Encoding."
     */
    override fun getHeaders(): Map<String, String> {
        val headers = src.headers?.toMutableMap() ?: mutableMapOf()

        src.parameters?.forEach { (name, values) ->
            val normalizedName = name?.lowercase()
            if (normalizedName in ALTERNATIVE_HEADER_PARAMETERS) {
                val value = values?.firstOrNull()
                if (value != null) {
                    headers.keys
                        .filter { it?.equals(name, ignoreCase = true) == true }
                        .forEach(headers::remove)
                    headers[normalizedName] = value
                }
            }
        }

        return headers.toMap()
    }

    override fun getParameters(): Map<String, List<String>>? {
        return src.parameters?.filterKeys { name ->
            name != CONTENT_PARAMETER &&
                name != METHOD_PARAMETER &&
                name.lowercase() !in ALTERNATIVE_HEADER_PARAMETERS
        }
    }

    override fun getQueryParameterString(): String? {
        return parameters?.let { ParametersImpl(it) }?.formUrlEncode()
    }

    private companion object {
        const val CONTENT_PARAMETER = "content"
        const val METHOD_PARAMETER = "method"

        val ALTERNATIVE_HEADER_PARAMETERS = setOf(
            "authorization",
            "x-experience-api-version",
            "content-type",
            "content-length",
            "if-match",
            "if-none-match",
        )
    }
}