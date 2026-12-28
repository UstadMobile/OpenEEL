package org.openeel.datalayer.repository.school.xapi

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.routing.Routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.ext.useTokenProvider
import org.openeel.datalayer.db.SchoolDatabase
import org.openeel.lib.xapi.roomdb.XapiDatabase
import org.openeel.lib.xapi.roomdb.writequeue.XapiRemoteWriteQueueDbImpl
import org.openeel.datalayer.http.school.xapi.XapiResourceHttpClient
import org.openeel.datalayer.repository.util.mkdirsIfNotExists
import org.openeel.datalayer.school.model.AuthToken
import org.openeel.lib.test.clientservertest.EmbeddedDataSourceServerContext
import org.openeel.lib.test.clientservertest.insertAdminAndDefaultGrants
import org.openeel.lib.test.clientservertest.newLocalSchoolDatabase
import org.openeel.lib.test.clientservertest.newLocalXapiDatabase
import org.openeel.lib.test.clientservertest.toXapiResource
import org.openeel.lib.test.clientservertest.withEmbeddedDataSourceServer
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.lib.xapi.remotewritequeue.DrainXapiRemoteWriteQueueUseCase
import org.openeel.lib.xapi.remotewritequeue.EnqueueDrainXapiRemoteWriteQueueUseCase
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.xapi.resources.local.XapiResourceLocal
import org.openeel.libutil.util.time.systemTimeInMillis
import java.io.File
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ContentNegotiationClient

class RepositoryTestClient(
    val dir: File,
    val schoolDb: SchoolDatabase,
    val xapiDb: XapiDatabase,
    val localDataSource: XapiResourceLocal,
    val remoteDataSource: XapiResource,
    val authenticatedUser: AuthenticatedUserPrincipalId,
    private val json: Json = Json,
) {

    private val drainRemoteWriteQueueChannel = Channel<Boolean>(capacity = Channel.UNLIMITED)

    val enqueueDrainRemoteWriteQueueUseCase: EnqueueDrainXapiRemoteWriteQueueUseCase = {
        drainRemoteWriteQueueChannel.send(true)
    }

    val xapiRemoteWriteQueue = XapiRemoteWriteQueueDbImpl(
        xapiDb = xapiDb,
        accountGuid = authenticatedUser.guid,
        enqueueDrainRemoteWriteQueueUseCase = enqueueDrainRemoteWriteQueueUseCase,
    )

    val drainRemoteWriteQueueUseCase = DrainXapiRemoteWriteQueueUseCase(
        remoteDataSource = remoteDataSource,
        localDataSource = localDataSource,
        xapiRemoteWriteQueue = xapiRemoteWriteQueue,
        json = json,
    )

    val datasource = XapiResourceRepository(
        local = localDataSource,
        remote = remoteDataSource,
        remoteWriteQueue = xapiRemoteWriteQueue,
        json = json,
    )

    private val clientScope = CoroutineScope(Dispatchers.Default + Job())

    init {
        clientScope.launch {
            while(true) {
                drainRemoteWriteQueueChannel.receive()
                drainRemoteWriteQueueUseCase()
            }
        }
    }

    fun close() {
        clientScope.cancel()
        xapiDb.close()
    }

}

data class RepositoryTestContext(
    val serverContext: EmbeddedDataSourceServerContext,
    val clients: List<RepositoryTestClient>,
)

suspend fun withEmbeddedServerAndRepositoryClients(
    workDir: File,
    start: Boolean = true,
    routingConfig: Routing.(EmbeddedDataSourceServerContext) -> Unit,
    numClients: Int = 1,
    localAuthenticatedUser: AuthenticatedUserPrincipalId = AuthenticatedUserPrincipalId("1"),
    getAuthenticatedXapiAgentsUseCase: GetAuthenticatedXapiAgentsUseCase,
    json: Json = Json,
    httpClient: HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiationClient) {
            json(json = json)
        }
    },
    block: suspend RepositoryTestContext.() -> Unit
) {
    withEmbeddedDataSourceServer(
        dbDir = File(workDir, "server").mkdirsIfNotExists(),
        getAuthenticatedXapiAgentsUseCase = getAuthenticatedXapiAgentsUseCase,
        routingConfig = routingConfig,
        start = start,
    ) {
        val schoolUrlVal = this.schoolUrl
        val serverContext = this

        val clients = (1 .. numClients).map { index ->
            val clientDir = File(workDir, "client-$index").mkdirsIfNotExists()
            val (schoolDb, openEelDirectory) = newLocalSchoolDatabase(
                dir = clientDir,
                localAuthenticatedUser = localAuthenticatedUser,
            )
            val xapiDb = newLocalXapiDatabase(clientDir)
            openEelDirectory.insertAdminAndDefaultGrants(schoolDb = schoolDb)

            RepositoryTestClient(
                dir = clientDir,
                schoolDb = schoolDb,
                xapiDb = xapiDb,
                localDataSource = xapiDb.toXapiResource(json = json),
                remoteDataSource = XapiResourceHttpClient(
                    xapiUrl = schoolUrlVal,
                    httpClient = httpClient,
                    configureRequest = {
                        useTokenProvider {
                            AuthToken("secret", systemTimeInMillis(), 3600)
                        }
                    },
                    json = json,
                ),
                authenticatedUser = localAuthenticatedUser,
                json = json,
            )
        }

        try {
            block(
                RepositoryTestContext(
                    serverContext = serverContext,
                    clients = clients,
                )
            )
        }finally {
            clients.forEach { it.close() }
        }
    }

}