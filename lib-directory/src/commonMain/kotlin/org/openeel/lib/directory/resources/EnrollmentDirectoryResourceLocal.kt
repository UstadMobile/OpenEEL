package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.Enrollment
import org.openeel.lib.directory.LocalModelDataSource

interface EnrollmentDirectoryResourceLocal: EnrollmentDirectoryResource, LocalModelDataSource<Enrollment>
