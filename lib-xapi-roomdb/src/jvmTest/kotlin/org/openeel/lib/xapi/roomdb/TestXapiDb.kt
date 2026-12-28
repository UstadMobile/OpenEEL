package org.openeel.lib.xapi.roomdb

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.serialization.json.Json
import java.io.File

private val testUids = mutableMapOf<String, Long>()
private var nextTestUid = 1L

internal val testUidNumberMapper: (String) -> Long =  { uid ->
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
        /*
         * Normally we should close the db, but this can cause random JVM SEGSEGV crashes like this
         * # JRE version: OpenJDK Runtime Environment (17.0.21.1+2) (build 17.0.21.1+2-1-26.04.1-Ubuntu)
         * # Java VM: OpenJDK 64-Bit Server VM (17.0.21.1+2-1-26.04.1-Ubuntu, mixed mode, sharing, tiered, compressed oops, compressed class ptrs, g1 gc, linux-amd64)
         * # Problematic frame:
         * # C  [androidx_sqliteJni3265819562381768805.tmp+0x93f49]  sqlite3BtreeCursor+0xd9
         *
         * Room Databases are generally not really closed on Android.
         */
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