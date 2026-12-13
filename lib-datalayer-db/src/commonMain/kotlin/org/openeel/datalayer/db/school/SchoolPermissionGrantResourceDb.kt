package org.openeel.datalayer.db.school

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataReadyState
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.school.adapters.toEntity
import org.openeel.datalayer.db.school.adapters.toModel
import org.openeel.datalayer.db.school.auth.GetAuthenticatedPersonUseCase
import org.openeel.datalayer.db.school.daos.SchoolPermissionGrantDao
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource
import org.openeel.lib.directory.resources.SchoolPermissionGrantResourceLocal
import org.openeel.datalayer.school.ext.assertPersonHasRole
import org.openeel.lib.directory.model.PersonRoleEnum
import org.openeel.lib.directory.model.SchoolPermissionGrant
import org.openeel.lib.directory.paging.IPagingSourceFactory
import org.openeel.datalayer.shared.paging.map

class SchoolPermissionGrantResourceDb(
    private val schoolPermissionGrantDao: SchoolPermissionGrantDao,
    private val uidNumberMapper: UidNumberMapper,
    private val authenticatedUser: AuthenticatedUserPrincipalId,
    private val getAuthenticatedPersonUseCase: GetAuthenticatedPersonUseCase,
) : SchoolPermissionGrantResourceLocal {

    override suspend fun store(list: List<SchoolPermissionGrant>) {
        getAuthenticatedPersonUseCase().assertPersonHasRole(PersonRoleEnum.SYSTEM_ADMINISTRATOR)
        schoolPermissionGrantDao.upsert(list.map { it.toEntity(uidNumberMapper) })
    }

    override fun findByGuidAsFlow(guid: String): Flow<DataLoadState<SchoolPermissionGrant>> {
        val uidNum = uidNumberMapper(guid)
        return schoolPermissionGrantDao.findByUidNumAsFlow(uidNum).map { entity ->
            DataLoadState.readyOrNotFoundIfNull(entity?.toModel())
        }
    }

    override suspend fun findByGuid(
        params: DataLoadParams,
        guid: String
    ): DataLoadState<SchoolPermissionGrant> {
        val uidNum = uidNumberMapper(guid)
        return DataLoadState.readyOrNotFoundIfNull(
            data = schoolPermissionGrantDao.findByUidNum(uidNum)?.toModel()
        )
    }

    override fun listAsPagingSource(
        loadParams: DataLoadParams,
        params: SchoolPermissionGrantResource.GetListParams,
    ): IPagingSourceFactory<Int, SchoolPermissionGrant> = IPagingSourceFactory {
        schoolPermissionGrantDao.listAsPagingSource(
            uidNum = params.common.guid?.let { uidNumberMapper(it) } ?: 0
        ).map {
            it.toModel()
        }
    }

    override suspend fun list(
        loadParams: DataLoadParams,
        params: SchoolPermissionGrantResource.GetListParams
    ): DataLoadState<List<SchoolPermissionGrant>> {
        return DataReadyState(
            data = schoolPermissionGrantDao.list(
                authenticatedPersonUidNum = uidNumberMapper(authenticatedUser.guid),
                uidNum = params.common.guid?.let { uidNumberMapper(it) } ?: 0
            ).map { it.toModel() }
        )
    }

    override suspend fun updateLocal(
        list: List<SchoolPermissionGrant>,
        forceOverwrite: Boolean
    ) {
        schoolPermissionGrantDao.upsert(
            entities = list.filter {
                forceOverwrite || schoolPermissionGrantDao.getLastModifiedByUidNum(
                    uidNumberMapper(it.uid)
                ).let { it ?: 0 } < it.lastModified.toEpochMilliseconds()
            }.map { it.toEntity(uidNumberMapper) }
        )
    }

    override suspend fun findByUidList(uids: List<String>): List<SchoolPermissionGrant> {
        return schoolPermissionGrantDao.findByUidNums(
            uids.map(uidNumberMapper::invoke)
        ).map {
            it.toModel()
        }
    }
}
