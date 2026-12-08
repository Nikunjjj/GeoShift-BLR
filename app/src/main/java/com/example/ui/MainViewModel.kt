package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BengaluruDirectory
import com.example.data.local.FavoritePinEntity
import com.example.data.local.FavoritePinRepository
import com.example.data.model.BroadcastState
import com.example.data.model.GeoPointInfo
import com.example.data.model.MapLayerType
import com.example.data.model.SearchResultItem
import com.example.data.model.SheetPresetTab
import com.example.data.model.SimulationMode
import com.example.data.remote.GeocodingRepository
import com.example.service.MockLocationHelper
import com.example.service.MockLocationService
import com.example.service.MockLocationStateHolder
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val favoriteRepository = FavoritePinRepository(
        AppDatabase.getInstance(appContext).favoritePinDao(),
    )
    private val geocodingRepository = GeocodingRepository(appContext)
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(appContext)

    private val _uiState = MutableStateFlow(
        MainUiState(
            hasLocationPermission = MockLocationHelper.hasLocationPermission(appContext),
            isMockAppEnabled = MockLocationHelper.isMockLocationEnabled(appContext),
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var reverseGeocodeJob: Job? = null

    init {
        viewModelScope.launch {
            MockLocationStateHolder.broadcastState.collect { broadcast ->
                _uiState.update { it.copy(broadcastState = broadcast) }
            }
        }
        viewModelScope.launch {
            MockLocationStateHolder.mockSetupRequiredEvent.collect { needsSetup ->
                if (needsSetup) {
                    MockLocationStateHolder.consumeMockSetupRequired()
                    _uiState.update {
                        it.copy(
                            isMockAppEnabled = false,
                            showSetupHelper = true,
                            snackbarMessage = MockLocationStateHolder.lastErrorMessage.value,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            favoriteRepository.favorites.collect { favorites ->
                _uiState.update { it.copy(savedFavorites = favorites) }
            }
        }
    }

    fun refreshSystemStatus() {
        val hasPerm = MockLocationHelper.hasLocationPermission(appContext)
        val mockEnabled = MockLocationHelper.isMockLocationEnabled(appContext)
        _uiState.update {
            it.copy(
                hasLocationPermission = hasPerm,
                isMockAppEnabled = mockEnabled,
            )
        }
    }

    fun onPermissionResult(granted: Boolean) {
        refreshSystemStatus()
        if (granted && _uiState.value.activeMode == SimulationMode.LOCK_LIVE_LOCATION) {
            detectLiveGpsLocation()
        }
    }

    fun onSelectMode(mode: SimulationMode) {
        _uiState.update {
            it.copy(
                activeMode = mode,
                isSearchFocused = false,
                searchResults = emptyList(),
            )
        }
        if (mode == SimulationMode.LOCK_LIVE_LOCATION) {
            val currentBroadcast = _uiState.value.broadcastState
            if (currentBroadcast is BroadcastState.Locked) {
                _uiState.update {
                    it.copy(
                        liveGpsLocation = currentBroadcast.target,
                        cameraMoveRequest = CameraMoveRequest(
                            latitude = currentBroadcast.target.latitude,
                            longitude = currentBroadcast.target.longitude,
                            zoom = GeoPointInfo.PIN_FOCUS_ZOOM,
                        ),
                    )
                }
            } else if (_uiState.value.hasLocationPermission) {
                detectLiveGpsLocation()
            }
        }
    }

    fun toggleMapLayer() {
        _uiState.update { state ->
            val next = if (state.mapLayer == MapLayerType.STANDARD) {
                MapLayerType.SATELLITE
            } else {
                MapLayerType.STANDARD
            }
            state.copy(mapLayer = next)
        }
    }

    fun recenterOnBengaluru() {
        val target = when (_uiState.value.activeMode) {
            SimulationMode.PIN_AND_TELEPORT -> GeoPointInfo.BENGALURU_CENTER
            SimulationMode.LOCK_LIVE_LOCATION -> _uiState.value.liveGpsLocation ?: GeoPointInfo.BENGALURU_CENTER
        }
        val zoom = if (_uiState.value.activeMode == SimulationMode.LOCK_LIVE_LOCATION && _uiState.value.liveGpsLocation != null) {
            GeoPointInfo.PIN_FOCUS_ZOOM
        } else {
            GeoPointInfo.DEFAULT_ZOOM
        }
        _uiState.update {
            it.copy(
                cameraMoveRequest = CameraMoveRequest(
                    latitude = target.latitude,
                    longitude = target.longitude,
                    zoom = zoom,
                )
            )
        }
    }

    fun onMapTapped(latitude: Double, longitude: Double) {
        if (_uiState.value.activeMode != SimulationMode.PIN_AND_TELEPORT) {
            return
        }
        val fallback = BengaluruDirectory.nearestAreaFallback(latitude, longitude)
        val provisionalPin = GeoPointInfo(
            latitude = latitude,
            longitude = longitude,
            title = fallback.first,
            address = fallback.second,
        )
        _uiState.update {
            it.copy(
                selectedPin = provisionalPin,
                isResolvingAddress = true,
                isSearchFocused = false,
                searchResults = emptyList(),
            )
        }
        resolveAddressForPin(latitude, longitude)
    }

    private fun resolveAddressForPin(latitude: Double, longitude: Double) {
        reverseGeocodeJob?.cancel()
        reverseGeocodeJob = viewModelScope.launch {
            val (title, address) = geocodingRepository.reverseGeocode(latitude, longitude)
            _uiState.update { state ->
                val pin = state.selectedPin
                // Only update if pin hasn't moved since request started
                if (pin.latitude == latitude && pin.longitude == longitude) {
                    state.copy(
                        selectedPin = pin.copy(title = title, address = address),
                        isResolvingAddress = false,
                    )
                } else {
                    state.copy(isResolvingAddress = false)
                }
            }
        }
    }

    fun onSelectPreset(preset: GeoPointInfo) {
        reverseGeocodeJob?.cancel()
        _uiState.update {
            it.copy(
                activeMode = SimulationMode.PIN_AND_TELEPORT,
                selectedPin = preset,
                isResolvingAddress = false,
                isSearchFocused = false,
                searchResults = emptyList(),
                cameraMoveRequest = CameraMoveRequest(
                    latitude = preset.latitude,
                    longitude = preset.longitude,
                    zoom = GeoPointInfo.PIN_FOCUS_ZOOM,
                ),
            )
        }
    }

    fun onSelectFavorite(favorite: FavoritePinEntity) {
        onSelectPreset(favorite.toGeoPointInfo())
    }

    fun onSelectPresetTab(tab: SheetPresetTab) {
        _uiState.update { it.copy(presetTab = tab) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearchFocused = true) }
        searchJob?.cancel()

        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }

        // Instant offline Bengaluru matches immediately
        val instantOffline = geocodingRepository.searchOfflineInstant(trimmed)
        _uiState.update {
            it.copy(
                searchResults = instantOffline,
                isSearching = trimmed.length >= 2,
            )
        }

        if (trimmed.length >= 2) {
            searchJob = viewModelScope.launch {
                delay(320L)
                val merged = geocodingRepository.searchLocations(trimmed)
                _uiState.update { state ->
                    if (state.searchQuery.trim() == trimmed) {
                        state.copy(searchResults = merged, isSearching = false)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun onSearchResultSelected(item: SearchResultItem) {
        reverseGeocodeJob?.cancel()
        val pin = GeoPointInfo(
            latitude = item.latitude,
            longitude = item.longitude,
            title = item.title,
            address = item.subtitle,
            pinCode = item.pinCode,
        )
        _uiState.update {
            it.copy(
                activeMode = SimulationMode.PIN_AND_TELEPORT,
                selectedPin = pin,
                searchQuery = item.title,
                searchResults = emptyList(),
                isSearchFocused = false,
                isSearching = false,
                isResolvingAddress = false,
                cameraMoveRequest = CameraMoveRequest(
                    latitude = pin.latitude,
                    longitude = pin.longitude,
                    zoom = GeoPointInfo.PIN_FOCUS_ZOOM,
                ),
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                isSearching = false,
                isSearchFocused = false,
            )
        }
    }

    fun dismissSearchDropdown() {
        _uiState.update { it.copy(isSearchFocused = false) }
    }

    fun openSaveFavoriteDialog() {
        _uiState.update { it.copy(showSaveFavoriteDialog = true) }
    }

    fun dismissSaveFavoriteDialog() {
        _uiState.update { it.copy(showSaveFavoriteDialog = false) }
    }

    fun saveCurrentPinAsFavorite(label: String) {
        val pin = _uiState.value.selectedPin
        viewModelScope.launch {
            favoriteRepository.saveFavorite(
                name = label.trim().ifEmpty { pin.title },
                address = pin.address,
                latitude = pin.latitude,
                longitude = pin.longitude,
            )
            _uiState.update {
                it.copy(
                    showSaveFavoriteDialog = false,
                    presetTab = SheetPresetTab.FAVORITES,
                    snackbarMessage = "Saved \"${label.trim().ifEmpty { pin.title }}\" to Favorites",
                )
            }
        }
    }

    fun deleteFavorite(id: Long) {
        viewModelScope.launch {
            favoriteRepository.deleteFavorite(id)
            _uiState.update { it.copy(snackbarMessage = "Removed saved pin") }
        }
    }

    fun openSetupHelper() {
        refreshSystemStatus()
        _uiState.update { it.copy(showSetupHelper = true) }
    }

    fun dismissSetupHelper() {
        _uiState.update { it.copy(showSetupHelper = false) }
    }

    fun openDeveloperOptions() {
        MockLocationHelper.openDeveloperOptions(appContext)
    }

    fun recheckMockSetupStatus() {
        refreshSystemStatus()
        val ready = _uiState.value.isMockAppEnabled
        _uiState.update {
            it.copy(
                snackbarMessage = if (ready) {
                    "GeoShift BLR is authorized for mock locations!"
                } else {
                    "Not enabled yet — select GeoShift BLR in Developer Options."
                },
                showSetupHelper = !ready,
            )
        }
    }

    /**
     * Mode 1 primary CTA: Teleports device GPS to the currently pinned Bengaluru location.
     */
    fun activatePinTeleport() {
        refreshSystemStatus()
        val state = _uiState.value
        if (!state.isMockAppEnabled) {
            _uiState.update { it.copy(showSetupHelper = true) }
            return
        }
        val target = state.selectedPin
        MockLocationService.startOrUpdate(
            context = appContext,
            target = target,
            mode = SimulationMode.PIN_AND_TELEPORT,
        )
        _uiState.update {
            it.copy(
                snackbarMessage = "Teleported to ${target.title}. Switch to Google Maps to verify!",
            )
        }
    }

    /**
     * Mode 2: Detects real hardware GPS position (stopping any active mock broadcast first
     * so we read authentic device coordinates).
     */
    @SuppressLint("MissingPermission")
    fun detectLiveGpsLocation() {
        refreshSystemStatus()
        if (!_uiState.value.hasLocationPermission) {
            _uiState.update {
                it.copy(
                    isDetectingLiveGps = false,
                    liveGpsError = "Grant location permission to detect your real GPS position.",
                )
            }
            return
        }

        // Pause any running mock service so hardware GPS provides true live coordinates
        if (_uiState.value.broadcastState.isActive) {
            MockLocationService.stop(appContext)
        }

        _uiState.update { it.copy(isDetectingLiveGps = true, liveGpsError = null) }

        val tokenSource = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    applyDetectedLiveLocation(location)
                } else {
                    fallbackLastKnownLocation()
                }
            }
            .addOnFailureListener {
                fallbackLastKnownLocation()
            }
    }

    @SuppressLint("MissingPermission")
    private fun fallbackLastKnownLocation() {
        fusedLocationClient.lastLocation
            .addOnSuccessListener { last ->
                if (last != null) {
                    applyDetectedLiveLocation(last)
                } else {
                    val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    val gpsLast = runCatching { lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
                    val netLast = runCatching { lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
                    val best = gpsLast ?: netLast
                    if (best != null) {
                        applyDetectedLiveLocation(best)
                    } else {
                        _uiState.update {
                            it.copy(
                                isDetectingLiveGps = false,
                                liveGpsError = "No GPS fix yet. Ensure device Location/GPS is turned on and try again.",
                            )
                        }
                    }
                }
            }
            .addOnFailureListener {
                _uiState.update {
                    it.copy(
                        isDetectingLiveGps = false,
                        liveGpsError = "Could not acquire live GPS fix. Turn on device Location and retry.",
                    )
                }
            }
    }

    private fun applyDetectedLiveLocation(location: Location) {
        val lat = location.latitude
        val lng = location.longitude
        val alt = if (location.hasAltitude() && location.altitude != 0.0) {
            location.altitude
        } else {
            GeoPointInfo.DEFAULT_BENGALURU_ALTITUDE_M
        }
        val fallback = BengaluruDirectory.nearestAreaFallback(lat, lng)
        val initialPoint = GeoPointInfo(
            latitude = lat,
            longitude = lng,
            altitudeMeters = alt,
            accuracyMeters = GeoPointInfo.DEFAULT_MOCK_ACCURACY_M,
            title = fallback.first,
            address = fallback.second,
        )
        _uiState.update {
            it.copy(
                liveGpsLocation = initialPoint,
                isDetectingLiveGps = false,
                liveGpsError = null,
                cameraMoveRequest = CameraMoveRequest(
                    latitude = lat,
                    longitude = lng,
                    zoom = GeoPointInfo.PIN_FOCUS_ZOOM,
                ),
            )
        }
        viewModelScope.launch {
            val (title, address) = geocodingRepository.reverseGeocode(lat, lng)
            _uiState.update { state ->
                val current = state.liveGpsLocation
                if (current != null && current.latitude == lat && current.longitude == lng) {
                    state.copy(liveGpsLocation = current.copy(title = title, address = address))
                } else {
                    state
                }
            }
        }
    }

    /**
     * Mode 2 primary CTA: Captures current real-time GPS location and continuously broadcasts it
     * as a static mock location to freeze Google Maps' blue dot.
     */
    fun lockCurrentLiveLocation() {
        refreshSystemStatus()
        val state = _uiState.value
        if (!state.isMockAppEnabled) {
            _uiState.update { it.copy(showSetupHelper = true) }
            return
        }
        val liveTarget = state.liveGpsLocation
        if (liveTarget == null) {
            detectLiveGpsLocation()
            _uiState.update { it.copy(snackbarMessage = "Detecting your live GPS position first…") }
            return
        }
        MockLocationService.startOrUpdate(
            context = appContext,
            target = liveTarget,
            mode = SimulationMode.LOCK_LIVE_LOCATION,
        )
        _uiState.update {
            it.copy(
                snackbarMessage = "Location locked at ${liveTarget.title}. Blue dot is now frozen in Google Maps.",
            )
        }
    }

    fun stopSimulation() {
        MockLocationService.stop(appContext)
        _uiState.update {
            it.copy(snackbarMessage = "Stopped simulation · Real GPS resumed")
        }
    }

    fun openGoogleMaps() {
        val active = _uiState.value.broadcastState.activeTarget ?: _uiState.value.selectedPin
        val launched = MockLocationHelper.openGoogleMaps(appContext, active.latitude, active.longitude)
        if (!launched) {
            _uiState.update { it.copy(snackbarMessage = "Google Maps is not installed on this device.") }
        }
    }

    fun consumeCameraMoveRequest() {
        _uiState.update { it.copy(cameraMoveRequest = null) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
