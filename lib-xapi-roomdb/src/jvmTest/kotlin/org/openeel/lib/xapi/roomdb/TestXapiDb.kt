package org.openeel.lib.xapi.roomdb

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.serialization.json.Json
import org.openeel.datalayer.UidNumberMapper
import java.io.File

private val testUids = mutableMapOf<String, Long>()
private var nextTestUid = 1L

internal val testUidNumberMapper = UidNumberMapper { uid ->
    synchronized(testUids) {
        testUids.getOrPut(uid) { nextTestUid++ }
    }
}

suspend fun testXapiDb(
    tempDir: File,
    dbFileName: String = "xapi.db",
    block: suspend (XapiDatabase) -> Unit,
) {
    val db = Room.databaseBuilder<XapiDatabase>(
        File(tempDir, dbFileName).absolutePath
    ).setDriver(BundledSQLiteDriver())
        .build()

    try {
        block(db)
    } finally {
        db.close()
    }
}

fun XapiDatabase.toXapiResource(): XapiResourceDb = XapiResourceDb(
    xapiDb = this,
    uidNumberMapper = testUidNumberMapper,
    json = Json {
        encodeDefaults = false
        ignoreUnknownKeys = true
    },
)