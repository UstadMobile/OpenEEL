package org.openeel.datalayer

import org.openeel.datalayer.school.opds.OpdsPublicationDataSourceLocal
import org.openeel.lib.directory.resources.ClassDirectoryResourceLocal
import org.openeel.lib.directory.resources.EnrollmentDirectoryResourceLocal
import org.openeel.lib.directory.resources.InviteResourceLocal
import org.openeel.lib.directory.resources.PersonDirectoryResourceLocal
import org.openeel.lib.directory.resources.PersonPasskeyResourceLocal
import org.openeel.lib.directory.resources.PersonPasswordResourceLocal
import org.openeel.lib.directory.resources.PersonQrCodeBadgeResourceLocal
import org.openeel.datalayer.school.ReportDataSourceLocal
import org.openeel.lib.directory.resources.SchoolPermissionGrantResourceLocal
import org.openeel.datalayer.school.opds.OpdsFeedDataSourceLocal
import org.openeel.lib.xapi.resources.local.XapiResourceLocal

/**
 * Local DataSource implementation (eg based on a database). Local DataSources include putLocal
 * functions which are used to insert data loaded from a trusted upstream server without permission
 * checks (to run an offline-first cache).
 */
interface SchoolDataSourceLocal: SchoolDataSource {

    override val schoolPermissionGrantResource: SchoolPermissionGrantResourceLocal

    override val personDataSource: PersonDirectoryResourceLocal

    override val personPasskeyResource: PersonPasskeyResourceLocal

    override val personPasswordResource: PersonPasswordResourceLocal

    override val reportDataSource: ReportDataSourceLocal

    override val classDirectoryResource: ClassDirectoryResourceLocal

    override val personQrBadgeResource: PersonQrCodeBadgeResourceLocal

    override val enrollmentDirectoryResource: EnrollmentDirectoryResourceLocal

    override val inviteResource: InviteResourceLocal

    override val opdsPublicationDataSource: OpdsPublicationDataSourceLocal

    override val opdsFeedDataSource: OpdsFeedDataSourceLocal

    override val xapiResource: XapiResourceLocal

}