package org.openeel.lib.test.clientservertest

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.http.Url
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.SchoolDatabase
import org.openeel.datalayer.db.SchoolDataSourceDb
import org.openeel.datalayer.db.OpenEelDirectoryDb
import org.openeel.datalayer.db.school.domain.AddDefaultSchoolPermissionGrantsUseCase
import org.openeel.datalayer.db.school.domain.CheckPersonPermissionUseCaseDbImpl
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonGenderEnum
import org.openeel.lib.directory.model.PersonRole
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.datalayer.shared.XXHashUidNumberMapper
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.libxxhash.XXStringHasher
import org.openeel.libxxhash.jvmimpl.XXStringHasherCommonJvm
import java.io.File

data class SchoolDbDataSourceContext(
    val db: SchoolDatabase,
    val datasource: SchoolDataSourceLocal,
    val directory: OpenEelDirectoryLocal,
)

suspend fun withSchoolDbDataSource(
    dbDir: File,
    dbFilename: String = "school.db",
    schoolUrl: Url,
    stringHasher: XXStringHasher = XXStringHasherCommonJvm(),
    localAuthenticatedUser: AuthenticatedUserPrincipalId = AuthenticatedUserPrincipalId("1"),
    uidMapper: UidNumberMapper = XXHashUidNumberMapper(stringHasher),
    getAuthenticatedXapiAgentsUseCase: GetAuthenticatedXapiAgentsUseCase? = null,
    block: suspend SchoolDbDataSourceContext.() -> Unit,
) {
    val schoolDb = Room.databaseBuilder<SchoolDatabase>(
        name = File(dbDir, dbFilename).absolutePath
    ).setDriver(BundledSQLiteDriver())
        .build()

    val checkPersonPermissionUseCase = CheckPersonPermissionUseCaseDbImpl(
        authenticatedUser = localAuthenticatedUser,
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
    )

    val schoolDataSource = SchoolDataSourceDb(
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
        authenticatedUser = localAuthenticatedUser,
        checkPersonPermissionUseCase = checkPersonPermissionUseCase,
        defaultAppCatalogUrl = null,
        json = Json { ignoreUnknownKeys = true },
        schoolUrl = schoolUrl,
        authenticatedXapiAgentsUseCase = getAuthenticatedXapiAgentsUseCase,
    )

    val directory = OpenEelDirectoryDb(
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
        authenticatedUser = localAuthenticatedUser,
        checkPersonPermissionUseCase = checkPersonPermissionUseCase,
    )

    block(SchoolDbDataSourceContext(schoolDb, schoolDataSource, directory))
}

/**
 *
 */
fun newLocalSchoolDatabase(
    dir: File,
    schoolUrl: Url,
    stringHasher: XXStringHasher = XXStringHasherCommonJvm(),
    localAuthenticatedUser: AuthenticatedUserPrincipalId,
    uidMapper: UidNumberMapper = XXHashUidNumberMapper(stringHasher),
    getAuthenticatedXapiAgentsUseCase: GetAuthenticatedXapiAgentsUseCase? = null,
): Triple<SchoolDatabase, SchoolDataSourceLocal, OpenEelDirectoryLocal> {
    val schoolDb = Room.databaseBuilder<SchoolDatabase>(
        name = File(dir, "school.db").absolutePath
    ).setDriver(BundledSQLiteDriver())
        .build()

    val checkPersonPermissionUseCase = CheckPersonPermissionUseCaseDbImpl(
        authenticatedUser = localAuthenticatedUser,
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
    )

    val schoolDataSource = SchoolDataSourceDb(
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
        authenticatedUser = localAuthenticatedUser,
        checkPersonPermissionUseCase = checkPersonPermissionUseCase,
        defaultAppCatalogUrl = null,
        json = Json { ignoreUnknownKeys = true },
        schoolUrl = schoolUrl,
        authenticatedXapiAgentsUseCase = getAuthenticatedXapiAgentsUseCase,
    )

    val directory = OpenEelDirectoryDb(
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
        authenticatedUser = localAuthenticatedUser,
        checkPersonPermissionUseCase = checkPersonPermissionUseCase,
    )

    return Triple(schoolDb, schoolDataSource, directory)
}

suspend fun OpenEelDirectoryLocal.insertAdminAndDefaultGrants(
    schoolDb: SchoolDatabase,
    adminPerson: Person = Person(
        guid = "1",
        givenName = "Admin",
        familyName = "User",
        gender = PersonGenderEnum.UNSPECIFIED,
        roles = listOf(
            PersonRole(true, PersonRoleEnum.SYSTEM_ADMINISTRATOR)
        ),
    ),
    uidNumberMapper: UidNumberMapper = XXHashUidNumberMapper(XXStringHasherCommonJvm()),
): Person {
    personDirectoryResource.updateLocal(listOf(adminPerson))
    AddDefaultSchoolPermissionGrantsUseCase(
        schoolDb = schoolDb,
        uidNumberMapper = uidNumberMapper,
    ).invoke()
    return adminPerson
}

