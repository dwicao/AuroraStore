/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.main

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MainTabsTest {

    @Test
    fun tabCount_matchesBottomBar() {
        assertThat(MainTabs.COUNT).isEqualTo(5)
    }

    @Test
    fun tabIndices_followPlayStoreOrder() {
        assertThat(MainTabs.GAMES).isEqualTo(0)
        assertThat(MainTabs.APPS).isEqualTo(1)
        assertThat(MainTabs.SEARCH).isEqualTo(2)
        assertThat(MainTabs.DOWNLOADS).isEqualTo(3)
        assertThat(MainTabs.SETTINGS).isEqualTo(4)
    }

    @Test
    fun migrateLegacyTab_mapsOldTabsToClosestSurvivor() {
        assertThat(MainTabs.migrateLegacyTab(0)).isEqualTo(MainTabs.APPS)
        assertThat(MainTabs.migrateLegacyTab(1)).isEqualTo(MainTabs.GAMES)
        assertThat(MainTabs.migrateLegacyTab(2)).isEqualTo(MainTabs.DOWNLOADS)
    }

    @Test
    fun migrateLegacyTab_leavesNewOnlyIndicesAlone() {
        assertThat(MainTabs.migrateLegacyTab(MainTabs.DOWNLOADS)).isEqualTo(MainTabs.DOWNLOADS)
        assertThat(MainTabs.migrateLegacyTab(MainTabs.SETTINGS)).isEqualTo(MainTabs.SETTINGS)
        assertThat(MainTabs.migrateLegacyTab(99)).isEqualTo(99)
    }

    @Test
    fun resolveMigratedDefaultTab_landsOnGamesByDefault() {
        // Never stored a tab (never picked / fresh install): Games.
        assertThat(MainTabs.resolveMigratedDefaultTab(false, false, 0))
            .isEqualTo(MainTabs.GAMES)
        // Already on the current layout: Games, whatever was auto-migrated to.
        assertThat(MainTabs.resolveMigratedDefaultTab(true, true, MainTabs.APPS))
            .isEqualTo(MainTabs.GAMES)
        assertThat(MainTabs.resolveMigratedDefaultTab(true, true, MainTabs.SETTINGS))
            .isEqualTo(MainTabs.GAMES)
    }

    @Test
    fun resolveMigratedDefaultTab_keepsExplicitLegacyChoice() {
        assertThat(MainTabs.resolveMigratedDefaultTab(false, true, 0))
            .isEqualTo(MainTabs.APPS)
        assertThat(MainTabs.resolveMigratedDefaultTab(false, true, 1))
            .isEqualTo(MainTabs.GAMES)
        assertThat(MainTabs.resolveMigratedDefaultTab(false, true, 2))
            .isEqualTo(MainTabs.DOWNLOADS)
    }

    @Test
    fun coerceInitialTab_clampsOutOfRange() {
        assertThat(MainTabs.coerceInitialTab(-1)).isEqualTo(0)
        assertThat(MainTabs.coerceInitialTab(0)).isEqualTo(0)
        assertThat(MainTabs.coerceInitialTab(MainTabs.COUNT - 1)).isEqualTo(MainTabs.COUNT - 1)
        assertThat(MainTabs.coerceInitialTab(MainTabs.COUNT)).isEqualTo(MainTabs.COUNT - 1)
        assertThat(MainTabs.coerceInitialTab(99)).isEqualTo(MainTabs.COUNT - 1)
    }
}
