package com.ragibn5.media.provider.media_provider_android.utils

import android.util.Log

// Experiment-only helpers for profiling the read pipeline.

internal const val TIMING_TAG = "MPTiming"

/**
 * Runs [block] and logs how long it took, in microseconds, under [TIMING_TAG].
 *
 * Inline so [block] may suspend. Logs even if [block] throws.
 */
internal inline fun <T> timed(label: String, block: () -> T): T {
    val start = System.nanoTime()
    try {
        return block()
    } finally {
        Log.d(TIMING_TAG, "$label: ${(System.nanoTime() - start) / 1_000}us")
    }
}

/**
 * Logs the time between consecutive [lap] calls, for spans that a single
 * block can't wrap, such as a thread hop.
 *
 * The first lap is measured from construction.
 */
internal class Laps(private val label: String) {
    private var last = System.nanoTime()

    fun lap(name: String) {
        val now = System.nanoTime()
        Log.d(TIMING_TAG, "$label $name: ${(now - last) / 1_000}us")
        last = now
    }
}

/**
 * Logs the wall-clock time in milliseconds under [TIMING_TAG].
 *
 * Comparable with the Dart side's marks, which read the same clock.
 */
internal fun logMark(label: String) {
    Log.d(TIMING_TAG, "$label at ${System.currentTimeMillis()}ms")
}
