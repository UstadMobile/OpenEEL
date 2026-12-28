package org.openeel.shared.domain.diagnostics

/**
 * Creates a diagnostic zip (recent logcat entries and databases) and opens the system share
 * options so the user can send it to the developers.
 */
interface ShareDiagnosticsUseCase {

    suspend operator fun invoke()

    companion object {
        const val ZIP_FILENAME_PREFIX = "openeel-diagnostics"

        const val LOGCAT_ENTRY_COUNT = 1000
    }
}
