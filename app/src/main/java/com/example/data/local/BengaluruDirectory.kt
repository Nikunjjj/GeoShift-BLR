package com.example.data.local

import com.example.data.model.GeoPointInfo
import com.example.data.model.SearchResultItem
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object BengaluruDirectory {

    /**
     * Primary 1-tap Bengaluru demo presets displayed in the bottom sheet chip bar.
     */
    val quickPresets: List<GeoPointInfo> = listOf(
        GeoPointInfo(
            latitude = 12.9756,
            longitude = 77.6066,
            title = "MG Road",
            address = "Mahatma Gandhi Road, Ashok Nagar, Bengaluru, Karnataka 560001",
            altitudeMeters = 921.0,
            pinCode = "560001",
        ),
        GeoPointInfo(
            latitude = 12.9784,
            longitude = 77.6408,
            title = "Indiranagar",
            address = "100 Feet Road, HAL 2nd Stage, Indiranagar, Bengaluru 560038",
            altitudeMeters = 918.0,
            pinCode = "560038",
        ),
        GeoPointInfo(
            latitude = 12.9352,
            longitude = 77.6245,
            title = "Koramangala",
            address = "80 Feet Road, 4th Block, Koramangala, Bengaluru 560034",
            altitudeMeters = 905.0,
            pinCode = "560034",
        ),
        GeoPointInfo(
            latitude = 12.9698,
            longitude = 77.7500,
            title = "Whitefield",
            address = "ITPL Main Road, Brookefield & Whitefield, Bengaluru 560066",
            altitudeMeters = 895.0,
            pinCode = "560066",
        ),
        GeoPointInfo(
            latitude = 12.9259,
            longitude = 77.6762,
            title = "Bellandur",
            address = "Outer Ring Road, EcoSpace, Bellandur, Bengaluru 560103",
            altitudeMeters = 890.0,
            pinCode = "560103",
        ),
        GeoPointInfo(
            latitude = 13.1986,
            longitude = 77.7066,
            title = "Kempegowda Int'l Airport",
            address = "Kempegowda International Airport (BLR), Devanahalli, Bengaluru 560300",
            altitudeMeters = 915.0,
            pinCode = "560300",
        ),
    )

    /**
     * Expanded offline Bengaluru landmark, area, tech-park, and PIN code directory
     * so search responds instantaneously even before network geocoding returns.
     */
    val allEntries: List<GeoPointInfo> = quickPresets + listOf(
        GeoPointInfo(12.9716, 77.5946, "Cubbon Park", "Kasturba Road, Sampangi Rama Nagar, Bengaluru 560001", 920.0, 5f, "560001"),
        GeoPointInfo(12.9796, 77.5907, "Vidhana Soudha", "Dr. Ambedkar Veedhi, Sampangi Rama Nagar, Bengaluru 560001", 924.0, 5f, "560001"),
        GeoPointInfo(12.9719, 77.5960, "UB City", "24 Vittal Mallya Road, Ashok Nagar, Bengaluru 560001", 920.0, 5f, "560001"),
        GeoPointInfo(12.9507, 77.5848, "Lalbagh Botanical Garden", "Mavalli, Basavanagudi, Bengaluru 560004", 912.0, 5f, "560004"),
        GeoPointInfo(12.9767, 77.5713, "Majestic / KSR Bengaluru", "Kempegowda Bus Station & Railway Junction, Bengaluru 560009", 915.0, 5f, "560009"),
        GeoPointInfo(12.9121, 77.6446, "HSR Layout", "27th Main Road, Sector 1, HSR Layout, Bengaluru 560102", 902.0, 5f, "560102"),
        GeoPointInfo(12.8456, 77.6603, "Electronic City Phase 1", "Hosur Road, Electronic City, Bengaluru 560100", 888.0, 5f, "560100"),
        GeoPointInfo(12.9299, 77.5824, "Jayanagar 4th Block", "11th Main Road, 4th Block, Jayanagar, Bengaluru 560011", 914.0, 5f, "560011"),
        GeoPointInfo(12.9063, 77.5857, "JP Nagar", "15th Cross, 2nd Phase, JP Nagar, Bengaluru 560078", 910.0, 5f, "560078"),
        GeoPointInfo(13.0031, 77.5643, "Malleswaram", "8th Cross, Sampige Road, Malleswaram, Bengaluru 560003", 928.0, 5f, "560003"),
        GeoPointInfo(13.0358, 77.5970, "Hebbal Flyover", "Bellary Road, Hebbal, Bengaluru 560024", 918.0, 5f, "560024"),
        GeoPointInfo(13.0458, 77.6203, "Manyata Tech Park", "Outer Ring Road, Nagavara, Bengaluru 560045", 912.0, 5f, "560045"),
        GeoPointInfo(12.9591, 77.6974, "Marathahalli Bridge", "Outer Ring Road, Marathahalli, Bengaluru 560037", 898.0, 5f, "560037"),
        GeoPointInfo(13.1007, 77.5963, "Yelahanka New Town", "Major Sandeep Unnikrishnan Road, Yelahanka, Bengaluru 560064", 916.0, 5f, "560064"),
        GeoPointInfo(12.9166, 77.6101, "BTM Layout 2nd Stage", "Outer Ring Road, BTM Layout, Bengaluru 560076", 908.0, 5f, "560076"),
        GeoPointInfo(12.9177, 77.6238, "Silk Board Junction", "Outer Ring Road & Hosur Road, Bengaluru 560068", 904.0, 5f, "560068"),
        GeoPointInfo(12.9915, 77.5526, "Rajajinagar", "Dr. Rajkumar Road, Rajajinagar, Bengaluru 560010", 925.0, 5f, "560010"),
        GeoPointInfo(13.0110, 77.5549, "Orion Mall / World Trade Center", "Brigade Gateway, Malleswaram West, Bengaluru 560055", 926.0, 5f, "560055"),
        GeoPointInfo(12.9958, 77.6964, "Phoenix Marketcity", "Whitefield Main Road, Mahadevapura, Bengaluru 560048", 900.0, 5f, "560048"),
        GeoPointInfo(12.9499, 77.6416, "Embassy GolfLinks", "Intermediate Ring Road, Domlur, Bengaluru 560071", 906.0, 5f, "560071"),
        GeoPointInfo(12.9801, 77.6601, "Bagmane Tech Park", "CV Raman Nagar, Bengaluru 560093", 909.0, 5f, "560093"),
        GeoPointInfo(12.9105, 77.6845, "Sarjapur Road", "Kaikondrahalli, Sarjapur Main Road, Bengaluru 560035", 894.0, 5f, "560035"),
        GeoPointInfo(12.9817, 77.6203, "Ulsoor Lake", "Kensington Road, Halasuru, Bengaluru 560008", 917.0, 5f, "560008"),
        GeoPointInfo(13.0068, 77.6959, "KR Puram", "Old Madras Road, Krishnarajapura, Bengaluru 560036", 902.0, 5f, "560036"),
        GeoPointInfo(12.9410, 77.5738, "Basavanagudi", "Gandhi Bazaar Main Road, Basavanagudi, Bengaluru 560004", 915.0, 5f, "560004"),
        GeoPointInfo(12.9752, 77.6042, "Church Street", "Church Street, Shanthala Nagar, Bengaluru 560001", 921.0, 5f, "560001"),
        GeoPointInfo(12.9279, 77.5937, "Bannerghatta Road / Dairy Circle", "Bannerghatta Main Road, Bengaluru 560029", 912.0, 5f, "560029"),
        GeoPointInfo(13.0219, 77.5671, "IISc Bengaluru", "CV Raman Avenue, Mathikere, Bengaluru 560012", 930.0, 5f, "560012"),
    )

    fun searchOffline(query: String): List<SearchResultItem> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        return allEntries
            .filter { entry ->
                entry.title.lowercase().contains(trimmed) ||
                    entry.address.lowercase().contains(trimmed) ||
                    (entry.pinCode?.contains(trimmed) == true)
            }
            .take(8)
            .map { entry ->
                SearchResultItem(
                    id = "offline_${entry.title}_${entry.pinCode}",
                    title = entry.title,
                    subtitle = entry.address,
                    latitude = entry.latitude,
                    longitude = entry.longitude,
                    pinCode = entry.pinCode,
                    isOfflineDirectory = true,
                )
            }
    }

    /**
     * Provides an instant offline fallback area description if reverse geocoding is offline.
     */
    fun nearestAreaFallback(lat: Double, lng: Double): Pair<String, String> {
        var nearest = allEntries.first()
        var bestKm = Double.MAX_VALUE
        for (entry in allEntries) {
            val km = haversineKm(lat, lng, entry.latitude, entry.longitude)
            if (km < bestKm) {
                bestKm = km
                nearest = entry
            }
        }
        return if (bestKm <= 3.5) {
            "Near ${nearest.title}" to "Near ${nearest.title}, Bengaluru, Karnataka${nearest.pinCode?.let { " $it" } ?: ""}"
        } else if (bestKm <= 35.0) {
            "Bengaluru (${nearest.title} corridor)" to "Bengaluru Urban, Karnataka, India"
        } else {
            "Custom Map Pin" to "Lat %.4f, Lng %.4f".format(lat, lng)
        }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
