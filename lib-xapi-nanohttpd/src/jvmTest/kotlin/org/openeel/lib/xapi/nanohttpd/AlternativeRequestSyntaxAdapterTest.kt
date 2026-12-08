package org.openeel.lib.xapi.nanohttpd

import fi.iki.elonen.NanoHTTPD
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.openeel.lib.xapi.nanohttpd.request.AlternativeRequestSyntaxAdapter
import kotlin.test.Test
import kotlin.test.assertEquals

class AlternativeRequestSyntaxAdapterTest {

    @Test
    fun givenMethodInQuery_whenGetMethodInvoked_thenShouldMatchMethodInQuery() {
        val adaptedSession = AlternativeRequestSyntaxAdapter(
            src = mock {
                on { method }.thenReturn(NanoHTTPD.Method.POST)
                on { queryParameterString }.thenReturn("method=PUT")
                on { parameters }.thenReturn(
                    mapOf(
                        "method" to listOf("PUT")
                    )
                )
            }
        )

        assertEquals(NanoHTTPD.Method.PUT, adaptedSession.method)
    }

    @Test
    fun givenContentInFormBody_whenBodyAsBytesInvoked_thenContentsShouldMatch() {
        val bodyContent = "Hello World"
        val src = mock<NanoHTTPD.IHTTPSession> {
            on { method }.thenReturn(NanoHTTPD.Method.POST)
            on { queryParameterString }.thenReturn("method=POST")
            on { headers }.thenReturn(
                mapOf(
                    "content-type" to "multipart/form-data; boundary=ExampleBoundaryString"
                )
            )
            on { parameters }.thenReturn(
                mapOf(
                    "method" to listOf("POST"),
                    "content" to listOf(bodyContent),
                    "content-type" to listOf("application/json")
                )
            )
        }
        val adaptedSession = AlternativeRequestSyntaxAdapter(src)

        assertEquals(
            bodyContent,
            adaptedSession.bodyBytes()?.decodeToString(),
        )
        verify(src).parseBody(any())
        assertEquals(
            "application/json",
            adaptedSession.headers["content-type"]
        )
    }

    @Test
    fun givenAlternativeFormParameters_whenParametersAndHeadersRequested_thenShouldAdaptThem() {
        val adaptedSession = AlternativeRequestSyntaxAdapter(
            src = mock<NanoHTTPD.IHTTPSession> {
                on { method }.thenReturn(NanoHTTPD.Method.POST)
                on { queryParameterString }.thenReturn("method=GET")
                on { headers }.thenReturn(
                    mapOf(
                        "content-type" to "application/x-www-form-urlencoded",
                        "x-regular-header" to "regular-value",
                    )
                )
                on { parameters }.thenReturn(
                    linkedMapOf(
                        "method" to listOf("GET"),
                        "content" to listOf("body"),
                        "Authorization" to listOf("Bearer token"),
                        "Content-Type" to listOf("application/json"),
                        "Content-Length" to listOf("32"),
                        "X-Experience-API-Version" to listOf("1.0.3"),
                        "If-Match" to listOf("\"match-tag\""),
                        "If-None-Match" to listOf("\"none-tag\""),
                        "Content-Transfer-Encoding" to listOf("binary"),
                        "statementId" to listOf("statement-id"),
                        "search" to listOf("term"),
                    )
                )
            }
        )

        assertEquals(NanoHTTPD.Method.GET, adaptedSession.method)
        assertEquals(
            mapOf(
                "content-type" to "application/json",
                "content-length" to "32",
                "x-regular-header" to "regular-value",
                "authorization" to "Bearer token",
                "x-experience-api-version" to "1.0.3",
                "if-match" to "\"match-tag\"",
                "if-none-match" to "\"none-tag\"",
            ),
            adaptedSession.headers,
        )
        assertEquals(
            mapOf(
                "statementId" to listOf("statement-id"),
                "search" to listOf("term"),
                "Content-Transfer-Encoding" to listOf("binary"),
            ),
            adaptedSession.parameters,
        )
        assertEquals(
            setOf(
                "statementId=statement-id",
                "search=term",
                "Content-Transfer-Encoding=binary",
            ),
            adaptedSession.queryParameterString?.split("&")?.toSet(),
        )
    }

}