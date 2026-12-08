package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FavoritePinEntity
import com.example.data.model.BroadcastState
import com.example.data.model.GeoPointInfo
import com.example.data.model.SheetPresetTab
import com.example.data.model.SimulationMode
import com.example.ui.MainUiState
import com.example.ui.theme.LocalGeoShiftColors
import com.example.ui.theme.TelemetryMonoLarge
import com.example.ui.theme.TelemetryMonoSmall
import kotlin.math.abs

@Composable
fun ControlBottomSheet(
    state: MainUiState,
    isExpandedPanel: Boolean,
    onSelectPresetTab: (SheetPresetTab) -> Unit,
    onSelectPreset: (GeoPointInfo) -> Unit,
    onSelectFavorite: (FavoritePinEntity) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    onOpenSaveFavorite: () -> Unit,
    onActivateTeleport: () -> Unit,
    onStopSimulation: () -> Unit,
    onDetectLiveGps: () -> Unit,
    onLockLiveLocation: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenSetupHelper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetShape = if (isExpandedPanel) {
        RoundedCornerShape(24.dp)
    } else {
        RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    }

    Surface(
        shape = sheetShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 6.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = modifier.testTag("control_bottom_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!isExpandedPanel) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Subtle drag handle visual cue on handheld bottom sheet
            if (!isExpandedPanel) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                )
            }

            // Compact inline prompt if Mock Location App isn't configured yet
            AnimatedVisibility(visible = !state.isMockAppEnabled) {
                MockSetupPromptBanner(onClick = onOpenSetupHelper)
            }

            AnimatedContent(
                targetState = state.activeMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sheet_mode_content",
            ) { mode ->
                when (mode) {
                    SimulationMode.PIN_AND_TELEPORT -> PinTeleportSheetContent(
                        state = state,
                        onSelectPresetTab = onSelectPresetTab,
                        onSelectPreset = onSelectPreset,
                        onSelectFavorite = onSelectFavorite,
                        onDeleteFavorite = onDeleteFavorite,
                        onOpenSaveFavorite = onOpenSaveFavorite,
                        onActivateTeleport = onActivateTeleport,
                        onStopSimulation = onStopSimulation,
                    )

                    SimulationMode.LOCK_LIVE_LOCATION -> LockLiveSheetContent(
                        state = state,
                        onDetectLiveGps = onDetectLiveGps,
                        onLockLiveLocation = onLockLiveLocation,
                        onStopSimulation = onStopSimulation,
                        onRequestLocationPermission = onRequestLocationPermission,
                    )
                }
            }
        }
    }
}

@Composable
private fun MockSetupPromptBanner(onClick: () -> Unit) {
    val semantic = LocalGeoShiftColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = semantic.warningContainer,
        border = BorderStroke(1.dp, semantic.warningAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mock_setup_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = semantic.warningAccent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Mock location off · Tap for 2-step Developer Options setup",
                style = MaterialTheme.typography.labelMedium,
                color = semantic.warningOnContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PinTeleportSheetContent(
    state: MainUiState,
    onSelectPresetTab: (SheetPresetTab) -> Unit,
    onSelectPreset: (GeoPointInfo) -> Unit,
    onSelectFavorite: (FavoritePinEntity) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    onOpenSaveFavorite: () -> Unit,
    onActivateTeleport: () -> Unit,
    onStopSimulation: () -> Unit,
) {
    val semantic = LocalGeoShiftColors.current
    val activeTeleport = state.broadcastState as? BroadcastState.Teleported
    val isSameAsActive = activeTeleport != null &&
        abs(activeTeleport.target.latitude - state.selectedPin.latitude) < 0.00005 &&
        abs(activeTeleport.target.longitude - state.selectedPin.longitude) < 0.00005

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Preset / Saved Favorites Mini Tab Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiniFilterChip(
                label = stringResource(R.string.tab_bengaluru_presets),
                selected = state.presetTab == SheetPresetTab.PRESETS,
                onClick = { onSelectPresetTab(SheetPresetTab.PRESETS) },
                modifier = Modifier.testTag("tab_presets"),
            )
            MiniFilterChip(
                label = "${stringResource(R.string.tab_saved_favorites)} (${state.savedFavorites.size})",
                selected = state.presetTab == SheetPresetTab.FAVORITES,
                onClick = { onSelectPresetTab(SheetPresetTab.FAVORITES) },
                modifier = Modifier.testTag("tab_favorites"),
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Tap map to pin",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Quick Bengaluru Presets OR Local Saved Favorites Chip Strip
        when (state.presetTab) {
            SheetPresetTab.PRESETS -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bengaluru_presets_row"),
                ) {
                    items(state.quickPresets, key = { it.title }) { preset ->
                        val isSelected = abs(state.selectedPin.latitude - preset.latitude) < 0.0005 &&
                            abs(state.selectedPin.longitude - preset.longitude) < 0.0005
                        PresetChip(
                            title = preset.title,
                            selected = isSelected,
                            onClick = { onSelectPreset(preset) },
                        )
                    }
                }
            }

            SheetPresetTab.FAVORITES -> {
                if (state.savedFavorites.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.empty_favorites_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_favorites_row"),
                    ) {
                        items(state.savedFavorites, key = { it.id }) { fav ->
                            val isSelected = abs(state.selectedPin.latitude - fav.latitude) < 0.0005 &&
                                abs(state.selectedPin.longitude - fav.longitude) < 0.0005
                            FavoriteChip(
                                favorite = fav,
                                selected = isSelected,
                                onSelect = { onSelectFavorite(fav) },
                                onDelete = { onDeleteFavorite(fav.id) },
                            )
                        }
                    }
                }
            }
        }

        // Live Coordinate Readout Card
        CoordinateTelemetryCard(
            point = state.selectedPin,
            isResolvingAddress = state.isResolvingAddress,
            accentColor = semantic.teleportedDot,
            trailingAction = {
                IconButton(
                    onClick = onOpenSaveFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_favorite_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(R.string.cd_save_favorite),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )

        // Primary CTA Row ("Set This Location" + optional Stop button)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (activeTeleport != null && isSameAsActive) {
                Button(
                    onClick = onStopSimulation,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.stopContainer,
                        contentColor = semantic.stopOnContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("stop_teleport_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_stop_teleport),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = onActivateTeleport,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.teleportedDot,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("set_this_location_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NearMe,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeTeleport != null) {
                            stringResource(R.string.btn_update_location)
                        } else {
                            stringResource(R.string.btn_set_this_location)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                if (state.broadcastState.isActive) {
                    FilledTonalIconButton(
                        onClick = onStopSimulation,
                        shape = RoundedCornerShape(16.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = semantic.stopContainer,
                            contentColor = semantic.stopOnContainer,
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("quick_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.btn_stop_teleport),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockLiveSheetContent(
    state: MainUiState,
    onDetectLiveGps: () -> Unit,
    onLockLiveLocation: () -> Unit,
    onStopSimulation: () -> Unit,
    onRequestLocationPermission: () -> Unit,
) {
    val semantic = LocalGeoShiftColors.current
    val isLocked = state.broadcastState is BroadcastState.Locked
    val displayPoint = (state.broadcastState as? BroadcastState.Locked)?.target ?: state.liveGpsLocation

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!state.hasLocationPermission) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = semantic.lockedDot,
                        )
                        Text(
                            text = stringResource(R.string.mode2_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = stringResource(R.string.mode2_permission_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRequestLocationPermission,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = semantic.lockedDot),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_location_permission_button"),
                    ) {
                        Text(text = stringResource(R.string.btn_grant_permission))
                    }
                }
            }
        } else {
            // Live GPS Telemetry Readout or Detecting State
            if (displayPoint != null) {
                CoordinateTelemetryCard(
                    point = displayPoint,
                    isResolvingAddress = state.isDetectingLiveGps,
                    accentColor = semantic.lockedDot,
                    trailingAction = {
                        if (!isLocked) {
                            IconButton(
                                onClick = onDetectLiveGps,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("refresh_live_gps_button"),
                            ) {
                                if (state.isDetectingLiveGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = semantic.lockedDot,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.btn_detect_live_gps),
                                        tint = semantic.lockedDot,
                                    )
                                }
                            }
                        }
                    },
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.isDetectingLiveGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp,
                                color = semantic.lockedDot,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = semantic.lockedDot,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isDetectingLiveGps) {
                                    stringResource(R.string.mode2_waiting_title)
                                } else {
                                    state.liveGpsError ?: "Tap below to detect your real-time GPS"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!state.isDetectingLiveGps) {
                            OutlinedButton(
                                onClick = onDetectLiveGps,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text("Detect", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (isLocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.lockedContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = semantic.lockedDot,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.mode2_locked_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.lockedOnContainer,
                        )
                    }
                }
            }

            // Primary Lock / Unlock CTA
            if (isLocked) {
                Button(
                    onClick = onStopSimulation,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.stopContainer,
                        contentColor = semantic.stopOnContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("unlock_resume_gps_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_unlock_resume),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = onLockLiveLocation,
                    enabled = displayPoint != null && !state.isDetectingLiveGps,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.lockedDot,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("lock_current_location_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_lock_current_location),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoordinateTelemetryCard(
    point: GeoPointInfo,
    isResolvingAddress: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    trailingAction: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coordinate_readout_card"),
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = point.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isResolvingAddress) {
                            stringResource(R.string.resolving_address)
                        } else {
                            point.address
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                trailingAction()
            }

            // Monospace precision coordinate strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryMetricBox(
                    label = stringResource(R.string.label_latitude),
                    value = "%.5f° N".format(point.latitude),
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricBox(
                    label = stringResource(R.string.label_longitude),
                    value = "%.5f° E".format(point.longitude),
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricBox(
                    label = stringResource(R.string.label_accuracy),
                    value = "~%.0fm".format(point.accuracyMeters),
                    modifier = Modifier.width(64.dp),
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = TelemetryMonoSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = TelemetryMonoLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun MiniFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PresetChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.testTag("preset_chip_${title.lowercase().replace(" ", "_")}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Place,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FavoriteChip(
    favorite: FavoritePinEntity,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onSelect)
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Text(
                text = favorite.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDelete)
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_delete_favorite),
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
