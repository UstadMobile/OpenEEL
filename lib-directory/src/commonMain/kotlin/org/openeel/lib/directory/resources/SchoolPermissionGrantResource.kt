package org.openeel.lib.directory.resources

import io.ktor.util.StringValues
import kotlinx.coroutines.flow.Flow
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.model.SchoolPermissionGrant
import org.openeel.lib.directory.WritableDataSource
import org.openeel.lib.directory.paging.IPagingSourceFactory
import org.openeel.lib.directory.params.GetListCommonParams

interface SchoolPermissionGrantResource: WritableDataSource<SchoolPermissionGrant> {

    data class GetListParams(
        val common: GetListCommonParams = GetListCommonParams(),
    ) {
        companion object {
            fun fromParams(params: StringValues) : GetListParams {
                return GetListParams(
                    common = GetListCommonParams.fromParams(params)
                )
            }
        }
    }

    fun findByGuidAsFlow(guid: String): Flow<DataLoadState<SchoolPermissionGrant>>

    suspend fun findByGuid(
        params: DataLoadParams,
        guid: String
    ): DataLoadState<SchoolPermissionGrant>

    fun listAsPagingSource(
        loadParams: DataLoadParams,
        params: GetListParams,
    ): IPagingSourceFactory<Int, SchoolPermissionGrant>

    suspend fun list(
        loadParams: DataLoadParams,
        params: GetListParams
    ): DataLoadState<List<SchoolPermissionGrant>>

    override suspend fun store(
        list: List<SchoolPermissionGrant>,
    )


    companion object {

        const val ENDPOINT_NAME = "schoolpermissiongrant"

    }

}
