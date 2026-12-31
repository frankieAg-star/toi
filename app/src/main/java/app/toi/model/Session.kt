package app.toi.model

/**
 * One recorded ride.
 *
 * [trace] is a downsampled lean-angle history used for the sparkline in the
 * history list. [complete] is false while the ride is still running (or if the
 * process died mid-ride), and is always true once stopped.
 */
data class Session(
    val id: Long,
    val startedAt: Long,
    val durationMs: Long,
    val maxLeft: Float,
    val maxRight: Float,
    val avgAbs: Float,
    val trace: List<Float> = emptyList(),
    val complete: Boolean = true
)
