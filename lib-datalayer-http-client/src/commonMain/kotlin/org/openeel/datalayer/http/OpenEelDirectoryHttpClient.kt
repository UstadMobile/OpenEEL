package org.openeel.datalayer.http

import io.ktor.client.HttpClient
import io.ktor.http.Url
import org.openeel.datalayer.AuthTokenProvider
import org.openeel.datalayer.http.school.ClassDirectoryResourceHttpClient
import org.openeel.datalayer.http.school.EnrollmentDirectoryResourceHttpClient
import org.openeel.datalayer.http.school.InviteResourceHttpClient
import org.openeel.datalayer.http.school.PersonDataSourceHttpClient
import org.openeel.datalayer.http.school.PersonPasskeyResourceHttpClient
import org.openeel.datalayer.http.school.PersonPasswordResourceHttpClient
import org.openeel.datalayer.http.school.PersonQrBadgeResourceHttpClient
import org.openeel.datalayer.http.school.SchoolPermissionGrantResourceHttpClient
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.ClassDirectoryResource
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.lib.directory.resources.InviteResource
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.lib.directory.resources.PersonPasswordResource
import org.openeel.lib.directory.resources.PersonQrBadgeResource
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource

class OpenEelDirectoryHttpClient(
    private val apiUrl: Url,
    private val httpClient: HttpClient,
    private val tokenProvider: AuthTokenProvider,
) : OpenEelDirectory {

    override val schoolPermissionGrantResource: SchoolPermissionGrantResource by lazy {
        SchoolPermissionGrantResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val personDirectoryResource: PersonDirectoryResource by lazy {
        PersonDataSourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val personPasskeyResource: PersonPasskeyResource by lazy {
        PersonPasskeyResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val personPasswordResource: PersonPasswordResource by lazy {
        PersonPasswordResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val classDirectoryResource: ClassDirectoryResource by lazy {
        ClassDirectoryResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val personQrBadgeResource: PersonQrBadgeResource by lazy {
        PersonQrBadgeResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val enrollmentDirectoryResource: EnrollmentDirectoryResource by lazy {
        EnrollmentDirectoryResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }

    override val inviteResource: InviteResource by lazy {
        InviteResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
        )
    }
}