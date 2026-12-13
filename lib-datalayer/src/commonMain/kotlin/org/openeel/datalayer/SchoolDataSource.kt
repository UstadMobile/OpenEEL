package org.openeel.datalayer

import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.lib.directory.resources.ClassDirectoryResource
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.datalayer.school.ReportDataSource
import org.openeel.datalayer.school.IndicatorDataSource
import org.openeel.lib.directory.resources.InviteResource
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.lib.directory.resources.PersonPasswordResource
import org.openeel.lib.directory.resources.PersonQrBadgeResource
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource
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

    val schoolPermissionGrantResource: SchoolPermissionGrantResource

    val personDataSource: PersonDirectoryResource

    val personPasskeyResource: PersonPasskeyResource

    val personPasswordResource: PersonPasswordResource

    val personQrBadgeResource: PersonQrBadgeResource

    val reportDataSource: ReportDataSource

    val indicatorDataSource: IndicatorDataSource

    val classDirectoryResource: ClassDirectoryResource

    val enrollmentDirectoryResource: EnrollmentDirectoryResource

    val inviteResource: InviteResource

    val opdsPublicationDataSource: OpdsPublicationDataSource

    val opdsFeedDataSource: OpdsFeedDataSource

    val xapiResource: XapiResource

}