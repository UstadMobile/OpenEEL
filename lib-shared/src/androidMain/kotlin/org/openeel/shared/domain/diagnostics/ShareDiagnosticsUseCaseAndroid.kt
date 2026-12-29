package org.openeel.shared.domain.diagnostics

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShareDiagnosticsUseCaseAndroid(
    private val context: Context,
    private val generateDiagnosticZipUseCase: GenerateDiagnosticZipUseCase,
) : ShareDiagnosticsUseCase {

    override suspend fun invoke() {
        val zipFile = withContext(Dispatchers.IO) {
            val diagnosticsDir = File(context.cacheDir, DIAGNOSTICS_DIR)
            diagnosticsDir.listFiles()?.forEach { it.delete() }
            File(diagnosticsDir, zipFilename())
        }
        generateDiagnosticZipUseCase(Path(zipFile.absolutePath))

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

    companion object {
        private const val DIAGNOSTICS_DIR = "diagnostics"

        private const val ZIP_FILENAME_PREFIX = "openeel-diagnostics"
    }
}
