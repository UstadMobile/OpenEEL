package org.openeel.datalayer

import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.lib.directory.resources.ClassDataSource
import org.openeel.lib.directory.resources.EnrollmentDataSource
import org.openeel.datalayer.school.ReportDataSource
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.lib.directory.resources.InviteDataSource
import org.openeel.lib.directory.resources.PersonPasskeyDataSource
import org.openeel.lib.directory.resources.PersonPasswordDataSource
import org.openeel.lib.directory.resources.PersonQrBadgeDataSource
import org.openeel.datalayer.school.SchoolPermissionGrantDataSource
import org.openeel.datalayer.school.opds.OpdsFeedDataSource
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.directory.resources.PersonDirectoryResource

/**
 * DataSource for data which is specific to a given School and authenticated user (see
 * ARCHITECTURE.md for more info).
 *
 * The DataSource requires a user guid and (for a network client) an authorization token.
 */
interface SchoolDataSource {

    val schoolPermissionGrantDataSource: SchoolPermissionGrantDataSource

    val personDataSource: PersonDirectoryResource

    val personPasskeyDataSource: PersonPasskeyDataSource

    val personPasswordDataSource: PersonPasswordDataSource

    val personQrBadgeDataSource: PersonQrBadgeDataSource

    val reportDataSource: ReportDataSource

    val indicatorDataSource: IndicatorDataSource

    val classDataSource: ClassDataSource

    val enrollmentDataSource: EnrollmentDataSource

    val inviteDataSource: InviteDataSource

    val opdsPublicationDataSource: OpdsPublicationDataSource

    val opdsFeedDataSource: OpdsFeedDataSource

    val xapiResource: XapiResource

}