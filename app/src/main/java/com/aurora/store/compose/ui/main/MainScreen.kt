/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.MainViewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.TopAppBar
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.apps.AppsGamesScreen
import com.aurora.store.compose.ui.commons.MoreSheet
import com.aurora.store.compose.ui.commons.NetworkScreen
import com.aurora.store.compose.ui.downloads.DownloadsScreen
import com.aurora.store.compose.ui.preferences.SettingsScreen
import com.aurora.store.compose.ui.search.SearchScreen
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.viewmodel.notifications.NotificationsViewModel
import kotlinx.coroutines.launch

private enum class MainTab(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int
) {
    GAMES(R.string.title_games, R.drawable.ic_games),
    APPS(R.string.title_apps, R.drawable.ic_apps),
    SEARCH(R.string.action_search, R.drawable.ic_round_search),
    DOWNLOADS(R.string.title_download_manager, R.drawable.ic_download_manager),
    SETTINGS(R.string.title_settings, R.drawable.ic_menu_settings)
}

@Composable
fun MainScreen(
    initialTab: Int = 0,
    mainViewModel: MainViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val networkStatus = LocalNetworkStatus.current
    val updates by mainViewModel.updateHelper.updates.collectAsStateWithLifecycle(
        initialValue = null
    )
    val updateCount = updates?.size ?: 0
    val notificationCount by notificationsViewModel.unreadCount.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = MainTabs.coerceInitialTab(initialTab)
    ) {
        MainTab.entries.size
    }

    var showMoreSheet by remember { mutableStateOf(false) }
    var bottomBarVisible by remember { mutableStateOf(true) }
    val bottomBarVisibility = remember { BottomBarVisibilityState() }
    val bottomBarScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                bottomBarVisible = bottomBarVisibility.onScroll(available.y)
                return Offset.Zero
            }
        }
    }

    if (networkStatus == NetworkStatus.UNAVAILABLE) {
        NetworkScreen()
        return
    }

    if (showMoreSheet) {
        MoreSheet(
            onDismiss = { showMoreSheet = false },
            onNavigateTo = { destination ->
                showMoreSheet = false
                onNavigateTo(destination)
            }
        )
    }

    // Search, Downloads and Settings host their own Scaffold with a top bar,
    // so the outer top bar is only shown on the Games/Apps tabs.
    val currentTab = MainTab.entries[pagerState.currentPage]
    val showTopBar = currentTab == MainTab.GAMES || currentTab == MainTab.APPS

    Scaffold(
        modifier = Modifier.nestedScroll(bottomBarScrollConnection),
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = stringResource(currentTab.labelRes),
                    showNavigationIcon = false,
                    actions = {
                        IconButton(onClick = { onNavigateTo(Destination.Updates) }) {
                            BadgedBox(
                                badge = {
                                    if (updateCount > 0) Badge { Text("$updateCount") }
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_updates),
                                    contentDescription = stringResource(R.string.title_updates)
                                )
                            }
                        }
                        IconButton(onClick = { onNavigateTo(Destination.Notifications) }) {
                            BadgedBox(
                                badge = {
                                    if (notificationCount > 0) Badge { Text("$notificationCount") }
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_notifications),
                                    contentDescription = stringResource(
                                        R.string.title_notifications
                                    )
                                )
                            }
                        }
                        IconButton(onClick = { showMoreSheet = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_account),
                                contentDescription = stringResource(R.string.title_more)
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = bottomBarVisible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                NavigationBar {
                    MainTab.entries.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                bottomBarVisible = bottomBarVisibility.reset()
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        // Inner tab screens with their own Scaffold (Search/Downloads/Settings)
        // handle their own top insets; only reserve the bottom bar space here
        // so content isn't hidden behind it, and consume only the bottom inset
        // so the inner Scaffolds don't add the system-bar inset a second time
        // (that double count showed up as a blank strip above the bottom bar).
        // Consuming all of paddingValues would also consume the top inset —
        // outer paddingValues.top is the status-bar inset even without a top
        // bar here — leaving the inner top bars drawn under the status bar.
        val pageModifier = if (showTopBar) {
            Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
        } else {
            Modifier
                .padding(bottom = paddingValues.calculateBottomPadding())
                .consumeWindowInsets(
                    PaddingValues(bottom = paddingValues.calculateBottomPadding())
                )
        }
        Box(
            modifier = pageModifier.fillMaxSize()
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                beyondViewportPageCount = MainTab.entries.size - 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (MainTab.entries[page]) {
                    MainTab.GAMES -> AppsGamesScreen(
                        pageType = 1,
                        onNavigateTo = onNavigateTo
                    )
                    MainTab.APPS -> AppsGamesScreen(
                        pageType = 0,
                        onNavigateTo = onNavigateTo
                    )
                    MainTab.SEARCH -> SearchScreen()
                    MainTab.DOWNLOADS -> DownloadsScreen(
                        onNavigateTo = onNavigateTo,
                        showNavigationIcon = false
                    )
                    MainTab.SETTINGS -> SettingsScreen(
                        onNavigateTo = onNavigateTo,
                        showNavigationIcon = false
                    )
                }
            }
        }
    }
}
