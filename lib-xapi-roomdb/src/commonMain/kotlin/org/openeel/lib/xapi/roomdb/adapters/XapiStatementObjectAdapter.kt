package org.openeel.lib.xapi.roomdb.adapters

import kotlinx.serialization.json.Json
import org.openeel.lib.xapi.roomdb.entities.XapiStatementEntityObjectTypeEnum
import org.openeel.lib.xapi.model.XapiActivity
import org.openeel.lib.xapi.model.XapiObjectType
import kotlin.time.Instant

val XapiObjectType.entityObjectTypeEnum: XapiStatementEntityObjectTypeEnum
    get() = when(this) {
        XapiObjectType.StatementRef -> XapiStatementEntityObjectTypeEnum.STATEMENT_REF
        XapiObjectType.SubStatement -> XapiStatementEntityObjectTypeEnum.SUBSTATEMENT
        XapiObjectType.Activity -> XapiStatementEntityObjectTypeEnum.ACTIVITY
        XapiObjectType.Agent -> XapiStatementEntityObjectTypeEnum.AGENT
        XapiObjectType.Group -> XapiStatementEntityObjectTypeEnum.GROUP
        else -> {
            throw IllegalArgumentException(
                "Statement cannot be an object type for a statement itself, can only be substatement"
            )
        }
    }



fun List<XapiActivity>.toEntities(
    uidNumberMapper: (String) -> Long,
    json: Json,
    lastModified: Instant,
) : List<XapiActivityEntities> {
    return mapNotNull { contextActivityObj ->
        contextActivityObj.toEntities(
            uidNumberMapper = uidNumberMapper,
            json = json,
            lastModified = lastModified,
        )
    }
}