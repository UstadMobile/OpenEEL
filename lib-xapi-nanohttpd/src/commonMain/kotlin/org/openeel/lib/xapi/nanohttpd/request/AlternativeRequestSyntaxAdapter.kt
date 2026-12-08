package org.openeel.lib.xapi.nanohttpd.request

import fi.iki.elonen.NanoHTTPD
import net.thauvin.erik.urlencoder.UrlEncoderUtil

/**
 * As per the xAPI spec requests can use an Alternate Request Syntax to facilitate
 * cross-domain tracking for browsers that don't implement Cross Origin Resource Sharing:
 *
 * https://github.com/adlnet/xAPI-Spec/blob/master/xAPI-Communication.md#13-alternate-request-syntax
 *
 * From the point of view of code that is handling an incoming request: this adapter is intended to
 * be transparent: e.g. getHeaders will return values from form parameters as per the spec.
 */
class AlternativeRequestSyntaxAdapter(
    val src: NanoHTTPD.IHTTPSession
) : ParsedIHTTPSession, NanoHTTPD.IHTTPSession by src {

    init {
        src.parseBody(mutableMapOf())
    }

    private fun requestParameters(): Map<String?, List<String?>?>? {
        return src.parameters
    }

    /**
     * As per the spec: return the "contents" form parameter string encoded into a ByteArray.
     *
     * "The LRS MUST interpret this content as a UTF-8 string. Storing binary data is not supported
     * with this syntax."
     */
    override fun bodyBytes(): ByteArray? {
        return requestParameters()
            ?.get(CONTENT_PARAMETER)
            ?.firstOrNull()
            ?.encodeToByteArray()
    }

    //Should return the method as per the original src method query parameter
    override fun getMethod(): NanoHTTPD.Method {
        val methodParameter = requestParameters()
            ?.get(METHOD_PARAMETER)
            ?.firstOrNull()

        return methodParameter
            ?.let { runCatching { NanoHTTPD.Method.valueOf(it.uppercase()) }.getOrNull() }
            ?: src.method
    }

    override fun getHeaders(): Map<String?, String?> {
        val headers = src.headers?.toMutableMap() ?: mutableMapOf()

        requestParameters()?.forEach { (name, values) ->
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

        return headers
    }

    override fun getParameters(): Map<String?, List<String?>?>? {
        return requestParameters()?.filterKeys { name ->
            name != CONTENT_PARAMETER &&
                name != METHOD_PARAMETER &&
                name?.lowercase() !in ALTERNATIVE_HEADER_PARAMETERS
        }
    }

    override fun getQueryParameterString(): String? {
        val queryParameters = getParameters()
            ?.flatMap { (name, values) ->
                name?.let { parameterName ->
                    values.orEmpty().mapNotNull { value ->
                        value?.let {
                            "${UrlEncoderUtil.encode(parameterName)}=${UrlEncoderUtil.encode(it)}"
                        }
                    }
                }.orEmpty()
            }
            .orEmpty()

        return queryParameters.takeIf { it.isNotEmpty() }?.joinToString("&")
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