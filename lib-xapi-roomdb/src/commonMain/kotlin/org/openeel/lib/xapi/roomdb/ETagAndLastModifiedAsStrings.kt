package org.openeel.lib.xapi.roomdb

import org.openeel.lib.dataloadstate.ETagAndLastModified

data class ETagAndLastModifiedAsStrings(
    val etag: String?,
    val lastModified: InstantAsTimestampString?,
)

fun ETagAndLastModifiedAsStrings.toModel(): ETagAndLastModified = ETagAndLastModified(
    etag = etag,
    lastModified = lastModified?.instant,
)