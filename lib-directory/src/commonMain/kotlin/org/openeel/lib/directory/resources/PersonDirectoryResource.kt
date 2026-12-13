package org.openeel.lib.directory.resources

import io.ktor.util.StringValues
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import org.openeel.lib.directory.model.Person
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLayerParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.WritableDataSource
import org.openeel.lib.directory.model.EnrollmentRoleEnum
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.lib.directory.model.PersonStatusEnum

interface PersonDirectoryResource: WritableDataSource<Person> {
    fun isReadOnly(): Boolean

    /**
     * @param filterByPersonGuid load only this person and, when supported, their related persons.
     * @param includeRelated if true, then include all Persons related (as per
     *        Person.relatedPersonUids) to those that match the other criteria.
     */
    data class GetListParams(
        val filterByClazzUid: String? = null,
        val filterByPersonGuid: String? = null,
        val filterByUsername: String? = null,
        val filterByEnrolmentRole: EnrollmentRoleEnum? = null,
        val filterByName: String? = null,
        val filterByPersonRole: PersonRoleEnum? = null,
        val includeRelated: Boolean = false,
        val filterByPersonStatus: PersonStatusEnum? = null,
        val inClassOnDay: LocalDate? = null,
        val since: Instant? = null,
        val sinceIfPermissionsNotChangedSince: Instant? = null,
        val includeDeleted: Boolean? = null,
        val excludeByPersonRole: PersonRoleEnum? = null,
    ) {
        companion object {
            fun fromParams(stringValues: StringValues): GetListParams = GetListParams(
                filterByClazzUid = stringValues[DataLayerParams.FILTER_BY_CLASS_UID],
                filterByPersonGuid = stringValues[DataLayerParams.GUID],
                filterByUsername = stringValues[PersonDirectoryResource.FILTER_BY_USERNAME],
                filterByEnrolmentRole = stringValues[DataLayerParams.FILTER_BY_ENROLLMENT_ROLE]?.let {
                    EnrollmentRoleEnum.fromValue(it)
                },
                filterByName = stringValues[DataLayerParams.FILTER_BY_NAME]
                    ?: stringValues[DataLayerParams.SEARCH_QUERY],
                filterByPersonRole = stringValues[PersonDirectoryResource.FILTER_BY_PERSON_ROLE]?.let {
                    PersonRoleEnum.fromValue(it)
                },
                includeRelated = stringValues[DataLayerParams.INCLUDE_RELATED]?.toBoolean() ?: false,
                filterByPersonStatus = stringValues[DataLayerParams.FILTER_BY_PERSON_STATUS]?.let {
                    PersonStatusEnum.fromValue(it)
                },
                inClassOnDay = stringValues[DataLayerParams.IN_CLASS_ON_DAY]?.let(LocalDate::parse),
                since = stringValues[DataLayerParams.SINCE]?.let(Instant::parse),
                sinceIfPermissionsNotChangedSince = stringValues[
                    DataLayerParams.SINCE_IF_PERMISSIONS_NOT_CHANGED_SINCE
                ]?.let(Instant::parse),
                includeDeleted = stringValues[DataLayerParams.INCLUDE_DELETED]?.toBoolean(),
                excludeByPersonRole = stringValues[PersonDirectoryResource.EXCLUDE_BY_PERSON_ROLE]?.let {
                    PersonRoleEnum.fromValue(it)
                },
            )
        }
    }

    suspend fun list(
        loadParams: DataLoadParams,
        params: GetListParams = GetListParams(),
    ): DataLoadState<List<Person>>

    fun listAsFlow(
        loadParams: DataLoadParams,
        params: GetListParams = GetListParams(),
    ): Flow<DataLoadState<List<Person>>>

    override suspend fun store(
        list: List<Person>
    )

    companion object {
        const val ENDPOINT_NAME = "person"
        const val FILTER_BY_PERSON_ROLE = "filterByPersonRole"
        const val EXCLUDE_BY_PERSON_ROLE = "excludeByPersonRole"
        const val FILTER_BY_USERNAME = "filterByUsername"
    }
}