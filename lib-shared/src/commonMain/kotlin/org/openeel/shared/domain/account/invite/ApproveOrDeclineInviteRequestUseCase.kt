package org.openeel.shared.domain.account.invite

import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.db.school.ext.isStudent
import org.openeel.datalayer.db.school.ext.isTeacher
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.lib.directory.ext.copyAsApproved
import org.openeel.datalayer.school.ext.inviteCodeOrNull
import org.openeel.lib.directory.ext.relatedPersonRoleEnum
import org.openeel.lib.directory.model.ClassInvite
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.lib.directory.model.PersonStatusEnum
import org.openeel.lib.directory.model.StatusEnum
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.shared.domain.enrollments.UpdateClazzStudentXapiGroupUseCase
import kotlin.time.Clock


/**
 * Could use the AccountManager as a dependency: any API calls need to be linked to a specific
 * account
 */
class ApproveOrDeclineInviteRequestUseCase(
    private val schoolDataSource: SchoolDataSource,
    private val updateClazzStudentXapiGroupUseCase: UpdateClazzStudentXapiGroupUseCase,
) {

    /**
     * @param approved true/false
     */
    suspend operator fun invoke(
        personUid: String,
        approved: Boolean,
    ) {
        val persons = schoolDataSource.personDataSource.list(
            loadParams = DataLoadParams(),
            params = PersonDirectoryResource.GetListParams(
                filterByPersonGuid = personUid,
                includeRelated = true,
            )
        ).dataOrNull() ?: throw IllegalArgumentException("Can't find person")

        if(persons.isEmpty())
            throw IllegalArgumentException("Could not find persons")

        val inviteCode = persons.first().inviteCodeOrNull()

        val invite = if(inviteCode != null) {
            schoolDataSource.inviteResource.findByCode(code = inviteCode).dataOrNull()
        }else {
            null
        }

        val timeNow = Clock.System.now()
        val studentOrTeacherPerson = persons.firstOrNull { it.isStudent() || it.isTeacher() }

        when {
            invite is ClassInvite -> {
                if(studentOrTeacherPerson == null)
                    throw IllegalStateException("No student or teacher found for class invitation acceptance")

                val enrollmentsToUpdate = schoolDataSource.enrollmentDirectoryResource.list(
                    loadParams = DataLoadParams(),
                    listParams = EnrollmentDirectoryResource.GetListParams(
                        personUid = studentOrTeacherPerson.guid
                    )
                ).dataOrNull() ?: emptyList()

                schoolDataSource.enrollmentDirectoryResource.store(
                    enrollmentsToUpdate.map { enrollment ->
                        if(approved) {
                            enrollment.copyAsApproved().copy(lastModified = timeNow)
                        }else {
                            enrollment.copy(
                                status = StatusEnum.TO_BE_DELETED,
                                lastModified = timeNow
                            )
                        }
                    }
                )

                val hasStudents = enrollmentsToUpdate.any {
                    it.role.relatedPersonRoleEnum == PersonRoleEnum.STUDENT
                }

                if(approved && hasStudents) {
                    updateClazzStudentXapiGroupUseCase(invite.classUid)
                }
            }

            else -> {
                //nothing more to do
            }
        }

        schoolDataSource.personDataSource.store(
            persons.map { person ->
                person.copy(
                    status = if(approved) {
                        PersonStatusEnum.ACTIVE
                    }else {
                        PersonStatusEnum.TO_BE_DELETED
                    },
                    lastModified = timeNow,
                )
            }
        )
    }

}