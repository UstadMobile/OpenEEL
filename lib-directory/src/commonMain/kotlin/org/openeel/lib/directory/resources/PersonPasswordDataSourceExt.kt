package org.openeel.lib.directory.resources

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.ext.firstOrNotFound
import org.openeel.lib.directory.model.PersonPassword
import org.openeel.lib.directory.params.GetListCommonParams

fun PersonPasswordDataSource.findByPersonGuidAsFlow(
    guid: String
): Flow<DataLoadState<PersonPassword>> {
    return listAllAsFlow(
        listParams = PersonPasswordDataSource.GetListParams(
            common = GetListCommonParams(guid = guid)
        )
    ).map {
        it.firstOrNotFound()
    }
}
