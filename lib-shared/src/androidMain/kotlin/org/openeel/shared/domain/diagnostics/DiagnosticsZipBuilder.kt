package org.openeel.shared.domain.diagnostics

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DiagnosticsZipBuilder {

    /**
     * Writes [logcat] as logcat.txt and every file in [databaseDir] under databases/ into [zipFile].
     */
    operator fun invoke(
        zipFile: File,
        logcat: String,
        databaseDir: File,
    ) {
        zipFile.parentFile?.mkdirs()
        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(LOGCAT_ENTRY_NAME))
            zip.write(logcat.toByteArray())
            zip.closeEntry()

            databaseDir.listFiles { file -> file.isFile }.orEmpty().forEach { dbFile ->
                zip.putNextEntry(ZipEntry("$DATABASES_DIR/${dbFile.name}"))
                dbFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    companion object {
        const val LOGCAT_ENTRY_NAME = "logcat.txt"

        const val DATABASES_DIR = "databases"
    }
}
