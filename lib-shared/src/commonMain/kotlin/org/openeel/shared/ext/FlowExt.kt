package org.openeel.shared.ext

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Debounce a flow after the first emission e.g. allow the user to see something immediately, and
 * then debounce it to limit expensive operations.
 */
@OptIn(FlowPreview::class)
fun <T> Flow<T>.debounceAfterFirstEmission(
    duration: Duration
): Flow<T> {
    var firstEmissionDone = false
    return debounce {
        if(!firstEmissionDone) {
            0L.milliseconds.also {
                firstEmissionDone = true
            }
        }else {
            duration
        }
    }
}