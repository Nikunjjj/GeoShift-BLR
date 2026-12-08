package com.example.data.local

import kotlinx.coroutines.flow.Flow

class FavoritePinRepository(
    private val dao: FavoritePinDao,
) {
    val favorites: Flow<List<FavoritePinEntity>> = dao.observeAllFavorites()

    suspend fun saveFavorite(
        name: String,
        address: String,
        latitude: Double,
        longitude: Double,
    ) {
        val trimmedName = name.trim().ifEmpty { "Saved Bengaluru Pin" }
        dao.insertFavorite(
            FavoritePinEntity(
                name = trimmedName,
                address = address,
                latitude = latitude,
                longitude = longitude,
            )
        )
    }

    suspend fun deleteFavorite(id: Long) {
        dao.deleteFavoriteById(id)
    }
}
