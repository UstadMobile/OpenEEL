package org.openeel.server

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.encodeBase64
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import net.sourceforge.argparse4j.inf.Namespace
import nl.adaptivity.xmlutil.core.XmlVersion
import nl.adaptivity.xmlutil.serialization.XML
import org.openeel.datalayer.respect.model.AuthenticationOption
import org.openeel.datalayer.respect.model.KeycloakDirectoryConfig
import org.openeel.datalayer.respect.model.OpenEELDirectoryConfig
import org.openeel.datalayer.respect.model.OpenIdAuthOptionConfig
import org.openeel.datalayer.respect.model.SchoolDirectoryEntry
import org.openeel.lib.opds.model.LangMapStringValue
import org.openeel.libutil.ext.appendEndpointSegments
import org.openeel.libutil.ext.sanitizedForFilename
import org.openeel.server.domain.school.add.AddSchoolUseCase
import org.openeel.server.domain.school.add.AddSchoolUseCase.Companion.DEFAULT_ADMIN_USERNAME
import org.openeel.server.domain.school.demoapp.DemoStringMaps
import org.openeel.server.domain.school.demoapp.MakeDemoAppCollectionUseCase
import org.openeel.server.domain.school.demoapp.MakeDemoAppGradeCollectionsUseCase
import org.openeel.server.domain.school.demoapp.MakeDemoAppLearningUnitHtmlUseCase
import org.openeel.server.domain.school.demoapp.MakeDemoAppLearningUnitManifestUseCase
import org.openeel.server.domain.school.demoapp.MakeDemoAppLearningUnitTinCanXmlUseCase
import org.openeel.server.domain.school.demoapp.MakeDemoAppManifestUseCase
import org.openeel.server.domain.school.demoapp.SaveDemoAppToStaticFilesUseCase
import org.openeel.server.util.ext.splitCommaSeparatedValues
import java.io.File
import java.util.Properties
import kotlin.system.exitProcess
import kotlin.time.Clock

fun managerServerMain(ns: Namespace) {
    val json = Json {
        encodeDefaults = false
        prettyPrint = true
    }
    val httpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json = json)
        }
    }

    val xml = XML.v1 {
        recommended_1_0_0()
        xmlVersion = XmlVersion.XML10
    }

    val dataDir = ns.getString("datadir")?.let { File(it) }
        ?: File("${ktorAppHomeDir().absolutePath}/$DEFAULT_DATA_DIR_NAME")
    println("DataDir=$dataDir")

    val serverPropertiesFile = ktorServerPropertiesFile(dataDir = dataDir)

    if(!serverPropertiesFile.exists()) {
        println("Error: Server is not running: server.properties does not exist")
        exitProcess(1)
    }

    val serverProperties = Properties()
    serverPropertiesFile.reader().use { serverPropertiesReader ->
        serverProperties.load(serverPropertiesReader)
    }

    val port = serverProperties.getProperty(SERVER_PROPERTIES_KEY_PORT)

    val systemConfigAuth = File(dataDir, DIRECTORY_ADMIN_FILENAME).readText().trim()

    println("Connect to $port using auth $systemConfigAuth")

    val serverUrl = Url("http://localhost:$port/")
    val authHeader = "Basic ${"admin:$systemConfigAuth".encodeBase64()}"

    runBlocking {
        when(ns.getString("subparser_name")) {
            CMD_ADD_SCHOOL -> {
                val schoolBaseUrl = Url(ns.getString("url"))
                val rpId = ns.getString("rpId") ?: schoolBaseUrl.host
                val nsDirUrl: String? = ns.getString("inDirectoryUrl")
                val apiUrl = schoolBaseUrl.appendEndpointSegments("api/school/respect")

                val response = httpClient.post(
                    serverUrl.appendEndpointSegments("api/directory/school")
                ) {
                    header(HttpHeaders.Authorization, authHeader)
                    contentType(ContentType.Application.Json)
                    setBody(
                        listOf(
                            AddSchoolUseCase.AddSchoolRequest(
                                school = SchoolDirectoryEntry(
                                    name = LangMapStringValue(ns.getString("name")),
                                    self = schoolBaseUrl,
                                    xapi = schoolBaseUrl.appendEndpointSegments("api/school/xapi"),
                                    respectExt = apiUrl,
                                    //Will be set on server
                                    rpId = rpId,
                                    authenticationOptions = getAuthenticationOptions(
                                        openIdIssuerArg = ns.getString("openid_issuer"),
                                        openIdProviderNameArg = ns.getString("openid_provider_name"),
                                        openIdClientIdArg = ns.getString("openid_client_id"),
                                        openIdScopeArg = ns.getString("openid_scope"),
                                        openIdRedirectUriArg = ns.getString("openid_redirect_uri"),
                                        openIdPromptArg = ns.getString("openid_prompt"),
                                    ),
                                    directory = ns.getString("keycloak_user_directory_endpoint")
                                        ?.let { endpoint ->
                                            KeycloakDirectoryConfig(
                                                endpoint = Url(endpoint),
                                                apiUrl = apiUrl,
                                            )
                                        } ?: OpenEELDirectoryConfig(
                                            apiUrl = apiUrl,
                                            rpId = rpId,
                                        ),
                                    lastModified = Clock.System.now(),
                                    stored = Clock.System.now(),
                                    inDirectoryUrl = nsDirUrl?.let { Url(it) },
                                ),
                                dbUrl = ns.getString("dburl") ?: schoolBaseUrl.sanitizedForFilename(),
                                adminUsername = ns.getString("adminusername") ?: DEFAULT_ADMIN_USERNAME,
                                adminPassword = ns.getString("adminpassword"),
                            )
                        )
                    )
                }
                println("Response: ${response.status}")
            }

            CMD_MAKE_DEMO_APP -> {
                val baseUrl = Url(ns.getString("url"))
                val destDir = File(ns.getString("dir"))
                val demoStrings = DemoStringMaps.initFromResources(json = json)

                val saveDemoAppToStaticFilesUseCase = SaveDemoAppToStaticFilesUseCase(
                    makeDemoAppManifestUseCase = MakeDemoAppManifestUseCase(
                        demoStrings = demoStrings
                    ),
                    makeDemoAppCollectionUseCase = MakeDemoAppCollectionUseCase(
                        demoStringMaps = demoStrings
                    ),
                    makeDemoAppGradeCollectionsUseCase = MakeDemoAppGradeCollectionsUseCase(
                        demoStrings = demoStrings
                    ),
                    makeDemoAppLearningUnitManifestUseCase = MakeDemoAppLearningUnitManifestUseCase(
                        demoStrings = demoStrings
                    ),
                    makeDemoAppLearningUnitTinCanXmlUseCase = MakeDemoAppLearningUnitTinCanXmlUseCase(
                        demoStrings = demoStrings
                    ),
                    makeDemoAppLearningUnitHtmlUseCase = MakeDemoAppLearningUnitHtmlUseCase(
                        demoStrings = demoStrings
                    ),
                    xml = xml,
                    json = json,
                )

                saveDemoAppToStaticFilesUseCase(
                    destDir = destDir,
                    baseUrl = baseUrl,
                )
            }
        }

        exitProcess(0)
    }
}

private fun getAuthenticationOptions(
    openIdIssuerArg: String?,
    openIdProviderNameArg: String?,
    openIdClientIdArg: String?,
    openIdScopeArg: String?,
    openIdRedirectUriArg: String?,
    openIdPromptArg: String?,
): List<AuthenticationOption> {
    val openIdIssuers = openIdIssuerArg.splitCommaSeparatedValues()
    val openIdProviderNames = openIdProviderNameArg.splitCommaSeparatedValues()
    val openIdClientIds = openIdClientIdArg.splitCommaSeparatedValues()
    val openIdScopes = openIdScopeArg.splitCommaSeparatedValues()
    val openIdRedirectUris = openIdRedirectUriArg.splitCommaSeparatedValues()
    val openIdPrompts = openIdPromptArg.splitCommaSeparatedValues()

    val openIdOptions = openIdIssuers.mapIndexed { index, issuer ->
        AuthenticationOption(
            name = openIdProviderNames.getOrNull(index) ?: issuer,
            provider = OpenIdAuthOptionConfig(
                issuer = Url(issuer),
                clientId = requireNotNull(openIdClientIds.getOrNull(index)) { "client id is needed"},
                scope = requireNotNull(openIdScopes.getOrNull(index)) {"scope is needed" },
                redirectUri = requireNotNull(openIdRedirectUris.getOrNull(index)) {"redirect url is needed" },
                prompt = openIdPrompts.getOrNull(index),
            ),
        )
    }

    return openIdOptions.ifEmpty { AuthenticationOption.BUILTIN_DEFAULT_OPTIONS }
}
