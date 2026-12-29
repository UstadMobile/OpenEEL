package org.openeel.shared.domain.diagnostics

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class GenerateDiagnosticZipUseCaseAndroid(
    private val context: Context,
) : GenerateDiagnosticZipUseCase {

    override suspend fun invoke(destZipPath: Path) {
        withContext(Dispatchers.IO) {
            writeZip(File(destZipPath.toString()))
        }
    }

    private fun writeZip(zipFile: File) {
        zipFile.parentFile?.mkdirs()
        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("logcat.txt"))
            zip.write(readLogcat().toByteArray())
            zip.closeEntry()

            context.databaseList().map { context.getDatabasePath(it) }.forEach { dbFile ->
                zip.putNextEntry(ZipEntry("databases/${dbFile.name}"))
                dbFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun readLogcat(): String = try {
        ProcessBuilder("logcat", "-d", "-t", LOGCAT_ENTRY_COUNT.toString())
            .redirectErrorStream(true)
            .start()
            .inputStream.bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        "Unable to read logcat: $e"
    }

    companion object {
        private const val LOGCAT_ENTRY_COUNT = 1000
    }
}
