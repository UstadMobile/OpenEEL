package org.openeel.datalayer.repository

import kotlinx.serialization.json.Json
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.repository.opds.OpdsFeedDataSourceRepository
import org.openeel.datalayer.repository.opds.OpdsPublicationDataSourceRepository
import org.openeel.datalayer.repository.school.xapi.XapiResourceRepository
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.datalayer.school.ReportDataSource
import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueue
import org.openeel.lib.xapi.resources.XapiResource

class SchoolDataSourceRepository(
    val local: SchoolDataSourceLocal,
    val remote: SchoolDataSource,
    private val xapiRemoteWriteQueue: XapiRemoteWriteQueue,
    private val json: Json,
) : SchoolDataSource {

    override val reportDataSource: ReportDataSource by lazy {
        local.reportDataSource
    }

    override val indicatorDataSource: IndicatorDataSource by lazy {
        local.indicatorDataSource
    }


    override val opdsPublicationDataSource: OpdsPublicationDataSource by lazy {
        OpdsPublicationDataSourceRepository(
            local = local.opdsPublicationDataSource,
            remote = remote.opdsPublicationDataSource,
        )
    }

    override val opdsFeedDataSource: OpdsFeedDataSourceRepository by lazy {
        OpdsFeedDataSourceRepository(
            local = local.opdsFeedDataSource,
            remote = remote.opdsFeedDataSource,
        )
    }

    override val xapiResource: XapiResource by lazy {
        XapiResourceRepository(
            local = local.xapiResource,
            remote = remote.xapiResource,
            remoteWriteQueue = xapiRemoteWriteQueue,
            json = json,
        )
    }
}