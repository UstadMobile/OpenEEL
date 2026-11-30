package org.openeel.datalayer.school.opds.crawlpublications

enum class CrawlPublicationQueueItemStatusEnum {

    QUEUED, RUNNING, RETRY, DONE, FAILED;

    companion object {

        val NON_FINAL_STATUSES = listOf(
            QUEUED, RUNNING, RETRY
        )

    }

}