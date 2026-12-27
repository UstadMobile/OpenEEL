package org.openeel.datalayer

import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.datalayer.school.opds.OpdsFeedDataSource
import org.openeel.lib.xapi.resources.XapiResource

/**
 * DataSource for data which is specific to a given School and authenticated user (see
 * ARCHITECTURE.md for more info).
 *
 * The DataSource requires a user guid and (for a network client) an authorization token.
 */
interface SchoolDataSource {

    val opdsPublicationDataSource: OpdsPublicationDataSource

    val opdsFeedDataSource: OpdsFeedDataSource

    val xapiResource: XapiResource

}