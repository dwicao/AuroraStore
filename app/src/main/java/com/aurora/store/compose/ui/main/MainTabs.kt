/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.main

import android.content.Context
import com.aurora.store.util.Preferences
import com.aurora.store.util.save

/**
 * Play Store-style bottom navigation tabs.
 *
 * Indices are persisted through [Preferences.PREFERENCE_DEFAULT_SELECTED_TAB],
 * which previously addressed the legacy three-tab layout (0 = Apps, 1 = Games,
 * 2 = Updates). [initialTab] migrates such a stored value exactly once so an
 * existing default keeps landing on the closest surviving tab.
 */
object MainTabs {
    const val GAMES = 0
    const val APPS = 1
    const val SEARCH = 2
    const val DOWNLOADS = 3
    const val SETTINGS = 4
    const val COUNT = 5

    /**
     * Maps a stored default-tab index from the legacy layout onto the current
     * one. Only call this for values stored by the legacy three-tab layout
     * ([initialTab] guards that with
     * [Preferences.PREFERENCE_DEFAULT_SELECTED_TAB_MIGRATED]): legacy index 2
     * (Updates) collides with the current [SEARCH] index, so the mapping is
     * only unambiguous before the one-time migration runs.
     */
    fun migrateLegacyTab(stored: Int): Int = when (stored) {
        0 -> APPS
        1 -> GAMES
        2 -> DOWNLOADS
        else -> stored
    }

    fun coerceInitialTab(index: Int): Int = index.coerceIn(0, COUNT - 1)

    /**
     * Returns the default tab to open, migrating a legacy stored value once.
     * Callers must invoke this from a one-shot effect (e.g. `remember`), not on
     * every recomposition.
     */
    fun initialTab(context: Context): Int {
        val migrated = Preferences.getBoolean(
            context,
            Preferences.PREFERENCE_DEFAULT_SELECTED_TAB_MIGRATED
        )
        if (!migrated) {
            // Default is the legacy index 0 (Apps): it feeds the legacy mapping
            // below, preserving the old landing for users who never picked one.
            val stored = Preferences.getInteger(
                context,
                Preferences.PREFERENCE_DEFAULT_SELECTED_TAB,
                0
            )
            context.save(Preferences.PREFERENCE_DEFAULT_SELECTED_TAB, migrateLegacyTab(stored))
            context.save(Preferences.PREFERENCE_DEFAULT_SELECTED_TAB_MIGRATED, true)
        }
        return coerceInitialTab(
            Preferences.getInteger(context, Preferences.PREFERENCE_DEFAULT_SELECTED_TAB, GAMES)
        )
    }
}
