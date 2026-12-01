package org.openeel.lib.xapi.p2psync.androidnsd

import android.content.Context
import org.openeel.lib.xapi.p2psync.NodeTracker
import org.openeel.lib.xapi.p2psync.XapiP2pSyncAdapter
import org.openeel.lib.xapi.resources.XapiResource
import kotlin.uuid.Uuid

class AndroidNsdP2pSyncAdapter(
    private val context: Context,
) : XapiP2pSyncAdapter{

    override val adapterId: String = Uuid.random().toString()

    override val nodeTracker: NodeTracker = AndroidNsdNodeTracker(4242, context)

    override suspend fun xapiResourceForNode(nodeId: String): XapiResource {
        TODO("Not yet implemented")
    }

    override fun close() {
        nodeTracker.close()
    }
}