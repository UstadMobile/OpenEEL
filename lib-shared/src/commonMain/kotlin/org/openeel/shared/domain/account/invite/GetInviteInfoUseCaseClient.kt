package org.openeel.shared.domain.account.invite

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import org.openeel.shared.ext.resolveRespectExtUrlForSchool
import org.openeel.datalayer.respect.model.invite.InviteInfo
import org.openeel.datalayer.schooldirectory.SchoolDirectoryEntryResource

class GetInviteInfoUseCaseClient(
    val schoolUrl: Url,
    val schoolDirectoryEntryResource: SchoolDirectoryEntryResource,
    private val httpClient: HttpClient,
): GetInviteInfoUseCase {

    override suspend fun invoke(code: String): InviteInfo {
        return httpClient.get(
            URLBuilder(
                url = schoolDirectoryEntryResource.resolveRespectExtUrlForSchool(
                    schoolUrl = schoolUrl, resourcePath = "invite/info"
                )
            ).apply {
                parameters.append("code", code)
            }.build()

        ).body()
    }
}
