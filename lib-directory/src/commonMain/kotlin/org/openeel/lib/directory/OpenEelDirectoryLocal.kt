package org.openeel.lib.directory

import org.openeel.lib.directory.resources.ClassDirectoryResourceLocal
import org.openeel.lib.directory.resources.EnrollmentDirectoryResourceLocal
import org.openeel.lib.directory.resources.InviteResourceLocal
import org.openeel.lib.directory.resources.PersonDirectoryResourceLocal
import org.openeel.lib.directory.resources.PersonPasskeyResourceLocal
import org.openeel.lib.directory.resources.PersonQrCodeBadgeResourceLocal
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource
import org.openeel.lib.directory.resources.SchoolPermissionGrantResourceLocal

interface OpenEelDirectoryLocal : OpenEelDirectory{

    override val personDirectoryResource: PersonDirectoryResourceLocal

    override val classDirectoryResource: ClassDirectoryResourceLocal

    override val enrollmentDirectoryResource: EnrollmentDirectoryResourceLocal

    override val inviteResource: InviteResourceLocal?

    override val personPasskeyResource: PersonPasskeyResourceLocal?

    override val personPasswordResource: PersonPasskeyResourceLocal?

    override val personQrBadgeResource: PersonQrCodeBadgeResourceLocal?

    override val schoolPermissionGrantResource: SchoolPermissionGrantResourceLocal?
}