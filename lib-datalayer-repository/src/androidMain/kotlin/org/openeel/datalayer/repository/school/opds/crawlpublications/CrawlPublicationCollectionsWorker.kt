package org.openeel.datalayer.repository.school.opds.crawlpublications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import org.koin.core.component.KoinComponent
import org.openeel.datalayer.worker.getWorkerKoinScope
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationCollectionsUseCase
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationQueue
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationQueueItemStatusEnum
import org.openeel.lib.dataloadstate.throwable.JobNotCompleteException

class CrawlPublicationCollectionsWorker(
    context: Context,
    private val params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    override suspend fun doWork(): Result {
        val workerKoinScope = getWorkerKoinScope()
        val jobId = inputData.getInt(KEY_JOB_ID, -1)
        val logPrefix = "CrawlPublicationCollectionsWorker: job #$jobId "

        return try {
            val crawlPublicationCollectionsUseCase: CrawlPublicationCollectionsUseCase =
                workerKoinScope.get()

            crawlPublicationCollectionsUseCase(
                jobId = jobId,
                visitor = workerKoinScope.getOrNull(),
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch(e: JobNotCompleteException) {
            if(e.canRetry && params.runAttemptCount < MAX_RETRIES) {
                Napier.w(
                    tag = LOGTAG,
                    message = "$logPrefix attempt ${params.runAttemptCount} not complete: requesting retry",
                    throwable = e
                )
                Result.retry()
            }else {
                Napier.w(
                    tag = LOGTAG,
                    message = "$logPrefix attempt ${params.runAttemptCount} not completed; permanently failed",
                    throwable = e
                )
                workerKoinScope.get<CrawlPublicationQueue>().updateStatusByStatus(
                    jobId = jobId,
                    statuses = CrawlPublicationQueueItemStatusEnum.NON_FINAL_STATUSES,
                    newStatus = CrawlPublicationQueueItemStatusEnum.FAILED,
                )

                Result.failure()
            }
        }catch (e: Exception) {
            Napier.w(
                tag = LOGTAG,
                message = "$logPrefix other error",
                throwable = e,
            )
            Result.failure()
        }
    }

    companion object {

        val LOGTAG = CrawlPublicationCollectionsUseCase.LOGTAG

        const val KEY_JOB_ID = "publicationUrl"

        const val MAX_RETRIES = 5

    }

}