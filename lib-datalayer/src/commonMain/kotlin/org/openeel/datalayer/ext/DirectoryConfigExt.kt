package org.openeel.datalayer.ext

import org.openeel.datalayer.respect.model.DirectoryConfig
import org.openeel.datalayer.respect.model.OpenEELDirectoryConfig

fun DirectoryConfig.rpIdOrNull(): String? {
    return (this as? OpenEELDirectoryConfig)?.rpId
}
