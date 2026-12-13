package org.openeel.lib.directory.resources.ext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.ext.firstOrNotFound
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.resources.PersonDirectoryResource

suspend fun PersonDirectoryResource.findByGuid(
    loadParams: DataLoadParams,
    guid: String,
): DataLoadState<Person> = list(
    loadParams = loadParams,
    params = PersonDirectoryResource.GetListParams(filterByPersonGuid = guid),
).firstOrNotFound()

fun PersonDirectoryResource.findByGuidAsFlow(
    guid: String,
    loadParams: DataLoadParams = DataLoadParams(),
): Flow<DataLoadState<Person>> = listAsFlow(
    loadParams = loadParams,
    params = PersonDirectoryResource.GetListParams(filterByPersonGuid = guid),
).map { it.firstOrNotFound() }

suspend fun PersonDirectoryResource.findByUsername(
    loadParams: DataLoadParams,
    username: String,
): DataLoadState<Person> = list(
    loadParams = loadParams,
    params = PersonDirectoryResource.GetListParams(filterByUsername = username),
).firstOrNotFound()