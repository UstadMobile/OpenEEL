package org.openeel.datalayer.repository

import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.repository.school.ClassDirectoryResourceRepository
import org.openeel.datalayer.repository.school.EnrollmentDirectoryResourceRepository
import org.openeel.datalayer.repository.school.InviteResourceRepository
import org.openeel.datalayer.repository.school.PersonDataSourceRepository
import org.openeel.datalayer.repository.school.PersonPasskeyResourceRepository
import org.openeel.datalayer.repository.school.PersonPasswordResourceRepository
import org.openeel.datalayer.repository.school.PersonQrCodeBadgeResourceRepository
import org.openeel.datalayer.repository.school.SchoolPermissionGrantResourceRepository
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.OpenEelDirectoryLocal

class OpenEelDirectoryRepository(
    private val local: OpenEelDirectoryLocal,
    private val remote: OpenEelDirectory,
    private val validationHelper: ExtendedDataSourceValidationHelper,
    private val remoteWriteQueue: RemoteWriteQueue,
) : OpenEelDirectory {

    override val personDirectoryResource: PersonDataSourceRepository by lazy {
        PersonDataSourceRepository(
            local = local.personDirectoryResource,
            remote = remote.personDirectoryResource,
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

    override val inviteResource: InviteResourceRepository? by lazy {
        local.inviteResource?.let { localResource ->
            remote.inviteResource?.let { remoteResource ->
                InviteResourceRepository(
                    local = localResource,
                    remote = remoteResource,
                    remoteWriteQueue = remoteWriteQueue,
                    validationHelper = validationHelper,
                )
            }
        }
    }

    override val personPasskeyResource: PersonPasskeyResourceRepository? by lazy {
        local.personPasskeyResource?.let { localResource ->
            remote.personPasskeyResource?.let { remoteResource ->
                PersonPasskeyResourceRepository(
                    local = localResource,
                    remote = remoteResource,
                    validationHelper = validationHelper,
                )
            }
        }
    }

    override val personPasswordResource: PersonPasswordResourceRepository? by lazy {
        local.personPasswordResource?.let { localResource ->
            remote.personPasswordResource?.let { remoteResource ->
                PersonPasswordResourceRepository(
                    local = localResource,
                    remote = remoteResource,
                    validationHelper = validationHelper,
                    remoteWriteQueue = remoteWriteQueue,
                )
            }
        }
    }

    override val personQrBadgeResource: PersonQrCodeBadgeResourceRepository? by lazy {
        local.personQrBadgeResource?.let { localResource ->
            remote.personQrBadgeResource?.let { remoteResource ->
                PersonQrCodeBadgeResourceRepository(
                    local = localResource,
                    remote = remoteResource,
                    validationHelper = validationHelper,
                    remoteWriteQueue = remoteWriteQueue,
                )
            }
        }
    }

    override val schoolPermissionGrantResource: SchoolPermissionGrantResourceRepository? by lazy {
        local.schoolPermissionGrantResource?.let { localResource ->
            remote.schoolPermissionGrantResource?.let { remoteResource ->
                SchoolPermissionGrantResourceRepository(
                    local = localResource,
                    remote = remoteResource,
                    validationHelper = validationHelper,
                    remoteWriteQueue = remoteWriteQueue,
                )
            }
        }
    }
}