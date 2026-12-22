package org.openeel.lib.directory.keycloak

import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.PersonDirectoryResource

class KeycloakOpenEelDirectory(
    openEelDirectory: OpenEelDirectory,
    override val personDirectoryResource: PersonDirectoryResource,
) : OpenEelDirectory by openEelDirectory
