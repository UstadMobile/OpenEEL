package org.openeel.lib.dataloadstate.throwable

/**
 * Exception that a job did not finish
 *
 * @param canRetry if true there are items that could be retried.
 */
class JobNotCompleteException(
    message: String? = null,
    cause: Throwable? = null,
    val canRetry: Boolean,
): Exception(message, cause)
