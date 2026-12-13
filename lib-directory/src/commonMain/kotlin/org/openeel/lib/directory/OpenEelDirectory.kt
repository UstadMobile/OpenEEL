package org.openeel.lib.directory

import org.openeel.lib.directory.resources.ClassDirectoryResource
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.lib.directory.resources.InviteResource
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.lib.directory.resources.PersonPasswordResource
import org.openeel.lib.directory.resources.PersonQrBadgeResource
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource

/**
 * Base interface for lib-directory
 */
interface OpenEelDirectory {

    val personDirectoryResource: PersonDirectoryResource

    val classDirectoryResource: ClassDirectoryResource

    val enrollmentDirectoryResource: EnrollmentDirectoryResource

    val inviteResource: InviteResource?

    val personPasskeyResource: PersonPasskeyResource?

    val personPasswordResource: PersonPasswordResource?

    val personQrBadgeResource: PersonQrBadgeResource?

    val schoolPermissionGrantResource: SchoolPermissionGrantResource?

}