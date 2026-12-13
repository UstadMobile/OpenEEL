package org.openeel.lib.directory.resources

import io.ktor.util.StringValues
import kotlinx.coroutines.flow.Flow
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.model.Invite2
import org.openeel.lib.directory.WritableDataSource
import org.openeel.lib.directory.paging.IPagingSourceFactory
import org.openeel.lib.directory.params.GetListCommonParams

interface InviteDataSource : WritableDataSource<Invite2> {

    data class GetListParams(
        val common: GetListCommonParams = GetListCommonParams(),
        val inviteCode:String? = null,
    ) {
        companion object {
            fun fromParams(stringValues: StringValues): GetListParams {
                return GetListParams(
                    common = GetListCommonParams.fromParams(stringValues),
                    inviteCode = stringValues[PARAM_NAME_INVITE_CODE],
                )
            }
        }
    }

    fun listAsPagingSource(
        loadParams: DataLoadParams,
        params: GetListParams,
    ): IPagingSourceFactory<Int, Invite2>


    fun findByUidAsFlow(
        uid: String,
        loadParams: DataLoadParams,
    ): Flow<DataLoadState<Invite2>>

    suspend fun findByGuid(guid: String): DataLoadState<Invite2>

    suspend fun findByCode(code: String): DataLoadState<Invite2>

    override suspend fun store(list: List<Invite2>)

    companion object {
        const val ENDPOINT_NAME = "invite"
        const val PARAM_NAME_INVITE_CODE = "inviteCode"

    }
}
