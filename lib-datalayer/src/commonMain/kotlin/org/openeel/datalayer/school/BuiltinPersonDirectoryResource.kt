package org.openeel.datalayer.school

import kotlinx.coroutines.flow.Flow
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.datalayer.school.model.composites.PersonListDetails
import org.openeel.datalayer.shared.WritableDataSource
import org.openeel.datalayer.shared.paging.IPagingSourceFactory

interface BuiltinPersonDirectoryResource: PersonDirectoryResource, WritableDataSource<Person> {

    override fun isReadOnly(): Boolean = false

    suspend fun findByUsername(username: String): Person?

    suspend fun findByGuid(loadParams: DataLoadParams, guid: String): DataLoadState<Person>

    fun findByGuidAsFlow(guid: String): Flow<DataLoadState<Person>>

    fun listAsPagingSource(
        loadParams: DataLoadParams,
        params: PersonDirectoryResource.GetListParams,
    ): IPagingSourceFactory<Int, Person>


    fun listDetailsAsPagingSource(
        loadParams: DataLoadParams,
        listParams: PersonDirectoryResource.GetListParams,
    ): IPagingSourceFactory<Int, PersonListDetails>

    companion object {

        const val ENDPOINT_NAME = "person"


    }

}
