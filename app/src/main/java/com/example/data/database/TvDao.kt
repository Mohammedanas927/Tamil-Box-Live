package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TvDao {

    // --- Favorites Watchlist ---
    @Query("SELECT * FROM favorites ORDER BY timestamp DESC")
    fun getFavoritesFlow(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteFavoriteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    fun isFavoriteFlow(id: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    suspend fun isFavoriteDirect(id: String): Boolean


    // --- Recently Watched ---
    @Query("SELECT * FROM recents ORDER BY timestamp DESC LIMIT 20")
    fun getRecentsFlow(): Flow<List<RecentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecent(recent: RecentEntity)

    @Query("DELETE FROM recents  WHERE id = :id")
    suspend fun deleteRecentById(id: String)


    // --- Offline Cache Channels ---
    @Query("SELECT * FROM cached_channels ORDER BY name ASC")
    fun getCachedChannelsFlow(): Flow<List<CachedChannelEntity>>

    @Query("SELECT * FROM cached_channels ORDER BY name ASC")
    suspend fun getCachedChannelsList(): List<CachedChannelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<CachedChannelEntity>)

    @Query("DELETE FROM cached_channels")
    suspend fun clearChannelsCache()


    // --- Offline Cache Movies ---
    @Query("SELECT * FROM cached_movies ORDER BY id DESC")
    fun getCachedMoviesFlow(): Flow<List<CachedMovieEntity>>

    @Query("SELECT * FROM cached_movies ORDER BY id DESC")
    suspend fun getCachedMoviesList(): List<CachedMovieEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovies(movies: List<CachedMovieEntity>)

    @Query("DELETE FROM cached_movies")
    suspend fun clearMoviesCache()
}
