package org.openeel.shared.domain.diagnostics

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ShareDiagnosticsUseCaseAndroid(
    private val context: Context,
) : ShareDiagnosticsUseCase {

    override suspend fun invoke() {
        val zipFile = withContext(Dispatchers.IO) {
            val diagnosticsDir = File(context.cacheDir, DIAGNOSTICS_DIR)
            diagnosticsDir.listFiles()?.forEach { it.delete() }
            File(diagnosticsDir, zipFilename()).also(::writeZip)
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(
                Intent.EXTRA_STREAM,
                FileProvider.getUriForFile(context, "${context.packageName}.provider", zipFile)
            )
            putExtra(Intent.EXTRA_SUBJECT, zipFile.name)
            putExtra(Intent.EXTRA_TITLE, zipFile.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        withContext(Dispatchers.Main) {
            context.startActivity(
                Intent.createChooser(sendIntent, zipFile.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun zipFilename(): String =
        "$ZIP_FILENAME_PREFIX-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.zip"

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
        private const val DIAGNOSTICS_DIR = "diagnostics"

        private const val ZIP_FILENAME_PREFIX = "openeel-diagnostics"

        private const val LOGCAT_ENTRY_COUNT = 1000
    }
}
