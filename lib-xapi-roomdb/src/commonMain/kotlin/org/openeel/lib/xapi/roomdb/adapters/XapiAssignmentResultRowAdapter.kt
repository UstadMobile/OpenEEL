package org.openeel.lib.xapi.roomdb.adapters

import org.openeel.lib.xapi.roomdb.composites.XapiAssignmentResultRow
import org.openeel.lib.xapi.composites.XapiAssignmentTaskProgress

fun XapiAssignmentResultRow.toXapiAssignmentResult(
    activityId: String,
): XapiAssignmentTaskProgress {
    return XapiAssignmentTaskProgress(
        activityId = activityId,
        completed = verbCompleted ?: resultCompleted,
        successful = successful,
        scoreScaled = scoreScaled,
        progress = progress,
    )
}