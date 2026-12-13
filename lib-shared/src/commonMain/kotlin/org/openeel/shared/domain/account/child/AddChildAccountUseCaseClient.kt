package org.openeel.shared.domain.account.child

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.contentType
import org.openeel.datalayer.AuthTokenProvider
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.datalayer.ext.useTokenProvider
import org.openeel.datalayer.http.ext.respectEndpointUrl
import org.openeel.datalayer.http.school.SchoolUrlBasedDataSource
import org.openeel.datalayer.schooldirectory.SchoolDirectoryEntryResource

class AddChildAccountUseCaseClient(
    override val schoolUrl: Url,
    override val schoolDirectoryEntryResource: SchoolDirectoryEntryResource,
    private val httpClient: HttpClient,
    private val authTokenProvider: AuthTokenProvider,
    private val openEelDirectoryLocal: OpenEelDirectoryLocal,
) : AddChildAccountUseCase, SchoolUrlBasedDataSource {

    override suspend fun invoke(
        request: AddChildAccountUseCase.AddChildAccountRequest
    ): AddChildAccountUseCase.AddChildAccountResponse {
        return httpClient.post(
            URLBuilder(
                respectEndpointUrl(AddChildAccountUseCase.ENDPOINT_NAME)
            ).build()
        ) {
            useTokenProvider(authTokenProvider)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<AddChildAccountUseCase.AddChildAccountResponse>().also { addChildResponse ->
            openEelDirectoryLocal.personDirectoryResource.updateLocal(
                listOf(addChildResponse.parentPerson, addChildResponse.childPerson)
            )
        }
    }

}