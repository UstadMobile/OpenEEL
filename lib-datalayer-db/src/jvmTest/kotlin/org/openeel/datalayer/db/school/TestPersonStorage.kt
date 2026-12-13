package org.openeel.datalayer.db.school

import io.ktor.http.Url
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.datalayer.db.school.domain.AddDefaultSchoolPermissionGrantsUseCase
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonGenderEnum
import org.openeel.lib.directory.model.PersonRole
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.directory.resources.ext.findByGuid
import org.openeel.lib.directory.resources.ext.findByUsername
import org.openeel.datalayer.shared.XXHashUidNumberMapper
import org.openeel.libxxhash.jvmimpl.XXStringHasherCommonJvm
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class TestPersonStorage {


    @JvmField
    @Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun givenPersonStoredWithRolesAndRelatedPersons_whenStored_thenShouldMatch() {
        val adminUid = "1"
        val parentGuid = "2"
        val childGuid = "3"

        runBlocking {
            testSchoolDb(temporaryFolder.newFolder()) { db ->
                val schoolDs = db.toDataSource(
                    authenticatedUserUid = adminUid,
                    schoolUrl = Url("http://localhost:8098/"),
                )

                val parentPerson = Person(
                    guid = parentGuid,
                    givenName = "Parent",
                    familyName = "Person",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.PARENT)),
                    relatedPersonUids = listOf(childGuid)
                )

                val childPerson = Person(
                    guid = childGuid,
                    givenName = "Child",
                    familyName = "Person",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.STUDENT)),
                    relatedPersonUids = listOf(parentGuid),
                )

                fun assertDetailsMatch(expected: Person, actual: Person?) {
                    assertContentEquals(expected.relatedPersonUids, actual?.relatedPersonUids)
                    assertEquals(expected.givenName, actual?.givenName)
                    assertContentEquals(expected.roles, actual?.roles)
                }


                schoolDs.insertAdmin(adminUid)
                AddDefaultSchoolPermissionGrantsUseCase(
                    db, XXHashUidNumberMapper(XXStringHasherCommonJvm())
                ).invoke()
                schoolDs.personDataSource.store(listOf(parentPerson, childPerson))
                val parentFromDb = schoolDs.personDataSource.findByGuid(DataLoadParams(), parentGuid).dataOrNull()
                val childFromDb = schoolDs.personDataSource.findByGuid(DataLoadParams(), childGuid).dataOrNull()
                assertDetailsMatch(parentPerson, parentFromDb)
                assertDetailsMatch(childPerson, childFromDb)

            }
        }
    }

    @Test
    fun givenPersonStoredWithUsername_whenQueriedByUsername_thenShouldReturnMatchingPerson() {
        val adminUid = "1"
        val personGuid = "2"
        val username = "jane.doe"

        runBlocking {
            testSchoolDb(temporaryFolder.newFolder()) { db ->
                val schoolDs = db.toDataSource(
                    authenticatedUserUid = adminUid,
                    schoolUrl = Url("http://localhost:8098/"),
                )
                val person = Person(
                    guid = personGuid,
                    username = username,
                    givenName = "Jane",
                    familyName = "Doe",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.STUDENT)),
                )

                schoolDs.insertAdmin(adminUid)
                AddDefaultSchoolPermissionGrantsUseCase(
                    db, XXHashUidNumberMapper(XXStringHasherCommonJvm())
                ).invoke()
                schoolDs.personDataSource.store(listOf(person))

                assertEquals(
                    personGuid,
                    schoolDs.personDataSource.findByUsername(DataLoadParams(), username).dataOrNull()?.guid,
                )
                assertEquals(
                    null,
                    schoolDs.personDataSource.findByUsername(DataLoadParams(), "unknown").dataOrNull(),
                )
            }
        }
    }

    @Test
    fun givenPersonsWithDifferentRoles_whenQueriedWithExcludeByPersonRole_thenShouldExcludeExpectedRoles() {
        val adminUid = "1"
        val parentGuid = "2"
        val childGuid = "3"
        val teacherGuid = "4"

        runBlocking {
            testSchoolDb(temporaryFolder.newFolder()) { db ->
                val schoolDs = db.toDataSource(
                    authenticatedUserUid = adminUid,
                    schoolUrl = Url("http://localhost:8098/"),
                )

                val parentPerson = Person(
                    guid = parentGuid,
                    givenName = "Parent",
                    familyName = "Person",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.PARENT)),
                )

                val childPerson = Person(
                    guid = childGuid,
                    givenName = "Child",
                    familyName = "Person",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.STUDENT)),
                )

                val teacherPerson = Person(
                    guid = teacherGuid,
                    givenName = "Teacher",
                    familyName = "Person",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.TEACHER)),
                )

                schoolDs.insertAdmin(adminUid)
                AddDefaultSchoolPermissionGrantsUseCase(
                    db, XXHashUidNumberMapper(XXStringHasherCommonJvm())
                ).invoke()
                schoolDs.personDataSource.store(listOf(parentPerson, childPerson, teacherPerson))

                val listWithoutStudents = schoolDs.personDataSource.list(
                    loadParams = DataLoadParams(),
                    params = PersonDirectoryResource.GetListParams(
                        excludeByPersonRole = PersonRoleEnum.STUDENT
                    )
                ).dataOrNull()

                assertEquals(
                    listOf(adminUid, parentGuid, teacherGuid),
                    listWithoutStudents?.map { it.guid }?.sorted()
                )

                val listOnlyTeachers = schoolDs.personDataSource.list(
                    loadParams = DataLoadParams(),
                    params = PersonDirectoryResource.GetListParams(
                        filterByPersonRole = PersonRoleEnum.TEACHER
                    )
                ).dataOrNull()

                assertEquals(
                    listOf(teacherGuid),
                    listOnlyTeachers?.map { it.guid }
                )
            }
        }
    }


}