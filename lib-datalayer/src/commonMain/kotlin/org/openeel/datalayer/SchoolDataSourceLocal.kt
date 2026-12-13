package org.openeel.datalayer

import org.openeel.datalayer.school.opds.OpdsPublicationDataSourceLocal
import org.openeel.datalayer.school.ReportDataSourceLocal
import org.openeel.datalayer.school.opds.OpdsFeedDataSourceLocal
import org.openeel.lib.xapi.resources.local.XapiResourceLocal

/**
 * Local DataSource implementation (eg based on a database). Local DataSources include putLocal
 * functions which are used to insert data loaded from a trusted upstream server without permission
 * checks (to run an offline-first cache).
 */
interface SchoolDataSourceLocal: SchoolDataSource {

    override val reportDataSource: ReportDataSourceLocal

    override val opdsPublicationDataSource: OpdsPublicationDataSourceLocal

    override val opdsFeedDataSource: OpdsFeedDataSourceLocal

    override val xapiResource: XapiResourceLocal

}