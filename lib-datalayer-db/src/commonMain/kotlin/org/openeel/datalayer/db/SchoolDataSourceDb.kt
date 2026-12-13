package org.openeel.datalayer.db

import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.school.ClassDatasourceDb
import org.openeel.datalayer.db.school.EnrollmentDirectoryResourceDb
import org.openeel.datalayer.db.school.IndicatorDataSourceDb
import org.openeel.datalayer.db.school.InviteResourceDb
import org.openeel.datalayer.db.school.PersonDirectoryResourceDb
import org.openeel.datalayer.db.school.PersonPasskeyResourceDb
import org.openeel.datalayer.db.school.PersonPasswordResourceDb
import org.openeel.datalayer.db.school.PersonQrBadgeResourceDb
import org.openeel.datalayer.db.school.ReportDataSourceDb
import org.openeel.datalayer.db.school.SchoolPermissionGrantResourceDb
import org.openeel.datalayer.db.school.auth.GetAuthenticatedPersonUseCase
import org.openeel.datalayer.db.school.auth.GetAuthenticatedXapiAgentsUseCaseDbImpl
import org.openeel.datalayer.db.school.opds.OpdsFeedDataSourceDb
import org.openeel.datalayer.db.school.opds.OpdsPublicationDataSourceDb
import org.openeel.datalayer.db.school.xapi.XapiResourceDb
import org.openeel.lib.directory.resources.ClassDirectoryResourceLocal
import org.openeel.lib.directory.resources.EnrollmentDirectoryResourceLocal
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.lib.directory.resources.InviteResourceLocal
import org.openeel.lib.directory.resources.PersonDirectoryResourceLocal
import org.openeel.lib.directory.resources.PersonPasskeyResourceLocal
import org.openeel.lib.directory.resources.PersonPasswordResourceLocal
import org.openeel.lib.directory.resources.PersonQrCodeBadgeResourceLocal
import org.openeel.datalayer.school.ReportDataSourceLocal
import org.openeel.lib.directory.resources.SchoolPermissionGrantResourceLocal
import org.openeel.datalayer.school.domain.CheckPersonPermissionUseCase
import org.openeel.datalayer.school.opds.OpdsFeedDataSourceLocal
import org.openeel.datalayer.school.opds.OpdsPublicationDataSourceLocal
import org.openeel.lib.primarykeygen.PrimaryKeyGenerator
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.lib.xapi.resources.local.XapiResourceLocal

/**
 * SchoolDataSource implementation based on a local (Room) database
 *
 * @property schoolDb the school database
 * @property uidNumberMapper string uid to number mapper
 * @property authenticatedUser the authenticated user. The DataSource will use this to carry out
 *           permission checks as required, except when using putLocal functions (which are used by
 *           the repository to cache data from upstream).
 * @property schoolUrl the schoolUrl used by the Xapi datasource when creating actor objects.
 * @property getAuthenticatedPersonUseCase Implementation of [GetAuthenticatedXapiAgentsUseCase].
 *           This is normally GetAuthenticatedXapiAgentsUseCaseDbImpl but can be overridden for
 *           testing.
 */
class SchoolDataSourceDb(
    private val schoolDb: SchoolDatabase,
    private val uidNumberMapper: UidNumberMapper,
    private val authenticatedUser: AuthenticatedUserPrincipalId?,
    private val checkPersonPermissionUseCase: CheckPersonPermissionUseCase,
    private val json: Json,
    private val defaultAppCatalogUrl: String?,
    private val primaryKeyGenerator: PrimaryKeyGenerator = PrimaryKeyGenerator(SchoolDatabase.TABLE_IDS),
    private val schoolUrl: Url,
    authenticatedXapiAgentsUseCase: GetAuthenticatedXapiAgentsUseCase? = null,
) : SchoolDataSourceLocal {

    private val getAuthenticatedPersonUseCase = GetAuthenticatedPersonUseCase(
        authenticatedUser, schoolDb, uidNumberMapper
    )

    private val getAuthenticatedXapiAgentsUseCase = authenticatedXapiAgentsUseCase ?:
        GetAuthenticatedXapiAgentsUseCaseDbImpl(getAuthenticatedPersonUseCase, schoolUrl)

    override val schoolPermissionGrantResource: SchoolPermissionGrantResourceLocal by lazy {
        SchoolPermissionGrantResourceDb(
            schoolPermissionGrantDao = schoolDb.getSchoolPermissionGrantDao(),
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
            getAuthenticatedPersonUseCase = getAuthenticatedPersonUseCase,
        )
    }

    override val personDataSource: PersonDirectoryResourceLocal by lazy {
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

    override val reportDataSource: ReportDataSourceLocal by lazy {
        ReportDataSourceDb(schoolDb)
    }

    override val indicatorDataSource: IndicatorDataSource by lazy {
        IndicatorDataSourceDb(schoolDb)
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

    override val opdsPublicationDataSource: OpdsPublicationDataSourceLocal by lazy {
        OpdsPublicationDataSourceDb(
            schoolDatabase = schoolDb,
            json = json,
            uidNumberMapper = uidNumberMapper,
            primaryKeyGenerator = primaryKeyGenerator,
        )
    }

    override val opdsFeedDataSource: OpdsFeedDataSourceLocal by lazy {
        OpdsFeedDataSourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = requireNotNull(authenticatedUser),
            json = json,
            primaryKeyGenerator = primaryKeyGenerator,
        )
    }

    override val xapiResource: XapiResourceLocal by lazy {
        XapiResourceDb(
            schoolDb = schoolDb,
            uidNumberMapper = uidNumberMapper,
            authenticatedUser = authenticatedUser,
            json = json,
            schoolUrl = schoolUrl,
            getAuthenticatedXapiAgentsUseCase = getAuthenticatedXapiAgentsUseCase,
        )
    }

}