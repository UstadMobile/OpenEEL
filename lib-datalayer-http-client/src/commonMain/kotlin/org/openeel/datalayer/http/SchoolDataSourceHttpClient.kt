package org.openeel.datalayer.http

import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthTokenProvider
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.http.ext.schoolDirectoryEntryOrNull
import org.openeel.datalayer.http.school.ClassDirectoryResourceHttpClient
import org.openeel.datalayer.http.school.EnrollmentDirectoryResourceHttpClient
import org.openeel.datalayer.http.school.InviteResourceHttpClient
import org.openeel.datalayer.http.school.PersonDataSourceHttpClient
import org.openeel.datalayer.http.school.PersonPasskeyResourceHttpClient
import org.openeel.datalayer.http.school.PersonPasswordResourceHttpClient
import org.openeel.datalayer.http.school.PersonQrBadgeResourceHttpClient
import org.openeel.datalayer.http.school.SchoolPermissionGrantDataSourceHttpClient
import org.openeel.datalayer.http.school.opds.OpdsFeedDataSourceHttpClient
import org.openeel.datalayer.http.school.opds.OpdsPublicationDataSourceHttpClient
import org.openeel.datalayer.http.school.xapi.XapiResourceHttpClient
import org.openeel.datalayer.networkvalidation.BaseDataSourceValidationHelper
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.lib.directory.resources.ClassDirectoryResource
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.lib.directory.resources.InviteResource
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.lib.directory.resources.PersonPasswordResource
import org.openeel.lib.directory.resources.PersonQrBadgeResource
import org.openeel.datalayer.school.ReportDataSource
import org.openeel.datalayer.school.SchoolPermissionGrantDataSource
import org.openeel.datalayer.school.opds.OpdsFeedDataSource
import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.datalayer.schooldirectory.SchoolDirectoryEntryResource
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.directory.resources.PersonDirectoryResource

class SchoolDataSourceHttpClient(
    private val schoolUrl: Url,
    private val schoolDirectoryEntryResource: SchoolDirectoryEntryResource,
    private val httpClient: HttpClient,
    private val tokenProvider: AuthTokenProvider,
    private val validationHelper: ExtendedDataSourceValidationHelper,
    private val json: Json,
    private val defaultAppCatalogUrl: String?,
    private val opdsFeedValidationHelper: BaseDataSourceValidationHelper? = null,
    private val opdsPublicationValidationHelper: BaseDataSourceValidationHelper? = null,
) : SchoolDataSource {

    override val schoolPermissionGrantDataSource: SchoolPermissionGrantDataSource by lazy {
        SchoolPermissionGrantDataSourceHttpClient(
            schoolUrl = schoolUrl,
            schoolDirectoryEntryResource = schoolDirectoryEntryResource,
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            validationHelper = validationHelper,
        )
    }

    override val personDataSource: PersonDirectoryResource by lazy {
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

    override val reportDataSource: ReportDataSource
        get() = TODO("Not yet implemented")

    override val indicatorDataSource: IndicatorDataSource
        get() = TODO("Not yet implemented")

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

    override val opdsPublicationDataSource: OpdsPublicationDataSource by lazy {
        OpdsPublicationDataSourceHttpClient(
            httpClient = httpClient,
            json = json,
            publicationValidationHelper =  opdsPublicationValidationHelper,
        )
    }

    override val opdsFeedDataSource: OpdsFeedDataSource by lazy {
        OpdsFeedDataSourceHttpClient(
            httpClient = httpClient,
        )
    }

    override val xapiResource: XapiResource by lazy {
        XapiResourceHttpClient(
            xapiUrl = {
                schoolDirectoryEntryResource.schoolDirectoryEntryOrNull(schoolUrl)?.xapi
                    ?: throw IllegalStateException("SchoolUrl $schoolUrl has no XAPI URL")
            },
            httpClient = httpClient,
            tokenProvider = tokenProvider,
            json = json,
        )
    }

}