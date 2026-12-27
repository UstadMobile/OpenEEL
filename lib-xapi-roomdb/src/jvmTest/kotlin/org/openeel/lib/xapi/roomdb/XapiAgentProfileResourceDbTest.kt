package org.openeel.lib.xapi.roomdb

import io.ktor.http.HttpHeaders
import io.ktor.http.quote
import io.ktor.util.sha1
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.openeel.libxapi.test.AbstractXapiAgentProfileResourceTest
import org.openeel.libxapi.test.XapiAgentProfileTestParams
import org.openeel.lib.dataloadstate.datetime.roundToEpochSeconds
import org.openeel.lib.dataloadstate.datetime.toGMTDate
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.lib.xapi.model.XapiDocumentByteArrayImpl
import org.openeel.lib.xapi.resources.XapiAgentProfileResource
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock

class XapiAgentProfileResourceDbTest : AbstractXapiAgentProfileResourceTest() {

    @Rule
    @JvmField
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    override suspend fun withXapiDocumentResource(
        @Suppress("UNUSED_PARAMETER")
        authenticatedAgents: GetAuthenticatedXapiAgentsUseCase,
        block: suspend (XapiAgentProfileResource) -> Unit
    ) {
        testXapiDb(temporaryFolder.newFolder()) { db ->
            val xapiResource = db.toXapiResource()
            block(xapiResource.agentProfile)
        }
    }


    @Test
    fun givenDocument_whenUpdateLocalCalled_thenCanBeRetrieved() = runBlocking {
        testXapiDb(temporaryFolder.newFolder()) { db ->
            val params = XapiAgentProfileTestParams.SINGLE_DOC_PARAMS1
            val xapiResource = db.toXapiResource()

            val resource = xapiResource.agentProfile
            val timestamp = Clock.System.now().roundToEpochSeconds()
            val doc = XapiDocumentByteArrayImpl(
                type = "application/json",
                updated = timestamp.toGMTDate(),
                contents = """{"synced": true}""".encodeToByteArray(),
            )

            resource.updateLocal(params, doc)

            val getResult = resource.get(params)
            val retrievedDoc = getResult.dataOrNull()
            assertNotNull(retrievedDoc)
            assertContentEquals(
                expected = doc.contentsAsByteArray(),
                actual = retrievedDoc.contentsAsByteArray()
            )
            assertEquals(doc.type, retrievedDoc.type)
            assertEquals(timestamp.toGMTDate(), retrievedDoc.updated)
            assertEquals(
                expected = sha1(doc.contentsAsByteArray()).toHexString().quote(),
                actual = getResult.metaInfo.headers[HttpHeaders.ETag]
            )
        }
    }
}
