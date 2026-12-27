package org.openeel.lib.xapi.roomdb

import androidx.room.Transactor
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.http.quote
import io.ktor.http.toHttpDate
import io.ktor.util.sha1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import org.openeel.lib.dataloadstate.DataLoadMetaInfo
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataReadyState
import org.openeel.lib.dataloadstate.NoDataLoadedState
import org.openeel.lib.dataloadstate.ext.hasIfNotModifiedHeaders
import org.openeel.lib.dataloadstate.ext.isStillValid
import org.openeel.lib.dataloadstate.ext.requestEtagAndLastModified
import org.openeel.lib.xapi.exceptions.XapiException
import org.openeel.lib.xapi.ext.isJson
import org.openeel.lib.xapi.ext.mergeJsonDoc
import org.openeel.lib.xapi.ext.requireIfi
import org.openeel.lib.xapi.model.XapiDocument
import org.openeel.lib.xapi.resources.XapiAgentProfileResource
import org.openeel.lib.xapi.resources.local.XapiAgentProfileResourceLocal
import org.openeel.lib.xapi.roomdb.adapters.toXapiAgentProfileDocumentEntity
import org.openeel.lib.xapi.roomdb.entities.XapiAgentProfileDocumentShaEntity
import kotlin.uuid.Uuid

class XapiAgentProfileResourceDb(
    private val xapiDb: XapiDatabase,
    private val json: Json,
) : XapiAgentProfileResourceLocal {

    override suspend fun updateLocal(
        params: XapiAgentProfileResource.SingleDocumentParams,
        document: XapiDocument
    ) {
        xapiDb.useWriterConnection { con ->
            con.withTransaction(Transactor.SQLiteTransactionType.IMMEDIATE) {
                val existing = xapiDb.getAgentProfileDocumentDao().findByAgentIfiAndProfileId(
                    agentIfi = params.agent.requireIfi(),
                    profileId = params.profileId,
                )
                val entity = document.toXapiAgentProfileDocumentEntity(
                    params = params,
                    id = existing?.document?.id,
                )

                xapiDb.getAgentProfileDocumentDao().upsert(entity)
                xapiDb.getAgentProfileDocumentShaDao().upsert(
                    XapiAgentProfileDocumentShaEntity(
                        docId = entity.id,
                        sha1digest = sha1(entity.contents).toHexString(),
                    )
                )
            }
        }
    }

    override suspend fun getMultipleDocuments(
        params: XapiAgentProfileResource.MultiDocParams,
        dataLoadParams: DataLoadParams
    ): DataLoadState<List<String>> {
        val profileIds = xapiDb.getAgentProfileDocumentDao().getProfileIds(
            agentIfi = params.agent.requireIfi(),
            since = params.since?.let { InstantAsTimestampString(it) },
        )
        return DataReadyState(profileIds)
    }

    override suspend fun get(
        params: XapiAgentProfileResource.SingleDocumentParams,
        dataLoadParams: DataLoadParams
    ): DataLoadState<XapiDocument> {
        return xapiDb.useReaderConnection { con ->
            con.withTransaction(Transactor.SQLiteTransactionType.DEFERRED) {
                val etagAndLastModifiedInDb = xapiDb.takeIf {
                    dataLoadParams.requestHeaders.hasIfNotModifiedHeaders()
                }?.getAgentProfileDocumentDao()
                    ?.findETagAndLastModifiedByAgentIfiAndProfileId(
                        agentIfi = params.agent.requireIfi(),
                        profileId = params.profileId
                    )?.toModel()

                if (etagAndLastModifiedInDb != null &&
                    dataLoadParams.requestHeaders.requestEtagAndLastModified().isStillValid(
                        other = etagAndLastModifiedInDb
                    )
                ) {
                    return@withTransaction NoDataLoadedState.notModified()
                }

                val entity = xapiDb.getAgentProfileDocumentDao().findByAgentIfiAndProfileId(
                    agentIfi = params.agent.requireIfi(),
                    profileId = params.profileId,
                )

                if (entity != null) {
                    DataReadyState(
                        data = entity.document,
                        metaInfo = DataLoadMetaInfo(
                            lastModified = entity.document.updated.timestamp,
                            headers = headersOf(
                                HttpHeaders.LastModified to listOf(entity.document.updated.toHttpDate()),
                                HttpHeaders.ETag to listOf(entity.sha1.quote())
                            )
                        )
                    )
                } else {
                    NoDataLoadedState.notFound()
                }
            }
        }
    }

    override fun getAsFlow(
        params: XapiAgentProfileResource.SingleDocumentParams,
        dataLoadParams: DataLoadParams
    ): Flow<DataLoadState<XapiDocument>> {
        return xapiDb.invalidationTracker.createFlow(
            "agent_profile_document", emitInitialState = true
        ).map {
            get(params, dataLoadParams)
        }
    }

    override suspend fun post(
        params: XapiAgentProfileResource.SingleDocumentParams,
        document: XapiDocument
    ) {
        xapiDb.useWriterConnection { con ->
            con.withTransaction(Transactor.SQLiteTransactionType.IMMEDIATE) {
                if (!document.isJson())
                    throw XapiException(400, "Cannot post non-JSON document")

                val existing = xapiDb.getAgentProfileDocumentDao().findByAgentIfiAndProfileId(
                    agentIfi = params.agent.requireIfi(),
                    profileId = params.profileId,
                )
                val existingDoc = existing?.document

                if (existingDoc?.isJson() == false)
                    throw XapiException(400, "Cannot post when there is an existing non-JSON document")

                val entity = (existingDoc?.mergeJsonDoc(document, json) ?: document)
                    .toXapiAgentProfileDocumentEntity(
                        params = params,
                        id = existingDoc?.id ?: Uuid.random().toString()
                    )

                xapiDb.getAgentProfileDocumentDao().upsert(entity)
                xapiDb.getAgentProfileDocumentShaDao().upsert(
                    XapiAgentProfileDocumentShaEntity(
                        docId = entity.id,
                        sha1digest = sha1(entity.contents).toHexString(),
                    )
                )
            }
        }
    }

    override suspend fun put(
        params: XapiAgentProfileResource.SingleDocumentParams,
        document: XapiDocument
    ) {
        xapiDb.useWriterConnection { con ->
            con.withTransaction(Transactor.SQLiteTransactionType.IMMEDIATE) {
                val existing = xapiDb.getAgentProfileDocumentDao().findByAgentIfiAndProfileId(
                    agentIfi = params.agent.requireIfi(),
                    profileId = params.profileId,
                )
                val entity = document.toXapiAgentProfileDocumentEntity(
                    params = params,
                    id = existing?.document?.id,
                )
                xapiDb.getAgentProfileDocumentDao().upsert(entity)
                xapiDb.getAgentProfileDocumentShaDao().upsert(
                    XapiAgentProfileDocumentShaEntity(
                        docId = entity.id,
                        sha1digest = sha1(entity.contents).toHexString(),
                    )
                )
            }
        }
    }

    override suspend fun delete(params: XapiAgentProfileResource.SingleDocumentParams) {
        xapiDb.useWriterConnection { con ->
            con.withTransaction(Transactor.SQLiteTransactionType.IMMEDIATE) {
                val existing = xapiDb.getAgentProfileDocumentDao().findByAgentIfiAndProfileId(
                    agentIfi = params.agent.requireIfi(),
                    profileId = params.profileId,
                )
                existing?.document?.id?.let {
                    xapiDb.getAgentProfileDocumentShaDao().deleteByDocId(it)
                }
                xapiDb.getAgentProfileDocumentDao().deleteByAgentIfiAndProfileId(
                    agentIfi = params.agent.requireIfi(),
                    profileId = params.profileId,
                )
            }
        }
    }
}
