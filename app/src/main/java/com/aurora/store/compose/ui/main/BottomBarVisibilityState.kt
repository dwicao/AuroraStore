/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.main

/**
 * Scroll-driven visibility for the bottom navigation bar: it stays on screen,
 * hides on scroll down and reappears on scroll up.
 *
 * Pure Kotlin (no Compose runtime) so the threshold bookkeeping stays unit
 * testable. The host composable owns the observable `Boolean` and forwards
 * nested-scroll deltas here; negative [deltaPx] means scrolling down.
 */
class BottomBarVisibilityState(
    private val hideThresholdPx: Float = DEFAULT_THRESHOLD_PX,
    private val showThresholdPx: Float = DEFAULT_THRESHOLD_PX
) {
    var isVisible: Boolean = true
        private set

    private var accumulatedPx = 0f

    /**
     * Feeds one scroll delta (in pixels) into the state machine and returns
     * the resulting visibility.
     */
    fun onScroll(deltaPx: Float): Boolean {
        if (deltaPx == 0f) return isVisible
        if (accumulatedPx != 0f && (accumulatedPx < 0f) != (deltaPx < 0f)) {
            accumulatedPx = 0f
        }
        accumulatedPx += deltaPx
        if (accumulatedPx <= -hideThresholdPx) {
            isVisible = false
            accumulatedPx = 0f
        } else if (accumulatedPx >= showThresholdPx) {
            isVisible = true
            accumulatedPx = 0f
        }
        return isVisible
    }

    /** Shows the bar again, e.g. when switching tabs. Returns the visibility. */
    fun reset(): Boolean {
        accumulatedPx = 0f
        isVisible = true
        return isVisible
    }

    companion object {
        const val DEFAULT_THRESHOLD_PX = 24f
    }
}
