package org.openeel.datalayer.school.opds.crawlpublications

import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.openeel.datalayer.school.opds.OpdsFeedDataSource
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.dataloadstate.DataLoadState
import org.openeel.lib.dataloadstate.DataReadyState
import org.openeel.lib.dataloadstate.ext.isPermanentError
import org.openeel.lib.dataloadstate.throwable.JobNotCompleteException
import org.openeel.lib.dataloadstate.throwable.isPermanentHttpError
import org.openeel.lib.opds.model.OpdsFeed
import org.openeel.lib.opds.model.ext.allNavigationLinks
import org.openeel.libutil.ext.resolve
import kotlin.time.Clock

/**
 * Crawls a [org.openeel.lib.opds.model.Publication]'s collections. This uses a producer / consumer
 * Channel fan-out as per:
 * https://kotlinlang.org/docs/channels.html#fan-out
 *
 * The producer consumes a flow of all queued jobs : in one transaction the status of each queued
 * job item will be changed to running and it will be sent from the producer function to the
 * fanned-out processors.
 *
 * The processor picks a job, loads the feed (e.g. such that it is cached), and then adds new jobs
 * for links found.
 *
 * Each URL found will be crawled once and only once (even if linked to via different paths).
 */
class CrawlPublicationCollectionsUseCase(
    private val queue: CrawlPublicationQueue,
    private val opdsFeedDataSource: OpdsFeedDataSource,
) {

    /**
     * Interface that can be provided to be invoked on each [OpdsFeed] visited e.g. to download
     * icons, validate content, etc.
     */
    fun interface OpdsFeedVisitor {

        /**
         * @param feed The [OpdsFeed] visited
         */
        suspend fun onVisit(feed: DataLoadState<OpdsFeed>)

    }

    //Could search db based on job id or such . Produce itself is asynchronous
    @OptIn(ExperimentalCoroutinesApi::class)
    fun CoroutineScope.produceJobs(
        jobId: Int
    ) = produce {
        //collect a flow from the database that has all pending jobs.
        queue.queuedItemsFlow(jobId).collect { jobsToStart ->
            queue.updateStatus(
                jobsToStart.map { it.itemId },
                CrawlPublicationQueueItemStatusEnum.RUNNING
            )

            jobsToStart.forEach {
                send(it.copy(status = CrawlPublicationQueueItemStatusEnum.RUNNING))
            }
        }

    }

    fun CoroutineScope.launchProcessor(
        processorId: Int,
        channel: ReceiveChannel<CrawlPublicationQueueItem>,
        visitor: OpdsFeedVisitor?,
    ) = launch {
        for(item in channel) {
            Napier.d(tag = LOGTAG) {
                "#${item.jobId}-${item.itemId} Processor #$processorId start ${item.itemUrl}"
            }

            val feedLoadState = opdsFeedDataSource.getByUrl(
                url = item.itemUrl,
                params = DataLoadParams()
            )

            val status = if(feedLoadState is DataReadyState) {
                if (item.depth < MAX_DEPTH) {
                    queue.insertItemsIfNotInJob(
                        items = feedLoadState.data.allNavigationLinks().also {
                            Napier.d(tag = LOGTAG) { "#${item.jobId}-${item.itemId} Found ${it.size} feeds" }
                        }.map { link ->
                            CrawlPublicationQueueItem(
                                jobId = item.jobId,
                                itemUrl = item.itemUrl.resolve(link.href),
                                depth = item.depth + 1,
                            )
                        }
                    )
                }else {
                    Napier.d(tag = LOGTAG) {
                        "#${item.jobId}-${item.itemId} : not adding other feeds - " +
                                "max depth ($MAX_DEPTH) reached"
                    }
                }

                try {
                    visitor?.onVisit(feedLoadState)
                    CrawlPublicationQueueItemStatusEnum.DONE
                }catch(e: Throwable) {
                    if(e is CancellationException)
                        throw e

                    CrawlPublicationQueueItemStatusEnum.RETRY.takeIf {
                        e.isPermanentHttpError() != true
                    } ?: CrawlPublicationQueueItemStatusEnum.FAILED
                }
            }else {
                CrawlPublicationQueueItemStatusEnum.RETRY.takeIf {
                    !feedLoadState.isPermanentError()
                } ?: CrawlPublicationQueueItemStatusEnum.FAILED
            }

            queue.updateStatus(
                itemIds = listOf(item.itemId), status
            )

            Napier.d(tag = LOGTAG) { "#${item.jobId}-${item.itemId} Finished ${item.itemUrl}" }
        }

        Napier.d(tag = LOGTAG, message = "Processor $processorId done")
    }

    suspend operator fun invoke(
        jobId: Int,
        visitor: OpdsFeedVisitor? = null,
    ) {
        val startTime = Clock.System.now()
        queue.updateStatusByStatus(
            jobId = jobId,
            statuses = listOf(
                CrawlPublicationQueueItemStatusEnum.RETRY, CrawlPublicationQueueItemStatusEnum.RUNNING
            ),
            newStatus = CrawlPublicationQueueItemStatusEnum.QUEUED,
        )

        coroutineScope {
            Napier.d(tag = LOGTAG) { "#$jobId - start job"}
            val producer = produceJobs(jobId)
            repeat(NUM_PROCESSORS) {
                launchProcessor(it, producer, visitor)
            }

            Napier.d(tag = LOGTAG) { "#$jobId - waiting for job items to finish"}
            queue.countByStatusAsFlow(
                jobId = jobId,
                statuses = listOf(
                    CrawlPublicationQueueItemStatusEnum.QUEUED,
                    CrawlPublicationQueueItemStatusEnum.RUNNING,
                )
            ).first { it == 0 }
            Napier.d(tag = LOGTAG) {
                "#$jobId - no remaining queued or running items, cancelling producer"
            }
            producer.cancel()

            if(
                queue.countByStatus(
                    jobId = jobId,
                    statuses = CrawlPublicationQueueItemStatusEnum.NON_FINAL_OR_FAILED_STATUSES,
                ) > 0
            ) {
                Napier.w(
                    tag = LOGTAG,
                    message = "CrawlPublicationCollectionsUseCase $jobId has failed or requires retry"
                )

                throw JobNotCompleteException(
                    message = "CrawlPublicationCollectionsUseCase $jobId has pending items", cause = null,
                    canRetry = queue.countByStatus(
                        jobId = jobId, CrawlPublicationQueueItemStatusEnum.CAN_RETRY_IN_NEXT_RUN_STATUSES
                    ) > 0
                )
            }
        }

        Napier.d(tag = LOGTAG) { "#$jobId - DONE: Duration=${Clock.System.now() - startTime}"}
    }

    companion object {

        const val LOGTAG = "CrawlPublicationCollection"

        const val NUM_PROCESSORS = 10

        const val MAX_DEPTH = 5

    }

}