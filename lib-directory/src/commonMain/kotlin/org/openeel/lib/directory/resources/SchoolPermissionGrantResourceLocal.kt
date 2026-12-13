package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.SchoolPermissionGrant
import org.openeel.lib.directory.LocalModelDataSource

interface SchoolPermissionGrantResourceLocal: SchoolPermissionGrantResource,
    LocalModelDataSource<SchoolPermissionGrant>
