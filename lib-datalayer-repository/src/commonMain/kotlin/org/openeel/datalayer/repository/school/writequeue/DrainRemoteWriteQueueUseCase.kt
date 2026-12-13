package org.openeel.datalayer.repository.school.writequeue

import org.openeel.datalayer.repository.OpenEelDirectoryRepository
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.datalayer.school.writequeue.WriteQueueItem
import org.openeel.datalayer.shared.RepositoryModelDataSource
import org.openeel.lib.directory.OpenEelDirectory


class DrainRemoteWriteQueueUseCase(
    private val remoteWriteQueue: RemoteWriteQueue,
    private val openEelDirectory: OpenEelDirectory,
) {

    private suspend fun <T: Any> RepositoryModelDataSource<T>.sendToRemote(
        writeQueueItems: List<WriteQueueItem>
    ) {
        val data = local.findByUidList(writeQueueItems.map { it.uid })
        remote.store(data)
        remoteWriteQueue.markSent(writeQueueItems.map { it.queueItemId } )
    }

    suspend operator fun invoke() {
        val repository = openEelDirectory as OpenEelDirectoryRepository
        do {
            val pending = remoteWriteQueue.getPending(100)
            if(pending.isEmpty())
                break

            pending.forEach { item ->
                when(item.model) {
                    WriteQueueItem.Model.PERSON -> {
                        repository.personDirectoryResource.sendToRemote(listOf(item))
                    }

                    WriteQueueItem.Model.CLASS -> {
                        repository.classDirectoryResource.sendToRemote(listOf(item))
                    }

                    WriteQueueItem.Model.ENROLLMENT -> {
                        repository.enrollmentDirectoryResource.sendToRemote(listOf(item))
                    }

                    WriteQueueItem.Model.PERSON_PASSWORD -> {
                        requireNotNull(repository.personPasswordResource).sendToRemote(listOf(item))
                    }

                    WriteQueueItem.Model.PERSON_QRBADGE -> {
                        requireNotNull(repository.personQrBadgeResource).sendToRemote(listOf(item))
                    }

                    WriteQueueItem.Model.SCHOOL_PERMISSION_GRANT -> {
                        requireNotNull(repository.schoolPermissionGrantResource).sendToRemote(listOf(item))
                    }

                    WriteQueueItem.Model.INVITE -> {
                        requireNotNull(repository.inviteResource).sendToRemote(listOf(item))
                    }

                }

            }
        } while(true)
    }

}