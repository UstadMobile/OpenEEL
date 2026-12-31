package org.openeel.lib.xapi.nanohttpd

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.datalayer.ext.useTokenProvider
import org.openeel.datalayer.school.model.AuthToken
import org.openeel.lib.xapi.httpclient.XapiResourceHttpClient
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.xapi.roomdb.XapiDatabase
import org.openeel.lib.xapi.roomdb.XapiResourceDb
import org.openeel.libutil.findFreePort
import org.openeel.libutil.util.time.systemTimeInMillis
import java.io.File

private val testUids = mutableMapOf<String, Long>()
private var nextTestUid = 1L

internal val testUidNumberMapper: (String) -> Long =  { uid ->
    synchronized(testUids) {
        testUids.getOrPut(uid) { nextTestUid++ }
    }
}

suspend fun withNanoHttpdXapiResource(
    dbDir: File,
    json: Json,
    httpClient: HttpClient,
    block: suspend (XapiResource) -> Unit
) {
    val port = findFreePort()
    val schoolUrl = Url("http://localhost:$port/")

    val xapiResourceDb = XapiResourceDb(
        xapiDb = Room.databaseBuilder<XapiDatabase>(
            File(dbDir, "xapi.db").absolutePath
        ).setDriver(BundledSQLiteDriver())
            .build(),
        uidNumberMapper = testUidNumberMapper,
        json = Json {
            encodeDefaults = false
            ignoreUnknownKeys = true
        },
    )


    val app = XapiNanoHttpdApp(
        port = port,
        json = json,
        xapiResourceFactory = { _, _ ->
            xapiResourceDb
        },
    ).also {
        it.start()
    }

    val xapiResourceHttpClient = XapiResourceHttpClient(
        xapiUrl = app.localUrlForEndpoint(schoolUrl),
        httpClient = httpClient,
        configureRequest = {
            useTokenProvider {
                AuthToken("secret", systemTimeInMillis(), 3600)
            }
        },
        json = json,
    )


    try {
        block(xapiResourceHttpClient)
    }finally {
        //Closing RoomDb on JVM tests causess problems - see other notes on this
        app.stop()
    }
}