package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.GeoPointInfo

@Entity(tableName = "favorite_pins")
data class FavoritePinEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toGeoPointInfo(): GeoPointInfo = GeoPointInfo(
        latitude = latitude,
        longitude = longitude,
        title = name,
        address = address,
    )
}
