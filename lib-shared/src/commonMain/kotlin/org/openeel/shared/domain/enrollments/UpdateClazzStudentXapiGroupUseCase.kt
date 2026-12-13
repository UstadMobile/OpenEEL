package org.openeel.shared.domain.enrollments

import io.github.aakira.napier.Napier
import io.ktor.http.Url
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.SchoolDataSource
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.directory.resources.ext.findByGuid
import org.openeel.datalayer.school.ext.asXapiAgent
import org.openeel.lib.directory.model.EnrollmentRoleEnum
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.xapi.model.XapiStatement
import org.openeel.lib.xapi.model.XapiVerb
import org.openeel.shared.ext.studentsXapiGroup
import kotlin.uuid.ExperimentalUuidApi

class UpdateClazzStudentXapiGroupUseCase(
    private val openEelDirectory: OpenEelDirectory,
    private val schoolDataSource: SchoolDataSource,
    private val authenticatedUserPrincipalId: AuthenticatedUserPrincipalId,
    private val schoolUrl: Url,
) {

    @OptIn(ExperimentalUuidApi::class)
    suspend operator fun invoke(
        clazzUid: String,
    ) {
        val studentsInClass = openEelDirectory.personDirectoryResource.list(
            loadParams = DataLoadParams(),
            params = PersonDirectoryResource.GetListParams(
                filterByClazzUid = clazzUid,
                filterByEnrolmentRole = EnrollmentRoleEnum.STUDENT,
            )
        ).dataOrNull()

        val clazz = openEelDirectory.classDirectoryResource.findByGuid(
            params = DataLoadParams(),
            guid = clazzUid,
        ).dataOrNull()

        val activePerson = openEelDirectory.personDirectoryResource.findByGuid(
            loadParams = DataLoadParams(onlyIfCached = true),
            guid = authenticatedUserPrincipalId.guid,
        ).dataOrNull()

        if(studentsInClass == null || clazz == null || activePerson == null) {
            Napier.w("No enrollments: something bad: students=$studentsInClass clazz=$clazz")
            return
        }

        schoolDataSource.xapiResource.statements.post(
            listOf(
                XapiStatement(
                    actor = activePerson.asXapiAgent(schoolUrl),
                    verb = XapiVerb(id = XapiVerb.ID_SAVED),
                    `object` = clazz.studentsXapiGroup(
                        schoolUrl = schoolUrl
                    ).copy(
                        member = studentsInClass.map { it.asXapiAgent(schoolUrl) }
                    )
                )
            )
        )
    }

}