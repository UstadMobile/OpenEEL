package org.openeel.datalayer.repository

import kotlinx.serialization.json.Json
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.repository.opds.OpdsFeedDataSourceRepository
import org.openeel.datalayer.repository.opds.OpdsPublicationDataSourceRepository
import org.openeel.datalayer.repository.school.ClassDirectoryResourceRepository
import org.openeel.datalayer.repository.school.EnrollmentDirectoryResourceRepository
import org.openeel.datalayer.repository.school.InviteResourceRepository
import org.openeel.datalayer.repository.school.PersonDataSourceRepository
import org.openeel.datalayer.repository.school.PersonPasskeyResourceRepository
import org.openeel.datalayer.repository.school.PersonPasswordResourceRepository
import org.openeel.datalayer.repository.school.PersonQrCodeBadgeResourceRepository
import org.openeel.datalayer.repository.school.SchoolPermissionGrantDataSourceRepository
import org.openeel.datalayer.repository.school.xapi.XapiResourceRepository
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.datalayer.school.ReportDataSource
import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueue
import org.openeel.lib.xapi.resources.XapiResource

class SchoolDataSourceRepository(
    val local: SchoolDataSourceLocal,
    val remote: SchoolDataSource,
    private val validationHelper: ExtendedDataSourceValidationHelper,
    private val remoteWriteQueue: RemoteWriteQueue,
    private val xapiRemoteWriteQueue: XapiRemoteWriteQueue,
    private val json: Json,
) : SchoolDataSource {

    override val reportDataSource: ReportDataSource by lazy {
        local.reportDataSource
    }

    override val indicatorDataSource: IndicatorDataSource by lazy {
        local.indicatorDataSource
    }

    override val schoolPermissionGrantDataSource: SchoolPermissionGrantDataSourceRepository by lazy {
        SchoolPermissionGrantDataSourceRepository(
            local = local.schoolPermissionGrantDataSource,
            remote = remote.schoolPermissionGrantDataSource,
            validationHelper = validationHelper,
            remoteWriteQueue = remoteWriteQueue,
        )
    }

    override val classDirectoryResource: ClassDirectoryResourceRepository by lazy {
        ClassDirectoryResourceRepository(
            local = local.classDirectoryResource,
            remote = remote.classDirectoryResource,
            validationHelper = validationHelper,
            remoteWriteQueue = remoteWriteQueue,
        )
    }

    override val enrollmentDirectoryResource: EnrollmentDirectoryResourceRepository by lazy {
        EnrollmentDirectoryResourceRepository(
            local = local.enrollmentDirectoryResource,
            remote = remote.enrollmentDirectoryResource,
            validationHelper = validationHelper,
            remoteWriteQueue = remoteWriteQueue,
        )
    }

    override val personDataSource: PersonDataSourceRepository by lazy {
        PersonDataSourceRepository(
            local.personDataSource,
            remote.personDataSource,
            validationHelper,
            remoteWriteQueue
        )
    }

    override val personPasswordResource: PersonPasswordResourceRepository by lazy {
        PersonPasswordResourceRepository(
            local = local.personPasswordResource,
            remote = remote.personPasswordResource,
            validationHelper = validationHelper,
            remoteWriteQueue = remoteWriteQueue,
        )
    }
    override val personQrBadgeResource: PersonQrCodeBadgeResourceRepository by lazy {
        PersonQrCodeBadgeResourceRepository(
            local = local.personQrBadgeResource,
            remote = remote.personQrBadgeResource,
            validationHelper = validationHelper,
            remoteWriteQueue = remoteWriteQueue,
        )
    }
    override val personPasskeyResource: PersonPasskeyResource by lazy {
        PersonPasskeyResourceRepository(
            local = local.personPasskeyResource,
            remote = remote.personPasskeyResource,
            validationHelper = validationHelper
        )
    }

    override val inviteResource: InviteResourceRepository by lazy {
        InviteResourceRepository(
            local = local.inviteResource,
            remote = remote.inviteResource,
            remoteWriteQueue = remoteWriteQueue,
            validationHelper = validationHelper
        )
    }

    override val opdsPublicationDataSource: OpdsPublicationDataSource by lazy {
        OpdsPublicationDataSourceRepository(
            local = local.opdsPublicationDataSource,
            remote = remote.opdsPublicationDataSource,
        )
    }

    override val opdsFeedDataSource: OpdsFeedDataSourceRepository by lazy {
        OpdsFeedDataSourceRepository(
            local = local.opdsFeedDataSource,
            remote = remote.opdsFeedDataSource,
        )
    }

    override val xapiResource: XapiResource by lazy {
        XapiResourceRepository(
            local = local.xapiResource,
            remote = remote.xapiResource,
            remoteWriteQueue = xapiRemoteWriteQueue,
            json = json,
        )
    }
}