package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritePinDao {
    @Query("SELECT * FROM favorite_pins ORDER BY createdAt DESC")
    fun observeAllFavorites(): Flow<List<FavoritePinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(pin: FavoritePinEntity): Long

    @Query("DELETE FROM favorite_pins WHERE id = :id")
    suspend fun deleteFavoriteById(id: Long)
}
