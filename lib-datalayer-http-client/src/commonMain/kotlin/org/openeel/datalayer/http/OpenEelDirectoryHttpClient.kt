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
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.schooldirectory.SchoolDirectoryEntryResource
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
    private val schoolUrl: Url,
    private val schoolDirectoryEntryResource: SchoolDirectoryEntryResource,
    private val httpClient: HttpClient,
    private val tokenProvider: AuthTokenProvider,
    private val validationHelper: ExtendedDataSourceValidationHelper,
) : OpenEelDirectory {

    override val schoolPermissionGrantResource: SchoolPermissionGrantResource by lazy {
        SchoolPermissionGrantResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val personDirectoryResource: PersonDirectoryResource by lazy {
        PersonDataSourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val personPasskeyResource: PersonPasskeyResource by lazy {
        PersonPasskeyResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val personPasswordResource: PersonPasswordResource by lazy {
        PersonPasswordResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val classDirectoryResource: ClassDirectoryResource by lazy {
        ClassDirectoryResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val personQrBadgeResource: PersonQrBadgeResource by lazy {
        PersonQrBadgeResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val enrollmentDirectoryResource: EnrollmentDirectoryResource by lazy {
        EnrollmentDirectoryResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val inviteResource: InviteResource by lazy {
        InviteResourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }
}