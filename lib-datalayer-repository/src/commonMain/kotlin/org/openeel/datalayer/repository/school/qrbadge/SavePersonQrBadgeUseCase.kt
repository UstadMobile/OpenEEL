package org.openeel.datalayer.repository.school.qrbadge

import io.ktor.http.Url
import org.openeel.lib.directory.resources.PersonQrBadgeResource
import org.openeel.lib.directory.model.PersonQrBadge
import org.openeel.lib.directory.model.StatusEnum
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.ext.dataOrNull
import kotlin.time.Clock

class SavePersonQrBadgeUseCase(
    private val personQrBadgeResource: PersonQrBadgeResource,
) {

    enum class Outcome {
        SAVED,
        ALREADY_ASSIGNED,
    }

    data class Request(
        val personGuid: String,
        val qrCodeUrl: Url,
    )

    suspend operator fun invoke(request: Request): Outcome {
        val matchingBadges = personQrBadgeResource.listAll(
            loadParams = DataLoadParams(),
            listParams = PersonQrBadgeResource.GetListParams(
                qrCodeUrl = request.qrCodeUrl,
            ),
        ).dataOrNull() ?: error("Unable to check whether the QR badge is already assigned")

        if (matchingBadges.any { it.personGuid != request.personGuid }) {
            return Outcome.ALREADY_ASSIGNED
        }

        personQrBadgeResource.store(
            listOf(
                PersonQrBadge(
                    personGuid = request.personGuid,
                    qrCodeUrl = request.qrCodeUrl,
                    lastModified = Clock.System.now(),
                    status = StatusEnum.ACTIVE,
                )
            )
        )
        return Outcome.SAVED
    }
}
