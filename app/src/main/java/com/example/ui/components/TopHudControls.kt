package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BroadcastState
import com.example.data.model.SearchResultItem
import com.example.data.model.SimulationMode
import com.example.ui.theme.LocalGeoShiftColors
import com.example.ui.theme.TelemetryMonoSmall

@Composable
fun TopHudControls(
    broadcastState: BroadcastState,
    activeMode: SimulationMode,
    searchQuery: String,
    searchResults: List<SearchResultItem>,
    isSearching: Boolean,
    isSearchFocused: Boolean,
    onSelectMode: (SimulationMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchResultClick: (SearchResultItem) -> Unit,
    onClearSearch: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: Color-Coded Status Pill + Quick Google Maps Showcase Jump
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(broadcastState = broadcastState)

            AnimatedVisibility(
                visible = broadcastState.isActive,
                enter = fadeIn(spring()) + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    onClick = onOpenGoogleMaps,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("open_google_maps_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Maps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.cd_open_google_maps),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Row 2: Sleek Segmented Mode Switcher
        ModeSegmentedControl(
            activeMode = activeMode,
            onSelectMode = onSelectMode,
        )

        // Row 3: Search Bar (Mode 1: Pin & Teleport)
        AnimatedVisibility(
            visible = activeMode == SimulationMode.PIN_AND_TELEPORT,
            enter = fadeIn(tween(200)) + expandVertically(spring()),
            exit = fadeOut(tween(150)) + shrinkVertically(),
        ) {
            BengaluruSearchCard(
                query = searchQuery,
                results = searchResults,
                isSearching = isSearching,
                showDropdown = isSearchFocused && (searchResults.isNotEmpty() || isSearching),
                onQueryChange = onSearchQueryChange,
                onResultClick = onSearchResultClick,
                onClear = onClearSearch,
            )
        }
    }
}

@Composable
fun StatusPill(
    broadcastState: BroadcastState,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalGeoShiftColors.current

    val targetBg = when (broadcastState) {
        is BroadcastState.Idle -> semantic.idleContainer
        is BroadcastState.Teleported -> semantic.teleportedContainer
        is BroadcastState.Locked -> semantic.lockedContainer
    }
    val targetContent = when (broadcastState) {
        is BroadcastState.Idle -> semantic.idleOnContainer
        is BroadcastState.Teleported -> semantic.teleportedOnContainer
        is BroadcastState.Locked -> semantic.lockedOnContainer
    }
    val targetDot = when (broadcastState) {
        is BroadcastState.Idle -> semantic.idleDot
        is BroadcastState.Teleported -> semantic.teleportedDot
        is BroadcastState.Locked -> semantic.lockedDot
    }

    val bgColor by animateColorAsState(targetValue = targetBg, label = "status_bg")
    val contentColor by animateColorAsState(targetValue = targetContent, label = "status_fg")
    val dotColor by animateColorAsState(targetValue = targetDot, label = "status_dot")

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val label = when (broadcastState) {
        is BroadcastState.Idle -> stringResource(R.string.status_idle)
        is BroadcastState.Teleported -> "Teleported · ${broadcastState.target.title}"
        is BroadcastState.Locked -> "Locked · ${broadcastState.target.title}"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor.copy(alpha = 0.96f),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = modifier.testTag("status_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (broadcastState.isActive) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = 0.35f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ModeSegmentedControl(
    activeMode: SimulationMode,
    onSelectMode: (SimulationMode) -> Unit,
) {
    val semantic = LocalGeoShiftColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mode_segmented_control"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val isPinSelected = activeMode == SimulationMode.PIN_AND_TELEPORT
            val isLockSelected = activeMode == SimulationMode.LOCK_LIVE_LOCATION

            ModeSegmentButton(
                title = stringResource(R.string.mode_pin_teleport),
                badge = stringResource(R.string.badge_recommended),
                selected = isPinSelected,
                selectedContainer = semantic.teleportedDot,
                selectedContent = MaterialTheme.colorScheme.onPrimary,
                icon = Icons.Rounded.Place,
                onClick = { onSelectMode(SimulationMode.PIN_AND_TELEPORT) },
                modifier = Modifier
                    .weight(1.18f)
                    .testTag("mode_tab_pin_teleport"),
            )

            ModeSegmentButton(
                title = stringResource(R.string.mode_lock_live),
                badge = null,
                selected = isLockSelected,
                selectedContainer = semantic.lockedDot,
                selectedContent = MaterialTheme.colorScheme.onSecondary,
                icon = Icons.Rounded.Lock,
                onClick = { onSelectMode(SimulationMode.LOCK_LIVE_LOCATION) },
                modifier = Modifier
                    .weight(0.92f)
                    .testTag("mode_tab_lock_live"),
            )
        }
    }
}

@Composable
private fun ModeSegmentButton(
    title: String,
    badge: String?,
    selected: Boolean,
    selectedContainer: androidx.compose.ui.graphics.Color,
    selectedContent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        label = "seg_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContent else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "seg_fg",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (badge != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (selected) {
                            selectedContent.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) selectedContent else MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BengaluruSearchCard(
    query: String,
    results: List<SearchResultItem>,
    isSearching: Boolean,
    showDropdown: Boolean,
    onQueryChange: (String) -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
    onClear: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 5.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search_icon),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                results.firstOrNull()?.let {
                                    onResultClick(it)
                                    focusManager.clearFocus()
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bengaluru_search_input"),
                    )
                }

                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onClear()
                            focusManager.clearFocus()
                        },
                        modifier = Modifier.testTag("clear_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showDropdown,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically(),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .testTag("search_results_dropdown"),
            ) {
                if (results.isEmpty() && isSearching) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Searching Bengaluru landmarks & PIN codes…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn {
                        items(results, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onResultClick(item)
                                        focusManager.clearFocus()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (item.isOfflineDirectory) {
                                        Icons.Rounded.GpsFixed
                                    } else {
                                        Icons.Rounded.LocationOn
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        item.pinCode?.let { pin ->
                                            Text(
                                                text = pin,
                                                style = TelemetryMonoSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}
