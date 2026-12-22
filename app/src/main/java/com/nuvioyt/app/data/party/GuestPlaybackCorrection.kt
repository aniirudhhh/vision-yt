package com.nuvioyt.app.data.party

import kotlin.math.abs

internal sealed interface GuestPlaybackCorrection {
    data class Seek(val positionMs: Long) : GuestPlaybackCorrection
    data class SetRate(val rate: Float) : GuestPlaybackCorrection
}

internal fun guestPlaybackCorrection(
    expectedPositionMs: Long,
    currentPositionMs: Long,
    hostRate: Float,
    currentRate: Float,
    paused: Boolean,
    canSeek: Boolean,
): GuestPlaybackCorrection {
    val driftMs = expectedPositionMs - currentPositionMs
    val absDriftMs = abs(driftMs)
    if (paused) {
        return if (canSeek && absDriftMs > PAUSED_SEEK_THRESHOLD_MS) {
            GuestPlaybackCorrection.Seek(expectedPositionMs)
        } else {
            GuestPlaybackCorrection.SetRate(hostRate)
        }
    }

    if (canSeek && absDriftMs > PLAYING_SEEK_THRESHOLD_MS) {
        return GuestPlaybackCorrection.Seek(expectedPositionMs)
    }

    val alreadyAdjusting = abs(currentRate - hostRate) > RATE_EPSILON
    val deadbandMs = if (alreadyAdjusting) NUDGE_STOP_THRESHOLD_MS else NUDGE_START_THRESHOLD_MS
    if (absDriftMs <= deadbandMs) {
        return GuestPlaybackCorrection.SetRate(hostRate)
    }

    val adjustment = (driftMs.toFloat() / SPEED_ADJUSTMENT_WINDOW_MS)
        .coerceIn(-MAX_RATE_ADJUSTMENT, MAX_RATE_ADJUSTMENT)
    return GuestPlaybackCorrection.SetRate(
        (hostRate + adjustment).coerceIn(MIN_PLAYBACK_RATE, MAX_PLAYBACK_RATE),
    )
}

private const val PAUSED_SEEK_THRESHOLD_MS = 1_500L
private const val PLAYING_SEEK_THRESHOLD_MS = 5_000L
private const val NUDGE_START_THRESHOLD_MS = 700L
private const val NUDGE_STOP_THRESHOLD_MS = 300L
private const val SPEED_ADJUSTMENT_WINDOW_MS = 12_000f
private const val MAX_RATE_ADJUSTMENT = 0.08f
private const val RATE_EPSILON = 0.01f
private const val MIN_PLAYBACK_RATE = 0.25f
private const val MAX_PLAYBACK_RATE = 3f
