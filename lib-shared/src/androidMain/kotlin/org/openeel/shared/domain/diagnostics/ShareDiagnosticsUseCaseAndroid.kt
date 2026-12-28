package org.openeel.shared.domain.diagnostics

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openeel.shared.domain.diagnostics.ShareDiagnosticsUseCase.Companion.LOGCAT_ENTRY_COUNT
import org.openeel.shared.domain.diagnostics.ShareDiagnosticsUseCase.Companion.ZIP_FILENAME_PREFIX
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShareDiagnosticsUseCaseAndroid(
    private val context: Context,
    private val zipBuilder: DiagnosticsZipBuilder = DiagnosticsZipBuilder(),
) : ShareDiagnosticsUseCase {

    override suspend fun invoke() {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val zipFilename = "${ZIP_FILENAME_PREFIX}-$timestamp.zip"
        val zipFile = withContext(Dispatchers.IO) {
            val diagnosticsDir = File(context.cacheDir, "diagnostics")
            diagnosticsDir.listFiles()?.forEach { it.delete() }
            File(diagnosticsDir, zipFilename).also {
                zipBuilder(
                    zipFile = it,
                    logcat = readLogcat(),
                    databaseDir = context.getDatabasePath("placeholder.db").parentFile
                        ?: context.filesDir,
                )
            }
        }

        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.provider", zipFile
        )

        withContext(Dispatchers.Main) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, zipFilename)
                putExtra(Intent.EXTRA_TITLE, zipFilename)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(
                Intent.createChooser(sendIntent, zipFilename).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun readLogcat(): String = try {
        val process = ProcessBuilder("logcat", "-d", "-t", LOGCAT_ENTRY_COUNT.toString())
            .redirectErrorStream(true)
            .start()
        process.inputStream.bufferedReader().use { it.readText() }.also { process.waitFor() }
    } catch (e: Exception) {
        "Unable to read logcat: $e"
    }
}
