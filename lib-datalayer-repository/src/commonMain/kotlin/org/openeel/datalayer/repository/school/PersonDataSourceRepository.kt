package org.openeel.datalayer.repository.school

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataReadyState
import org.openeel.lib.dataloadstate.ext.combineWithRemote
import org.openeel.datalayer.ext.updateFromRemoteListIfNeeded
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.lib.directory.resources.PersonDirectoryResourceLocal
import org.openeel.lib.directory.model.Person
import org.openeel.datalayer.repository.ext.shouldMakeNetworkRequest
import org.openeel.datalayer.repository.shared.paging.RepositoryPagingSourceFactory
import org.openeel.datalayer.repository.shared.paging.loadAndUpdateLocal2
import org.openeel.datalayer.school.PersonDataSource
import org.openeel.datalayer.school.PersonDataSourceLocal
import org.openeel.datalayer.school.model.Person
import org.openeel.datalayer.school.model.composites.PersonListDetails
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.datalayer.school.writequeue.WriteQueueItem
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.datalayer.shared.RepositoryModelDataSource
import org.openeel.libutil.util.time.systemTimeInMillis

class PersonDataSourceRepository(
    override val local: PersonDirectoryResourceLocal,
    override val remote: PersonDirectoryResource,
    private val validationHelper: ExtendedDataSourceValidationHelper,
    private val remoteWriteQueue: RemoteWriteQueue,
) : PersonDirectoryResource, RepositoryModelDataSource<Person> {

    override fun isReadOnly(): Boolean = false

    override fun listAsFlow(
        loadParams: DataLoadParams,
        params: PersonDirectoryResource.GetListParams,
    ): Flow<DataLoadState<List<Person>>> {
        val remoteParams = params.copy(includeDeleted = true)

        return local.listAsFlow(loadParams, params).combineWithRemote(
            remoteFlow = remote.listAsFlow(loadParams, remoteParams).onEach {
                local.updateFromRemoteListIfNeeded(it, validationHelper)
            }
        )
    }

    override suspend fun list(
        loadParams: DataLoadParams,
        params: PersonDirectoryResource.GetListParams,
    ): DataLoadState<List<Person>> {
        return if(loadParams.shouldMakeNetworkRequest()) {
            val remote = remote.list(loadParams, params)
            if(remote is DataReadyState) {
                local.updateLocal(remote.data)
                validationHelper.updateValidationInfo(remote.metaInfo)
            }

            local.list(loadParams, params).combineWithRemote(remote)
        }else {
            local.list(loadParams, params)
        }
    }

    override suspend fun store(list: List<Person>) {
        local.store(list)
        val timeNow = systemTimeInMillis()
        remoteWriteQueue.add(
            list.map {
                WriteQueueItem(
                    model = WriteQueueItem.Model.PERSON,
                    uid = it.guid,
                    timeQueued = timeNow,
                )
            }
        )
    }
}