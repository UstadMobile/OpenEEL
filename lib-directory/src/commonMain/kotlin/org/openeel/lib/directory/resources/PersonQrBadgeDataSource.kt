package org.openeel.lib.directory.resources

import io.ktor.http.Parameters
import io.ktor.http.Url
import kotlinx.coroutines.flow.Flow
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.directory.model.PersonQrBadge
import org.openeel.lib.directory.WritableDataSource
import org.openeel.lib.directory.params.GetListCommonParams

interface PersonQrBadgeDataSource : WritableDataSource<PersonQrBadge> {

    data class GetListParams(
        val common: GetListCommonParams = GetListCommonParams(),
        val qrCodeUrl: Url? = null,
    ) {
        companion object {
            fun fromParams(params: Parameters): GetListParams {
                return GetListParams(
                    common = GetListCommonParams.fromParams(params),
                    qrCodeUrl = params[PARAM_QRCODE_URL]?.let { Url(it) },
                )
            }
        }
    }

    suspend fun listAll(
        loadParams: DataLoadParams,
        listParams: GetListParams = GetListParams(),
    ): DataLoadState<List<PersonQrBadge>>

    fun listAllAsFlow(
        loadParams: DataLoadParams = DataLoadParams(),
        listParams: GetListParams = GetListParams(),
    ): Flow<DataLoadState<List<PersonQrBadge>>>

    fun findByGuidAsFlow(
        loadParams: DataLoadParams,
        guid: String
    ): Flow<DataLoadState<PersonQrBadge>>


    companion object {

        const val ENDPOINT_NAME = "personqrbadge"

        const val PARAM_QRCODE_URL = "qrCodeUrl"

    }
}