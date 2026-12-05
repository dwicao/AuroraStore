/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.main

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BottomBarVisibilityTest {

    private fun state() = BottomBarVisibilityState(
        hideThresholdPx = 24f,
        showThresholdPx = 24f
    )

    @Test
    fun startsVisible() {
        assertThat(state().isVisible).isTrue()
    }

    @Test
    fun scrollDown_pastThreshold_hides() {
        val visibility = state()
        assertThat(visibility.onScroll(-10f)).isTrue()
        assertThat(visibility.onScroll(-10f)).isTrue()
        assertThat(visibility.onScroll(-10f)).isFalse()
        assertThat(visibility.isVisible).isFalse()
    }

    @Test
    fun scrollDown_belowThreshold_staysVisible() {
        val visibility = state()
        assertThat(visibility.onScroll(-23f)).isTrue()
    }

    @Test
    fun furtherScrollDown_staysHidden() {
        val visibility = state()
        visibility.onScroll(-100f)
        assertThat(visibility.onScroll(-100f)).isFalse()
    }

    @Test
    fun scrollUp_pastThreshold_showsAgain() {
        val visibility = state()
        visibility.onScroll(-100f)
        assertThat(visibility.onScroll(10f)).isFalse()
        assertThat(visibility.onScroll(10f)).isFalse()
        assertThat(visibility.onScroll(10f)).isTrue()
    }

    @Test
    fun directionChange_resetsAccumulation() {
        val visibility = state()
        visibility.onScroll(-20f)
        visibility.onScroll(20f)
        // Both partial runs cancelled each other out: still visible and the
        // leftover accumulation must not hide the bar on a small scroll down.
        assertThat(visibility.onScroll(-10f)).isTrue()
        assertThat(visibility.isVisible).isTrue()
    }

    @Test
    fun zeroDelta_isNoOp() {
        val visibility = state()
        visibility.onScroll(-100f)
        assertThat(visibility.onScroll(0f)).isFalse()
    }

    @Test
    fun reset_showsBar() {
        val visibility = state()
        visibility.onScroll(-100f)
        assertThat(visibility.reset()).isTrue()
        assertThat(visibility.isVisible).isTrue()
    }
}
