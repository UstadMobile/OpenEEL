package org.openeel.datalayer.db.school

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
                val openEelDirectory = db.toOpenEelDirectory(
                    authenticatedUserUid = adminUid,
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


                openEelDirectory.insertAdmin(adminUid)
                AddDefaultSchoolPermissionGrantsUseCase(
                    db, XXHashUidNumberMapper(XXStringHasherCommonJvm())
                ).invoke()
                openEelDirectory.personDirectoryResource.store(listOf(parentPerson, childPerson))
                val parentFromDb = openEelDirectory.personDirectoryResource.findByGuid(DataLoadParams(), parentGuid).dataOrNull()
                val childFromDb = openEelDirectory.personDirectoryResource.findByGuid(DataLoadParams(), childGuid).dataOrNull()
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
                val openEelDirectory = db.toOpenEelDirectory(
                    authenticatedUserUid = adminUid,
                )
                val person = Person(
                    guid = personGuid,
                    username = username,
                    givenName = "Jane",
                    familyName = "Doe",
                    gender = PersonGenderEnum.FEMALE,
                    roles = listOf(PersonRole(true, PersonRoleEnum.STUDENT)),
                )

                openEelDirectory.insertAdmin(adminUid)
                AddDefaultSchoolPermissionGrantsUseCase(
                    db, XXHashUidNumberMapper(XXStringHasherCommonJvm())
                ).invoke()
                openEelDirectory.personDirectoryResource.store(listOf(person))

                assertEquals(
                    personGuid,
                    openEelDirectory.personDirectoryResource.findByUsername(DataLoadParams(), username).dataOrNull()?.guid,
                )
                assertEquals(
                    null,
                    openEelDirectory.personDirectoryResource.findByUsername(DataLoadParams(), "unknown").dataOrNull(),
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
                val openEelDirectory = db.toOpenEelDirectory(
                    authenticatedUserUid = adminUid,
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

                openEelDirectory.insertAdmin(adminUid)
                AddDefaultSchoolPermissionGrantsUseCase(
                    db, XXHashUidNumberMapper(XXStringHasherCommonJvm())
                ).invoke()
                openEelDirectory.personDirectoryResource.store(listOf(parentPerson, childPerson, teacherPerson))

                val listWithoutStudents = openEelDirectory.personDirectoryResource.list(
                    loadParams = DataLoadParams(),
                    params = PersonDirectoryResource.GetListParams(
                        excludeByPersonRole = PersonRoleEnum.STUDENT
                    )
                ).dataOrNull()

                assertEquals(
                    listOf(adminUid, parentGuid, teacherGuid),
                    listWithoutStudents?.map { it.guid }?.sorted()
                )

                val listOnlyTeachers = openEelDirectory.personDirectoryResource.list(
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