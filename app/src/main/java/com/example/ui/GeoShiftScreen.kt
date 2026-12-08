package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.BengaluruMapView
import com.example.ui.components.ControlBottomSheet
import com.example.ui.components.MapFloatingControls
import com.example.ui.components.MockLocationSetupSheet
import com.example.ui.components.SaveFavoritePinDialog
import com.example.ui.components.TopHudControls

@Composable
fun GeoShiftScreen(
    viewModel: MainViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Runtime permission launcher for Location + Notifications (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val locationGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(locationGranted)
    }

    val requestRequiredPermissions = {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    // Automatically re-verify Mock Location App status whenever returning from Developer Options
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Display transient feedback messages cleanly
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 700.dp

            // 1. Full-Screen Interactive OpenStreetMap Centered on Bengaluru
            BengaluruMapView(
                activeMode = state.activeMode,
                mapLayer = state.mapLayer,
                selectedPin = state.selectedPin,
                liveGpsLocation = state.liveGpsLocation,
                broadcastState = state.broadcastState,
                cameraMoveRequest = state.cameraMoveRequest,
                onCameraMoveConsumed = viewModel::consumeCameraMoveRequest,
                onMapTapped = viewModel::onMapTapped,
                modifier = Modifier.fillMaxSize(),
            )

            // 2. Top Floating HUD (Status Pill, Segmented Mode Switcher, Search Bar)
            TopHudControls(
                broadcastState = state.broadcastState,
                activeMode = state.activeMode,
                searchQuery = state.searchQuery,
                searchResults = state.searchResults,
                isSearching = state.isSearching,
                isSearchFocused = state.isSearchFocused,
                onSelectMode = { mode ->
                    viewModel.onSelectMode(mode)
                    if (!state.hasLocationPermission) {
                        requestRequiredPermissions()
                    }
                },
                onSearchQueryChange = viewModel::onSearchQueryChanged,
                onSearchResultClick = viewModel::onSearchResultSelected,
                onClearSearch = viewModel::clearSearch,
                onOpenGoogleMaps = viewModel::openGoogleMaps,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .then(
                        if (isWideScreen) {
                            Modifier.widthIn(max = 420.dp)
                        } else {
                            Modifier.fillMaxWidth()
                        }
                    ),
            )

            // 3. Floating Right-Edge Map Controls (Satellite toggle, Recenter, Setup Guide)
            MapFloatingControls(
                mapLayer = state.mapLayer,
                isMockAppEnabled = state.isMockAppEnabled,
                onToggleMapLayer = viewModel::toggleMapLayer,
                onRecenter = viewModel::recenterOnBengaluru,
                onOpenSetupHelper = viewModel::openSetupHelper,
                modifier = Modifier
                    .align(if (isWideScreen) Alignment.CenterEnd else Alignment.CenterEnd)
                    .padding(end = 14.dp, bottom = if (isWideScreen) 0.dp else 110.dp),
            )

            // 4. Adaptive Control Sheet (Bottom sheet on phones, floating left panel on wide screens)
            ControlBottomSheet(
                state = state,
                isExpandedPanel = isWideScreen,
                onSelectPresetTab = viewModel::onSelectPresetTab,
                onSelectPreset = viewModel::onSelectPreset,
                onSelectFavorite = viewModel::onSelectFavorite,
                onDeleteFavorite = viewModel::deleteFavorite,
                onOpenSaveFavorite = viewModel::openSaveFavoriteDialog,
                onActivateTeleport = {
                    if (!state.hasLocationPermission) {
                        requestRequiredPermissions()
                    }
                    viewModel.activatePinTeleport()
                },
                onStopSimulation = viewModel::stopSimulation,
                onDetectLiveGps = viewModel::detectLiveGpsLocation,
                onLockLiveLocation = {
                    if (!state.hasLocationPermission) {
                        requestRequiredPermissions()
                    }
                    viewModel.lockCurrentLiveLocation()
                },
                onRequestLocationPermission = requestRequiredPermissions,
                onOpenSetupHelper = viewModel::openSetupHelper,
                modifier = if (isWideScreen) {
                    Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .widthIn(max = 400.dp)
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                },
            )
        }
    }

    // 2-Step Developer Options Setup Helper Sheet
    if (state.showSetupHelper) {
        MockLocationSetupSheet(
            isMockAppEnabled = state.isMockAppEnabled,
            onOpenDeveloperOptions = viewModel::openDeveloperOptions,
            onRecheckStatus = viewModel::recheckMockSetupStatus,
            onDismiss = viewModel::dismissSetupHelper,
        )
    }

    // Save Custom Favorite Pin Dialog
    if (state.showSaveFavoriteDialog) {
        SaveFavoritePinDialog(
            point = state.selectedPin,
            onSave = viewModel::saveCurrentPinAsFavorite,
            onDismiss = viewModel::dismissSaveFavoriteDialog,
        )
    }
}
