package org.openeel.datalayer.db

import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.school.ClassDatasourceDb
import org.openeel.datalayer.db.school.EnrollmentDirectoryResourceDb
import org.openeel.datalayer.db.school.InviteResourceDb
import org.openeel.datalayer.db.school.PersonDirectoryResourceDb
import org.openeel.datalayer.db.school.PersonPasskeyResourceDb
import org.openeel.datalayer.db.school.PersonPasswordResourceDb
import org.openeel.datalayer.db.school.PersonQrBadgeResourceDb
import org.openeel.datalayer.db.school.SchoolPermissionGrantResourceDb
import org.openeel.datalayer.db.school.auth.GetAuthenticatedPersonUseCase
import org.openeel.datalayer.school.domain.CheckPersonPermissionUseCase
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.lib.directory.resources.ClassDirectoryResourceLocal
import org.openeel.lib.directory.resources.EnrollmentDirectoryResourceLocal
import org.openeel.lib.directory.resources.InviteResourceLocal
import org.openeel.lib.directory.resources.PersonDirectoryResourceLocal
import org.openeel.lib.directory.resources.PersonPasskeyResourceLocal
import org.openeel.lib.directory.resources.PersonPasswordResourceLocal
import org.openeel.lib.directory.resources.PersonQrCodeBadgeResourceLocal
import org.openeel.lib.directory.resources.SchoolPermissionGrantResourceLocal

class OpenEelDirectoryDb(
    private val schoolDb: SchoolDatabase,
    private val uidNumberMapper: UidNumberMapper,
    private val authenticatedUser: AuthenticatedUserPrincipalId?,
    private val checkPersonPermissionUseCase: CheckPersonPermissionUseCase,
) : OpenEelDirectoryLocal {

    private val getAuthenticatedPersonUseCase = GetAuthenticatedPersonUseCase(
        authenticatedUser, schoolDb, uidNumberMapper
    )

    override val schoolPermissionGrantResource: SchoolPermissionGrantResourceLocal by lazy {
        SchoolPermissionGrantResourceDb(
            schoolPermissionGrantDao = schoolDb.getSchoolPermissionGrantDao(),
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
            getAuthenticatedPersonUseCase = getAuthenticatedPersonUseCase,
        )
    }

    override val personDirectoryResource: PersonDirectoryResourceLocal by lazy {
        PersonDirectoryResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
            checkPersonPermissionUseCase = checkPersonPermissionUseCase,
        )
    }

    override val personPasskeyResource: PersonPasskeyResourceLocal by lazy {
        PersonPasskeyResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
        )
    }

    override val personPasswordResource: PersonPasswordResourceLocal by lazy {
        PersonPasswordResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            checkPersonPermissionUseCase = checkPersonPermissionUseCase,
            authenticatedUser = requireNotNull(authenticatedUser)
        )
    }

    override val personQrBadgeResource: PersonQrCodeBadgeResourceLocal by lazy {
        PersonQrBadgeResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
            checkPersonPermissionUseCase = checkPersonPermissionUseCase
        )
    }

    override val classDirectoryResource: ClassDirectoryResourceLocal by lazy {
        ClassDatasourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser)
        )
    }

    override val inviteResource: InviteResourceLocal by lazy {
        InviteResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            checkPersonPermissionUseCase = checkPersonPermissionUseCase,
            authenticatedUser = requireNotNull(authenticatedUser)
        )
    }

    override val enrollmentDirectoryResource: EnrollmentDirectoryResourceLocal by lazy {
        EnrollmentDirectoryResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
        )
    }
}