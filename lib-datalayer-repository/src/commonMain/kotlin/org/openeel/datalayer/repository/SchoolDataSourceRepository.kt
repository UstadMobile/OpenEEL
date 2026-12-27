package org.openeel.datalayer.repository

import kotlinx.serialization.json.Json
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueue

class SchoolDataSourceRepository(
    val local: SchoolDataSourceLocal,
    val remote: SchoolDataSource,
    private val xapiRemoteWriteQueue: XapiRemoteWriteQueue,
    private val json: Json,
) : SchoolDataSource {


}