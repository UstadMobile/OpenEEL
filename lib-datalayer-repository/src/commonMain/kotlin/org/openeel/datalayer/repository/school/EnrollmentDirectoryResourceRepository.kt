package org.openeel.datalayer.repository.school

import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.Flow
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.ext.asRepoFlow
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.repository.ext.shouldMakeNetworkRequest
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.lib.directory.resources.EnrollmentDirectoryResourceLocal
import org.openeel.lib.directory.model.Enrollment
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.datalayer.school.writequeue.WriteQueueItem
import org.openeel.datalayer.shared.RepositoryModelDataSource
import org.openeel.lib.dataloadstate.ext.copyToValidateOnRemote
import org.openeel.lib.dataloadstate.ext.takeIfShouldUpdateLocal
import org.openeel.libutil.util.time.systemTimeInMillis

class EnrollmentDirectoryResourceRepository(
    override val local: EnrollmentDirectoryResourceLocal,
    override val remote: EnrollmentDirectoryResource,
    private val validationHelper: ExtendedDataSourceValidationHelper,
    private val remoteWriteQueue: RemoteWriteQueue,
) : EnrollmentDirectoryResource, RepositoryModelDataSource<Enrollment> {

    override fun listAsFlow(
        loadParams: DataLoadParams,
        listParams: EnrollmentDirectoryResource.GetListParams
    ): Flow<DataLoadState<List<Enrollment>>> {
        return local.listAsFlow(loadParams, listParams).asRepoFlow(
            dataLoadParams = loadParams,
            remoteFlow = {
                remote.listAsFlow(
                    it,
                    listParams.copy(common = listParams.common.copy(includeDeleted = true))
                )
            },
            onRemoteUpdated = {
                local.updateLocal(it.data)
            }
        )
    }

    override suspend fun list(
        loadParams: DataLoadParams,
        listParams: EnrollmentDirectoryResource.GetListParams
    ): DataLoadState<List<Enrollment>> {
        val localState = local.list(loadParams, listParams)

        remote.takeIf { loadParams.shouldMakeNetworkRequest() }?.list(
            loadParams = loadParams.copyToValidateOnRemote(localState.metaInfo),
            listParams = listParams,
        )?.takeIfShouldUpdateLocal(localState)?.also { remoteUpdate ->
            local.updateLocal(remoteUpdate.data)
            return local.list(loadParams, listParams)
        }

        return localState
    }

    override suspend fun store(list: List<Enrollment>) {
        local.store(list)
        val timeNow = systemTimeInMillis()
        remoteWriteQueue.add(
            list.map {
                WriteQueueItem(
                    model = WriteQueueItem.Model.ENROLLMENT,
                    uid = it.uid,
                    timeQueued = timeNow,
                )
            }
        )
    }

}
