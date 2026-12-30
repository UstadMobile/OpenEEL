package org.openeel.datalayer.repository.ext

import org.openeel.lib.dataloadstate.DataLoadParams

/**
 * Temporary: DataLoadParams is being worked on in its own lib.
 */
internal fun DataLoadParams.shouldMakeNetworkRequest() : Boolean{
    return !this.onlyIfCached && requestHeaders.get("cache-control")?.contains("only-if-cached") != true
}
