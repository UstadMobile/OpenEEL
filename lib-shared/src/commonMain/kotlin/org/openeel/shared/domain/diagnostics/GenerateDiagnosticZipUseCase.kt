package org.openeel.shared.domain.diagnostics

import kotlinx.io.files.Path

interface GenerateDiagnosticZipUseCase {

    suspend operator fun invoke(destinationZipPath: Path)

}
