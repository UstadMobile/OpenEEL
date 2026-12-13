package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.Clazz
import org.openeel.lib.directory.LocalModelDataSource

interface ClassDirectoryResourceLocal: ClassDirectoryResource, LocalModelDataSource<Clazz>
