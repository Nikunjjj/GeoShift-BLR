package com.example.data.remote

import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.data.local.BengaluruDirectory
import com.example.data.model.SearchResultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class GeocodingRepository(
    private val context: Context,
    private val nominatimApi: NominatimApiService = NominatimApiService.create(),
) {
    /**
     * Instant offline directory results for zero-latency suggestions.
     */
    fun searchOfflineInstant(query: String): List<SearchResultItem> {
        return BengaluruDirectory.searchOffline(query)
    }

    /**
     * Combines offline Bengaluru landmarks/PIN codes with live OpenStreetMap Nominatim search.
     */
    suspend fun searchLocations(query: String): List<SearchResultItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val offlineMatches = BengaluruDirectory.searchOffline(trimmed)
        val searchQuery = if (
            trimmed.lowercase().contains("bengaluru") ||
            trimmed.lowercase().contains("bangalore") ||
            trimmed.lowercase().contains("india")
        ) {
            trimmed
        } else {
            "$trimmed, Bengaluru, Karnataka"
        }

        val remoteMatches = runCatching {
            nominatimApi.searchPlaces(query = searchQuery).mapNotNull { dto ->
                val lat = dto.lat.toDoubleOrNull() ?: return@mapNotNull null
                val lon = dto.lon.toDoubleOrNull() ?: return@mapNotNull null
                val title = dto.name?.takeIf { it.isNotBlank() }
                    ?: dto.address?.suburb
                    ?: dto.address?.neighbourhood
                    ?: dto.address?.road
                    ?: dto.displayName?.substringBefore(",")?.trim()
                    ?: "Bengaluru Location"
                val subtitle = dto.displayName?.takeIf { it.isNotBlank() }
                    ?: formatShortAddress(dto.address)
                SearchResultItem(
                    id = "osm_${dto.placeId}",
                    title = title,
                    subtitle = subtitle,
                    latitude = lat,
                    longitude = lon,
                    pinCode = dto.address?.postcode,
                    isOfflineDirectory = false,
                )
            }
        }.getOrDefault(emptyList())

        // Merge & deduplicate results within ~200m of an existing offline entry
        val merged = offlineMatches.toMutableList()
        for (remote in remoteMatches) {
            val isDuplicate = merged.any { existing ->
                BengaluruDirectory.haversineKm(
                    existing.latitude,
                    existing.longitude,
                    remote.latitude,
                    remote.longitude,
                ) < 0.2
            }
            if (!isDuplicate) {
                merged.add(remote)
            }
        }
        merged.take(10)
    }

    /**
     * Resolves a human-readable title and address for any tapped coordinate.
     * Uses Nominatim first, then Android Geocoder, then nearest Bengaluru directory area.
     */
    suspend fun reverseGeocode(latitude: Double, longitude: Double): Pair<String, String> =
        withContext(Dispatchers.IO) {
            // 1. Try Nominatim reverse geocoding
            val nominatimResult = runCatching {
                val dto = nominatimApi.reverseGeocode(lat = latitude, lon = longitude)
                val areaTitle = dto.name?.takeIf { it.isNotBlank() }
                    ?: dto.address?.neighbourhood
                    ?: dto.address?.suburb
                    ?: dto.address?.road
                    ?: dto.address?.cityDistrict
                    ?: dto.address?.city
                val fullAddress = formatShortAddress(dto.address).ifBlank {
                    dto.displayName.orEmpty()
                }
                if (!areaTitle.isNullOrBlank() && fullAddress.isNotBlank()) {
                    areaTitle to fullAddress
                } else {
                    null
                }
            }.getOrNull()

            if (nominatimResult != null) return@withContext nominatimResult

            // 2. Fallback to Android platform Geocoder if available
            val androidGeocoderResult = runCatching {
                if (Geocoder.isPresent() && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    val list = Geocoder(context, Locale.getDefault()).getFromLocation(latitude, longitude, 1)
                    val addr = list?.firstOrNull()
                    if (addr != null) {
                        val title = addr.subLocality ?: addr.thoroughfare ?: addr.locality ?: "Pinned Spot"
                        val line = addr.getAddressLine(0) ?: "$title, Bengaluru"
                        title to line
                    } else {
                        null
                    }
                } else {
                    null
                }
            }.getOrNull()

            if (androidGeocoderResult != null) return@withContext androidGeocoderResult

            // 3. Offline nearest Bengaluru landmark fallback
            BengaluruDirectory.nearestAreaFallback(latitude, longitude)
        }

    private fun formatShortAddress(address: NominatimAddress?): String {
        if (address == null) return ""
        return listOfNotNull(
            address.road?.takeIf { it.isNotBlank() },
            address.neighbourhood?.takeIf { it.isNotBlank() },
            address.suburb?.takeIf { it.isNotBlank() },
            (address.city ?: address.town)?.takeIf { it.isNotBlank() },
            address.postcode?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(", ")
    }
}
