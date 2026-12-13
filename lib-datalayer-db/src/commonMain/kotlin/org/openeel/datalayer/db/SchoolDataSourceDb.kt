package org.openeel.datalayer.db

import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.school.IndicatorDataSourceDb
import org.openeel.datalayer.db.school.ReportDataSourceDb
import org.openeel.datalayer.db.school.auth.GetAuthenticatedPersonUseCase
import org.openeel.datalayer.db.school.auth.GetAuthenticatedXapiAgentsUseCaseDbImpl
import org.openeel.datalayer.db.school.opds.OpdsFeedDataSourceDb
import org.openeel.datalayer.db.school.opds.OpdsPublicationDataSourceDb
import org.openeel.datalayer.db.school.xapi.XapiResourceDb
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.datalayer.school.ReportDataSourceLocal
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


    override val reportDataSource: ReportDataSourceLocal by lazy {
        ReportDataSourceDb(schoolDb)
    }

    override val indicatorDataSource: IndicatorDataSource by lazy {
        IndicatorDataSourceDb(schoolDb)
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