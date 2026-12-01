package org.openeel.lib.xapi.p2psync.androidnsd

import android.content.Context
import org.openeel.lib.xapi.p2psync.XapiP2pSyncAdapter

class XapiP2pSyncAndroidNsdFactory(
    private val context: Context,
): XapiP2pSyncAdapter.Factory {

    override fun newAdapter(): XapiP2pSyncAdapter {
        return AndroidNsdP2pSyncAdapter(context)
    }

}