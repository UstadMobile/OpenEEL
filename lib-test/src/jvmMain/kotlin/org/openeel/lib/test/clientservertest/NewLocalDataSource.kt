package org.openeel.lib.test.clientservertest

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.serialization.json.Json
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.SchoolDatabase
import org.openeel.datalayer.db.OpenEelDirectoryDb
import org.openeel.datalayer.db.school.domain.AddDefaultSchoolPermissionGrantsUseCase
import org.openeel.datalayer.db.school.domain.CheckPersonPermissionUseCaseDbImpl
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.lib.xapi.roomdb.XapiDatabase
import org.openeel.lib.xapi.roomdb.XapiResourceDb
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonGenderEnum
import org.openeel.lib.directory.model.PersonRole
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.datalayer.shared.XXHashUidNumberMapper
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.lib.xapi.resources.local.XapiResourceLocal
import org.openeel.libxxhash.XXStringHasher
import org.openeel.libxxhash.jvmimpl.XXStringHasherCommonJvm
import java.io.File

data class SchoolDbDataSourceContext(
    val db: SchoolDatabase,
    val xapiDb: XapiDatabase,
    val directory: OpenEelDirectoryLocal,
    val xapiResource: XapiResourceLocal,
)

fun XapiDatabase.toXapiResource(
    uidMapper: UidNumberMapper = XXHashUidNumberMapper(XXStringHasherCommonJvm()),
    json: Json = Json { ignoreUnknownKeys = true },
): XapiResourceLocal {
    return XapiResourceDb(
        xapiDb = this,
        uidNumberMapper = { uidMapper(it) },
        json = json,
    )
}

suspend fun withSchoolDbDataSource(
    dbDir: File,
    dbFilename: String = "school.db",
    stringHasher: XXStringHasher = XXStringHasherCommonJvm(),
    localAuthenticatedUser: AuthenticatedUserPrincipalId = AuthenticatedUserPrincipalId("1"),
    uidMapper: UidNumberMapper = XXHashUidNumberMapper(stringHasher),
    @Suppress("UNUSED_PARAMETER")
    getAuthenticatedXapiAgentsUseCase: GetAuthenticatedXapiAgentsUseCase? = null,
    block: suspend SchoolDbDataSourceContext.() -> Unit,
) {
    val schoolDb = Room.databaseBuilder<SchoolDatabase>(
        name = File(dbDir, dbFilename).absolutePath
    ).setDriver(BundledSQLiteDriver())
        .build()

    val xapiDb = newLocalXapiDatabase(
        dir = dbDir,
        dbFilename = "${dbFilename}_xapi",
    )

    val checkPersonPermissionUseCase = CheckPersonPermissionUseCaseDbImpl(
        authenticatedUser = localAuthenticatedUser,
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
    )

    val xapiResource = xapiDb.toXapiResource(uidMapper = uidMapper)

    val directory = OpenEelDirectoryDb(
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
        authenticatedUser = localAuthenticatedUser,
        checkPersonPermissionUseCase = checkPersonPermissionUseCase,
    )

    block(SchoolDbDataSourceContext(schoolDb, xapiDb, directory, xapiResource))
}

/**
 *
 */
fun newLocalSchoolDatabase(
    dir: File,
    stringHasher: XXStringHasher = XXStringHasherCommonJvm(),
    localAuthenticatedUser: AuthenticatedUserPrincipalId,
    uidMapper: UidNumberMapper = XXHashUidNumberMapper(stringHasher),
): Pair<SchoolDatabase, OpenEelDirectoryLocal> {
    val schoolDb = Room.databaseBuilder<SchoolDatabase>(
        name = File(dir, "school.db").absolutePath
    ).setDriver(BundledSQLiteDriver())
        .build()

    val checkPersonPermissionUseCase = CheckPersonPermissionUseCaseDbImpl(
        authenticatedUser = localAuthenticatedUser,
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
    )

    val directory = OpenEelDirectoryDb(
        schoolDb = schoolDb,
        uidNumberMapper = uidMapper,
        authenticatedUser = localAuthenticatedUser,
        checkPersonPermissionUseCase = checkPersonPermissionUseCase,
    )

    return schoolDb to directory
}

fun newLocalXapiDatabase(
    dir: File,
    dbFilename: String = "xapi.db",
): XapiDatabase = Room.databaseBuilder<XapiDatabase>(
    name = File(dir, dbFilename).absolutePath
).setDriver(BundledSQLiteDriver())
    .build()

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

