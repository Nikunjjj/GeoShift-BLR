package com.example.ui

import com.example.data.local.BengaluruDirectory
import com.example.data.local.FavoritePinEntity
import com.example.data.model.BroadcastState
import com.example.data.model.GeoPointInfo
import com.example.data.model.MapLayerType
import com.example.data.model.SearchResultItem
import com.example.data.model.SheetPresetTab
import com.example.data.model.SimulationMode

data class CameraMoveRequest(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
    val requestId: Long = System.nanoTime(),
)

data class MainUiState(
    val activeMode: SimulationMode = SimulationMode.PIN_AND_TELEPORT,
    val mapLayer: MapLayerType = MapLayerType.STANDARD,
    val selectedPin: GeoPointInfo = GeoPointInfo.BENGALURU_CENTER,
    val isResolvingAddress: Boolean = false,
    val liveGpsLocation: GeoPointInfo? = null,
    val isDetectingLiveGps: Boolean = false,
    val liveGpsError: String? = null,
    val broadcastState: BroadcastState = BroadcastState.Idle,
    val searchQuery: String = "",
    val searchResults: List<SearchResultItem> = emptyList(),
    val isSearching: Boolean = false,
    val isSearchFocused: Boolean = false,
    val presetTab: SheetPresetTab = SheetPresetTab.PRESETS,
    val quickPresets: List<GeoPointInfo> = BengaluruDirectory.quickPresets,
    val savedFavorites: List<FavoritePinEntity> = emptyList(),
    val hasLocationPermission: Boolean = false,
    val isMockAppEnabled: Boolean = false,
    val showSetupHelper: Boolean = false,
    val showSaveFavoriteDialog: Boolean = false,
    val cameraMoveRequest: CameraMoveRequest? = null,
    val snackbarMessage: String? = null,
)
