package org.openeel.lib.xapi.roomdb.writequeue

import kotlinx.coroutines.flow.Flow
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.lib.xapi.roomdb.XapiDatabase
import org.openeel.lib.xapi.roomdb.adapters.asEntity
import org.openeel.lib.xapi.roomdb.adapters.asModel
import org.openeel.lib.xapi.remotewritequeue.EnqueueDrainXapiRemoteWriteQueueUseCase
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueue
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueueItem
import org.openeel.libutil.util.time.systemTimeInMillis

class XapiRemoteWriteQueueDbImpl(
    private val xapiDb: XapiDatabase,
    private val account: AuthenticatedUserPrincipalId,
    private val enqueueDrainRemoteWriteQueueUseCase: EnqueueDrainXapiRemoteWriteQueueUseCase,
): XapiRemoteWriteQueue {

    override suspend fun add(items: List<XapiRemoteWriteQueueItem>) {
        xapiDb.getXapiRemoteWriteQueueItemEntityDao().upsert(
            items.map { it.asEntity(account.guid) }
        )
        enqueueDrainRemoteWriteQueueUseCase()
    }

    override suspend fun getPending(limit: Int): List<XapiRemoteWriteQueueItem> {
        return xapiDb.getXapiRemoteWriteQueueItemEntityDao().getPending(
            accountGuid = account.guid,
            limit = limit,
        ).map {
            it.asModel()
        }
    }

    override suspend fun markSent(ids: List<Int>) {
        xapiDb.getXapiRemoteWriteQueueItemEntityDao().updateTimeWritten(
            ids = ids,
            timeWritten = systemTimeInMillis(),
        )
    }

    override suspend fun isPending(
        resource: XapiRemoteWriteQueueItem.Resource,
        methods: List<XapiRemoteWriteQueueItem.Method>,
        itemId: String
    ): Boolean {
        return xapiDb.getXapiRemoteWriteQueueItemEntityDao().isPending(
            accountGuid = account.guid,
            methods = methods,
            resource = resource,
            itemId = itemId,
        )
    }

    override fun queueSizeAsFlow(): Flow<Int> {
        return xapiDb.getXapiRemoteWriteQueueItemEntityDao().pendingCountAsFlow(
            accountGuid = account.guid,
        )
    }

}