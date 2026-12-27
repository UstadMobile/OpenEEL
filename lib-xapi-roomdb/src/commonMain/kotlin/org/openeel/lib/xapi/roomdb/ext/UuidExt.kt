package org.openeel.lib.xapi.roomdb.ext

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
fun Uuid.toLongPair(): Pair<Long, Long> = toLongs { hi, lo -> Pair(hi, lo) }

internal fun Uuid.uuidForSubstatement(): Uuid = toLongs { mostSignificantBits, leastSignificantBits ->
    Uuid.fromLongs(mostSignificantBits, leastSignificantBits + 1)
}