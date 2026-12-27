package org.openeel.lib.xapi.roomdb.composites

import androidx.room.Embedded
import org.openeel.lib.xapi.roomdb.entities.XapiVerbEntity
import org.openeel.lib.xapi.roomdb.entities.XapiStatementEntity

data class XapiSubstatementAndVerbEntity(
    @Embedded
    val stmtEntity: XapiStatementEntity,
    @Embedded
    val verbEntity: XapiVerbEntity,
)

