package com.example.data.model

enum class SimulationMode {
    PIN_AND_TELEPORT,
    LOCK_LIVE_LOCATION,
}

enum class MapLayerType {
    STANDARD,
    SATELLITE,
}

enum class SheetPresetTab {
    PRESETS,
    FAVORITES,
}

data class GeoPointInfo(
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val address: String,
    val altitudeMeters: Double = DEFAULT_BENGALURU_ALTITUDE_M,
    val accuracyMeters: Float = DEFAULT_MOCK_ACCURACY_M,
    val pinCode: String? = null,
) {
    companion object {
        const val BENGALURU_CENTER_LAT = 12.9716
        const val BENGALURU_CENTER_LNG = 77.5946
        const val DEFAULT_ZOOM = 12.0
        const val PIN_FOCUS_ZOOM = 15.5
        const val DEFAULT_BENGALURU_ALTITUDE_M = 920.0
        const val DEFAULT_MOCK_ACCURACY_M = 5.0f

        val BENGALURU_CENTER = GeoPointInfo(
            latitude = BENGALURU_CENTER_LAT,
            longitude = BENGALURU_CENTER_LNG,
            title = "Bengaluru City Center",
            address = "Cubbon Park & MG Road Precinct, Bengaluru, Karnataka 560001",
            pinCode = "560001",
        )
    }
}

sealed interface BroadcastState {
    data object Idle : BroadcastState

    data class Teleported(
        val target: GeoPointInfo,
        val lastPulseAtMs: Long,
        val pulseCount: Long,
    ) : BroadcastState

    data class Locked(
        val target: GeoPointInfo,
        val lastPulseAtMs: Long,
        val pulseCount: Long,
    ) : BroadcastState

    val activeTarget: GeoPointInfo?
        get() = when (this) {
            is Idle -> null
            is Teleported -> target
            is Locked -> target
        }

    val isActive: Boolean
        get() = this !is Idle
}

data class SearchResultItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val pinCode: String? = null,
    val isOfflineDirectory: Boolean = false,
)
