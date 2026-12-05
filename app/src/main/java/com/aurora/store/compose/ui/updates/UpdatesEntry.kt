/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.updates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aurora.extensions.requiresObbDir
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.InsufficientStorageDialog
import com.aurora.store.compose.composable.PermissionUpdateWarningDialog
import com.aurora.store.compose.composable.TopAppBar
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.sheets.AppUpdateSheet
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.model.StorageRequirement
import com.aurora.store.data.providers.PermissionProvider.Companion.isGranted
import com.aurora.store.data.room.update.Update
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_WARN_PERMISSIONS
import com.aurora.store.util.StorageUtil
import com.aurora.store.viewmodel.all.UpdatesViewModel

/**
 * Full-screen Updates destination, reachable from the Updates action in the
 * main top app bar and from update notification deep links.
 *
 * Hosts [UpdatesScreen] together with the update dialogs previously owned by
 * the main tab scaffold.
 */
@Composable
fun UpdatesEntry(
    updatesViewModel: UpdatesViewModel = hiltViewModel(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    var appUpdateTarget by remember { mutableStateOf<Update?>(null) }
    var permissionWarning by remember { mutableStateOf<Update?>(null) }
    var storageWarning by remember { mutableStateOf<StorageRequirement?>(null) }
    val warnPermissions = remember {
        Preferences.getBoolean(context, PREFERENCE_UPDATES_WARN_PERMISSIONS, false)
    }

    // A blocked update never produces a download, so the effect below can't clear its marker.
    LaunchedEffect(Unit) {
        updatesViewModel.storageWarning.collect {
            storageWarning = it
        }
    }

    fun handleNavigation(destination: Destination) {
        when (destination) {
            is Destination.AppUpdate -> appUpdateTarget = destination.update
            else -> onNavigateTo(destination)
        }
    }

    fun performUpdate(update: Update) {
        if (update.fileList.requiresObbDir() &&
            !isGranted(context, PermissionType.STORAGE_MANAGER)
        ) {
            onNavigateTo(
                Destination.PermissionRationale(setOf(PermissionType.STORAGE_MANAGER))
            )
        } else {
            updatesViewModel.download(update)
        }
    }

    fun onRequestUpdate(update: Update) {
        if (warnPermissions && update.newPermissions.isNotEmpty()) {
            permissionWarning = update
        } else {
            performUpdate(update)
        }
    }

    appUpdateTarget?.let { app ->
        AppUpdateSheet(
            update = app,
            onDismiss = { appUpdateTarget = null },
            onNavigateTo = { destination ->
                appUpdateTarget = null
                onNavigateTo(destination)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = stringResource(R.string.title_updates)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .fillMaxSize()
        ) {
            UpdatesScreen(
                viewModel = updatesViewModel,
                onNavigateTo = ::handleNavigation,
                onRequestUpdate = { update ->
                    if (warnPermissions && update.newPermissions.isNotEmpty()) {
                        permissionWarning = update
                    } else {
                        performUpdate(update)
                    }
                },
                onRequestUpdateAll = { selectedUpdates ->
                    val needsObb = selectedUpdates.any {
                        it.fileList.requiresObbDir()
                    }
                    if (needsObb &&
                        !isGranted(context, PermissionType.STORAGE_MANAGER)
                    ) {
                        onNavigateTo(
                            Destination.PermissionRationale(
                                setOf(PermissionType.STORAGE_MANAGER)
                            )
                        )
                    } else {
                        val (heldBack, toUpdate) = selectedUpdates.partition {
                            warnPermissions && it.newPermissions.isNotEmpty()
                        }
                        if (heldBack.isNotEmpty()) {
                            context.toast(
                                resources.getQuantityString(
                                    R.plurals.updates_skipped_new_permissions,
                                    heldBack.size,
                                    heldBack.size
                                )
                            )
                        }
                        updatesViewModel.downloadAll(toUpdate)
                    }
                },
                onCancelUpdate = { packageName ->
                    updatesViewModel.cancelDownload(packageName)
                },
                onCancelAll = { updatesViewModel.cancelAll() },
                onPauseUpdate = { packageName ->
                    updatesViewModel.pauseDownload(packageName)
                },
                onResumeUpdate = { packageName ->
                    updatesViewModel.resumeDownload(packageName)
                },
                onPauseAll = { updatesViewModel.pauseAll() },
                onResumeAll = { updatesViewModel.resumeAll() }
            )
        }
    }

    permissionWarning?.let { update ->
        PermissionUpdateWarningDialog(
            permissions = update.newPermissions,
            onConfirm = {
                permissionWarning = null
                performUpdate(update)
            },
            onDismiss = { permissionWarning = null }
        )
    }

    storageWarning?.let { requirement ->
        InsufficientStorageDialog(
            requirement = requirement,
            onFreeUpSpace = {
                storageWarning = null
                StorageUtil.openFreeUpSpace(context)
            },
            onDismiss = { storageWarning = null }
        )
    }
}
