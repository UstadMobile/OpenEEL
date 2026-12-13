package org.openeel.datalayer.shared.paging

import androidx.paging.PagingSource
import org.openeel.lib.directory.paging.IPagingSourceFactory

class EmptyPagingSourceFactory<Key: Any, Value: Any>(): IPagingSourceFactory<Key, Value> {

    override fun invoke(): PagingSource<Key, Value> {
        return EmptyPagingSource()
    }
}