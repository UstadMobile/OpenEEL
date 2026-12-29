package org.openeel.server.routes.e2etestartifactsroute

import io.github.aakira.napier.Napier
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import org.openeel.server.util.ext.HttpStatusException
import org.openeel.shared.domain.e2eartifactupload.E2EArtifactUploadUseCase
import java.io.File
import java.util.zip.ZipFile


@Suppress("FunctionName")
fun Route.ReceiveE2EArtifactUploadRoute(e2eUploadsDir: File) {
    e2eUploadsDir.mkdirs()
    post(E2EArtifactUploadUseCase.ENDPOINT_RECEIVE) {
        Napier.d(tag = E2EArtifactUploadUseCase.LOGTAG, message = "Receive")
        val artifactName = call.request.queryParameters[E2EArtifactUploadUseCase.PARAM_NAME_ARTIFACT_NAME]
            ?: throw HttpStatusException("No artifact name", statusCode = HttpStatusCode.BadRequest)

        if (!artifactName.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
            call.respond(HttpStatusCode.BadRequest, "name must contain only letters, digits, or underscores")
            return@post
        }

        val tempFile = File(e2eUploadsDir, "$artifactName.tmp")
        tempFile.writeBytes(call.receive<ByteArray>())

        if (!tempFile.isValidZip()) {
            tempFile.delete()
            call.respond(HttpStatusCode.BadRequest, "corrupt zip file")
            return@post
        }

        val zipFile = File(e2eUploadsDir, "$artifactName.zip")
        tempFile.renameTo(zipFile)
        Napier.i(tag = E2EArtifactUploadUseCase.LOGTAG, message = "Received: $artifactName saved to ${zipFile.absolutePath}")
        call.respond(HttpStatusCode.OK)
    }
}

private fun File.isValidZip(): Boolean = try {
    ZipFile(this).use { true }
} catch (_: Exception) {
    false
}