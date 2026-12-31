package org.openeel.lib.directory.openeel.http

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.Url
import org.openeel.lib.directory.openeel.http.resources.ClassDirectoryResourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.EnrollmentDirectoryResourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.InviteResourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.PersonDataSourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.PersonPasskeyResourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.PersonPasswordResourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.PersonQrBadgeResourceHttpClient
import org.openeel.lib.directory.openeel.http.resources.SchoolPermissionGrantResourceHttpClient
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
    private val configureRequest: HttpRequestBuilder.() -> Unit,
) : OpenEelDirectory {

    override val schoolPermissionGrantResource: SchoolPermissionGrantResource by lazy {
        SchoolPermissionGrantResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val personDirectoryResource: PersonDirectoryResource by lazy {
        PersonDataSourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val personPasskeyResource: PersonPasskeyResource by lazy {
        PersonPasskeyResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val personPasswordResource: PersonPasswordResource by lazy {
        PersonPasswordResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val classDirectoryResource: ClassDirectoryResource by lazy {
        ClassDirectoryResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val personQrBadgeResource: PersonQrBadgeResource by lazy {
        PersonQrBadgeResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val enrollmentDirectoryResource: EnrollmentDirectoryResource by lazy {
        EnrollmentDirectoryResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }

    override val inviteResource: InviteResource by lazy {
        InviteResourceHttpClient(
            apiUrl = apiUrl,
            httpClient = httpClient,
            configureRequest = configureRequest,
        )
    }
}