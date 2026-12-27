package org.openeel.lib.test.clientservertest

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.ContentType
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.routing.Routing
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.mockito.kotlin.mock
import org.mockito.kotlin.spy
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.SchoolDirectoryDataSourceLocal
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.db.SchoolDirectoryDataSourceDb
import org.openeel.datalayer.db.SchoolDirectoryDatabase
import org.openeel.datalayer.db.SchoolDatabase
import org.openeel.datalayer.db.OpenEelDirectoryDb
import org.openeel.datalayer.db.networkvalidation.ExtendedDataSourceValidationHelperImpl
import org.openeel.datalayer.db.school.domain.AddDefaultSchoolPermissionGrantsUseCase
import org.openeel.datalayer.db.school.writequeue.RemoteWriteQueueDbImpl
import org.openeel.datalayer.ext.useTokenProvider
import org.openeel.datalayer.http.SchoolDataSourceHttpClient
import org.openeel.lib.directory.openeel.http.OpenEelDirectoryHttpClient
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.repository.SchoolDataSourceRepository
import org.openeel.datalayer.repository.OpenEelDirectoryRepository
import org.openeel.datalayer.repository.school.writequeue.DrainRemoteWriteQueueUseCase
import org.openeel.datalayer.respect.model.OpenEELDirectoryConfig
import org.openeel.datalayer.respect.model.SchoolDirectoryEntry
import org.openeel.datalayer.school.model.AuthToken
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonGenderEnum
import org.openeel.lib.directory.model.PersonRole
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.datalayer.school.writequeue.EnqueueDrainRemoteWriteQueueUseCase
import org.openeel.datalayer.shared.XXHashUidNumberMapper
import org.openeel.lib.opds.model.LangMapStringValue
import org.openeel.libutil.ext.appendEndpointSegments
import org.openeel.libutil.findFreePort
import org.openeel.libutil.util.time.systemTimeInMillis
import org.openeel.libxxhash.XXStringHasher
import org.openeel.libxxhash.jvmimpl.XXHasher64FactoryCommonJvm
import org.openeel.libxxhash.jvmimpl.XXStringHasherCommonJvm
import java.io.File
import kotlin.time.Clock
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ContentNegotiationClient
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation as ContentNegotiationServer


class ClientServerDataSourceTestBuilder internal constructor(
    private val baseDir: File,
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    },
    numClients: Int = 1,
    val stringHasher: XXStringHasher = XXStringHasherCommonJvm(),
    val adminUserId: AuthenticatedUserPrincipalId = AuthenticatedUserPrincipalId("4242"),
    val useDefaultPermissions: Boolean = true,
) {

    private val serverDir = File(baseDir, "server").also { it.mkdirs() }

    val port = findFreePort()

    val schoolUrl = Url("http://localhost:$port/")
    val respectApiUrl = schoolUrl.appendEndpointSegments("api/school/respect")

    val serverSchoolSourceAndDb = newLocalSchoolDatabase(
        serverDir, stringHasher, adminUserId
    )

    val serverDb: SchoolDatabase
        get() = serverSchoolSourceAndDb.first

    val serverAdminPerson = Person(
        guid = adminUserId.guid,
        givenName = "Admin",
        familyName = "User",
        gender = PersonGenderEnum.UNSPECIFIED,
        roles = listOf(
            PersonRole(true, PersonRoleEnum.SYSTEM_ADMINISTRATOR)
        ),
    )

    inner class DataSourceTestClient(
        val schoolDb: SchoolDatabase,
        val schoolDataSource: SchoolDataSource,
        val schoolDataSourceLocal: SchoolDataSourceLocal,
        val schoolDataSourceRemote: SchoolDataSource,
        val openEelDirectory: OpenEelDirectory,
        val openEelDirectoryLocal: OpenEelDirectoryLocal,
        val openEelDirectoryRemote: OpenEelDirectory,
        val validationHelper: ExtendedDataSourceValidationHelper,
        val scope: CoroutineScope,
    ) {

        suspend fun insertServerAdminAndDefaultGrants() {
            openEelDirectoryLocal.personDirectoryResource.updateLocal(listOf(serverAdminPerson))
            if(useDefaultPermissions) {
                AddDefaultSchoolPermissionGrantsUseCase(
                    schoolDb = schoolDb,
                    uidNumberMapper = XXHashUidNumberMapper(stringHasher),
                ).invoke()
            }
        }

        fun close() {
            scope.cancel()
        }

    }

    private lateinit var serverRouting: Routing.() -> Unit

    fun newLocalSchoolDatabase(
        dir: File,
        stringHasher: XXStringHasher,
        localAuthenticatedUser: AuthenticatedUserPrincipalId,
    ) = newLocalSchoolDatabase(
        dir = dir,
        stringHasher = stringHasher,
        localAuthenticatedUser = localAuthenticatedUser,
        schoolUrl = schoolUrl,
    )

    val serverSchoolDataSource = serverSchoolSourceAndDb.second

    val serverOpenEelDirectory = serverSchoolSourceAndDb.third.also { directory ->
        runBlocking {
            directory.personDirectoryResource.updateLocal(listOf(serverAdminPerson))
            if(useDefaultPermissions) {
                AddDefaultSchoolPermissionGrantsUseCase(
                    schoolDb = serverDb,
                    uidNumberMapper = XXHashUidNumberMapper(stringHasher),
                ).invoke()
            }
        }
    }

    val schoolDirectoryEntry = SchoolDirectoryEntry(
        name = LangMapStringValue("test school"),
        self = schoolUrl,
        xapi = schoolUrl.appendEndpointSegments("api/school/xapi"),
        respectExt = schoolUrl.appendEndpointSegments("api/school/respect"),
        rpId = schoolUrl.host,
        lastModified = Clock.System.now(),
        stored = Clock.System.now(),
        directory = OpenEELDirectoryConfig(
            apiUrl = respectApiUrl,
            rpId = schoolUrl.host,
        )
    )

    val server = embeddedServer(Netty, port = port) {
        install(ContentNegotiationServer) {
            json(
                json = json,
                contentType = ContentType.Application.Json
            )
        }

        routing {
            serverRouting()
        }
    }

    val okHttpClient = OkHttpClient.Builder().build()

    val httpClient = HttpClient(OkHttp) {
        install(ContentNegotiationClient) {
            json(json = json)
        }
        engine {
            preconfigured = okHttpClient
        }
    }

    val clients = (0 until numClients).map {
        val clientDir = File(baseDir, "client-$it").also { file -> file.mkdirs() }
        val clientAppDb = Room.databaseBuilder<SchoolDirectoryDatabase>(
            File(clientDir, "respect-app.db").absolutePath
        ).setDriver(BundledSQLiteDriver())
            .build()

        val clientAppDataSource: SchoolDirectoryDataSourceLocal = SchoolDirectoryDataSourceDb(
            schoolDirectoryDatabase = clientAppDb,
            json = json,
            xxStringHasher = stringHasher
        )

        val (schoolDb, schoolDataSourceLocal, openEelDirectoryLocal) = newLocalSchoolDatabase(
            clientDir, stringHasher, adminUserId
        )



        runBlocking {
            clientAppDataSource.schoolDirectoryEntryResource.updateLocal(
                listOf(schoolDirectoryEntry)
            )
        }

        val clientValidationHelper = spy(
            ExtendedDataSourceValidationHelperImpl(
                respectAppDb = clientAppDb,
                xxStringHasher = XXStringHasherCommonJvm(),
                xxHasher64Factory = XXHasher64FactoryCommonJvm(),
            )
        )

        val token = "secret"
        val schoolDataSourceRemote = SchoolDataSourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = clientAppDataSource.schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider =  { AuthToken(token, systemTimeInMillis(), 3600) },
            validationHelper = clientValidationHelper,
            defaultAppCatalogUrl = null,
            json = json,
        )

        val openEelDirectoryRemote = OpenEelDirectoryHttpClient(
            apiUrl = respectApiUrl,
            httpClient = httpClient,
            configureRequest = {
                useTokenProvider {
                    AuthToken(token, systemTimeInMillis(), 3600)
                }
            },
        )

        val drainQueueSignal = Channel<Boolean>(capacity = Channel.UNLIMITED)

        val enqueueRemoteWorkUseCase = EnqueueDrainRemoteWriteQueueUseCase {
            drainQueueSignal.send(true)
        }

        val remoteWriteQueue = RemoteWriteQueueDbImpl(
            schoolDb = schoolDb,
            account = adminUserId,
            enqueueDrainRemoteWriteQueueUseCase = enqueueRemoteWorkUseCase,
        )

        val clientScope = CoroutineScope(Dispatchers.Default + Job())

        val clientDataSource = SchoolDataSourceRepository(
            local = schoolDataSourceLocal,
            remote = schoolDataSourceRemote ,
            json = json,
            xapiRemoteWriteQueue = mock {  },
        )

        val clientDirectory = OpenEelDirectoryRepository(
            local = openEelDirectoryLocal,
            remote = openEelDirectoryRemote,
            validationHelper = clientValidationHelper,
            remoteWriteQueue = remoteWriteQueue,
        )

        val drainRemoteWriteQueueUseCase = DrainRemoteWriteQueueUseCase(
            remoteWriteQueue = remoteWriteQueue,
            openEelDirectory = clientDirectory,
        )

        clientScope.launch {
            while(true) {
                drainQueueSignal.receive()
                drainRemoteWriteQueueUseCase()
            }
        }

        DataSourceTestClient(
            schoolDb = schoolDb,
            schoolDataSource = clientDataSource,
            schoolDataSourceLocal = schoolDataSourceLocal,
            schoolDataSourceRemote = schoolDataSourceRemote,
            openEelDirectory = clientDirectory,
            openEelDirectoryLocal = openEelDirectoryLocal,
            openEelDirectoryRemote = openEelDirectoryRemote,
            validationHelper = clientValidationHelper,
            scope = clientScope,
        )
    }

    fun serverRouting(
        block: Routing.() -> Unit
    ) {
        serverRouting = block
    }
}

suspend fun clientServerDatasourceTest(
    baseDir: File,
    useDefaultPermissions: Boolean = true,
    block: suspend ClientServerDataSourceTestBuilder.() -> Unit,
) {
    val testBuilder = ClientServerDataSourceTestBuilder(
        baseDir = baseDir,
        useDefaultPermissions = useDefaultPermissions,
    )

    try {
        block(testBuilder)
    }finally {
        testBuilder.server.stop(100, 1000)
        testBuilder.clients.forEach { it.close() }
    }
}