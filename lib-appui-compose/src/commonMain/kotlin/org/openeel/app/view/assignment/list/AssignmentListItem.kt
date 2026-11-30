package org.openeel.app.view.assignment.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ktor.http.Url
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import org.openeel.app.app.OpenEelAsyncImage
import org.openeel.app.components.OpenEelScoreBox
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataLoadingState
import org.openeel.lib.dataloadstate.NoDataLoadedState
import org.openeel.lib.dataloadstate.ext.dataOrNull
import org.openeel.lib.opds.model.Publication
import org.openeel.lib.xapi.model.AssignmentSummary
import org.openeel.libutil.ext.resolve
import org.openeel.shared.generated.resources.Res
import org.openeel.shared.generated.resources.completed_status
import org.openeel.shared.generated.resources.menu
import org.openeel.shared.generated.resources.task
import org.openeel.shared.util.rememberFormattedDateTime

@Composable
fun AssignmentListItem(
    summary: AssignmentSummary,
    onClick: (AssignmentSummary) -> Unit,
    learningUnitInfoFlow: (Url) -> Flow<DataLoadState<Publication>> = { emptyFlow() },
    showCompletedCheck: Boolean = false,
) {
    val formattedDeadline = rememberFormattedDateTime(
        timeInMillis = summary.deadline?.toEpochMilliseconds() ?: 0,
        timeZoneId = TimeZone.currentSystemDefault().id,
    )

    val firstManifestUrl = summary.learningUnitManifestUrls.firstOrNull()

    val manifestFlow = remember(firstManifestUrl) {
        firstManifestUrl?.let { learningUnitInfoFlow(it) } ?:
        flowOf(NoDataLoadedState(NoDataLoadedState.Reason.NOT_FOUND))
    }

    val manifestData by manifestFlow.collectAsState(DataLoadingState())
    val manifest = manifestData.dataOrNull()
    val manifestIconUrl = remember(
        firstManifestUrl, manifest?.metadata?.identifier, manifest?.metadata?.modified,
    ) {
        val iconHref = manifest?.images?.firstOrNull()

        if(firstManifestUrl != null && iconHref != null) {
            firstManifestUrl.resolve(iconHref.href)
        } else {
            null
        }
    }

    ListItem(
        modifier = Modifier.clickable {
            onClick(summary)
        },
        headlineContent = {
            Text(
                text = summary.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                summary.deadline?.also {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(formattedDeadline)
                    }
                }

                summary.assignedActor.name?.also {  assignedToName ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = stringResource(Res.string.menu),
                            modifier = Modifier.size(16.dp),
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(assignedToName)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TaskAlt,
                        contentDescription = stringResource(Res.string.task),
                        modifier = Modifier.size(16.dp),
                    )

                    Spacer(Modifier.width(8.dp))

                    Text("${summary.completedCount}/${summary.totalCount} ${stringResource(Res.string.completed_status)}")
                }
            }
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(48.dp),
                contentAlignment = Alignment.Center
            ) {
                BadgedBox(
                    badge = {
                        if(showCompletedCheck) {
                            Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(Res.string.completed_status),
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                ) {
                    Box(modifier = Modifier.size(36.dp)) {
                        manifestIconUrl?.also { icon ->
                            OpenEelAsyncImage(
                                uri = icon.toString(),
                                contentDescription = "",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
        },
        trailingContent = summary.averageScore?.let { averageScore ->
            {
                OpenEelScoreBox(
                    scoreScaled = averageScore,
                    successful = true,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    )
}