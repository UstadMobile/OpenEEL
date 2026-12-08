package org.openeel.datalayer.school.opds.crawlpublications

enum class CrawlPublicationQueueItemStatusEnum {

    QUEUED, RUNNING, RETRY, DONE, FAILED;

    companion object {

        val NON_FINAL_STATUSES = listOf(
            QUEUED, RUNNING, RETRY
        )

        val NON_FINAL_OR_FAILED_STATUSES = listOf(
            QUEUED, RUNNING, RETRY, FAILED,
        )

        val CAN_RETRY_IN_NEXT_RUN_STATUSES = listOf(
            RETRY, QUEUED, RUNNING,
        )

    }

}