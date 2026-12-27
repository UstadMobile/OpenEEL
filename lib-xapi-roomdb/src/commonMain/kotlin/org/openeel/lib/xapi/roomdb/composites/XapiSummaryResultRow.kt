package org.openeel.lib.xapi.roomdb.composites

import androidx.room.Embedded
import org.openeel.lib.xapi.roomdb.entities.XapiActorEntity


data class XapiSummaryResultRow(
    val activityUid: Long,
    val activityId: String,
    @Embedded
    val actorEntity: XapiActorEntity,
    val title: String?,
    val numCompleted: Int,
    val numTotal: Int,
    val deadlineStr: String?,
    val averageScoreScaled: Float? = null,
)
