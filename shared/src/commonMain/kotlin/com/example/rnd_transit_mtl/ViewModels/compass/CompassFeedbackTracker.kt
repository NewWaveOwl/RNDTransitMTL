package com.example.rnd_transit_mtl.ViewModels.compass

private const val AlignmentEnterDegrees = 10f
private const val AlignmentExitDegrees = 15f
private const val ApproachStepMeters = 30.0

internal enum class CompassFeedbackEvent {
    Aligned,
    GettingCloser,
    Arrived,
}

/** Keep one tracker per active trip and feed it validated compass states in order. */
internal class CompassFeedbackTracker {
    private var aligned = false
    private var approachBaseline: Double? = null
    private var arrived = false

    fun update(state: CompassState): CompassFeedbackEvent? {
        if (arrived) return null
        if (state is CompassState.Arrived) {
            arrived = true
            return CompassFeedbackEvent.Arrived
        }
        if (state !is CompassState.Direction) return null

        val wasAligned = aligned
        if (!state.northUp) {
            val offset = minOf(state.pointerDegrees, 360f - state.pointerDegrees)
            aligned = offset <= if (aligned) AlignmentExitDegrees else AlignmentEnterDegrees
        }

        val baseline = approachBaseline
        val gettingCloser = baseline != null && baseline - state.distanceMeters >= ApproachStepMeters
        if (baseline == null || gettingCloser) approachBaseline = state.distanceMeters

        return when {
            aligned && !wasAligned -> CompassFeedbackEvent.Aligned
            gettingCloser -> CompassFeedbackEvent.GettingCloser
            else -> null
        }
    }
}
