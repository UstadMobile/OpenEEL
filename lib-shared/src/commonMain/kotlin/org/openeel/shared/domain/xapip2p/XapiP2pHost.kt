package org.openeel.shared.domain.xapip2p

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.openeel.lib.xapi.p2psync.XapiP2pSyncAdapter

class XapiP2pHost(
    private val factory: XapiP2pSyncAdapter.Factory,
) {

    internal val enabledFlow = MutableStateFlow(false)

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    init {
        scope.launch {
            enabledFlow.collectLatest { enabled ->
                if(enabled) {
                    factory.newAdapter().use {
                        awaitCancellation()
                    }
                }
            }
        }
    }

}