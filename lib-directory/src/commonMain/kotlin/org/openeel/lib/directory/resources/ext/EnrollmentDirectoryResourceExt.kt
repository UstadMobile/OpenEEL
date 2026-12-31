package org.openeel.lib.directory.resources.ext

import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.ext.firstOrNotFound
import org.openeel.lib.directory.model.Enrollment
import org.openeel.lib.directory.params.GetListCommonParams
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource

suspend fun EnrollmentDirectoryResource.findByGuid(
    loadParams: DataLoadParams,
    guid: String,
): DataLoadState<Enrollment> = list(
    loadParams = loadParams,
    listParams = EnrollmentDirectoryResource.GetListParams(
        common = GetListCommonParams(guid = guid)
    ),
).firstOrNotFound()