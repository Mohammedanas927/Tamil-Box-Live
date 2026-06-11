package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String, // format: "CHANNEL_${id}" or "MOVIE_${id}"
    val itemId: Int,
    val name: String,
    val imageUrl: String,
    val type: String, // "CHANNEL" or "MOVIE"
    val streamUrl: String,
    val streamType: String, // Stream format: HLS, DASH, etc.
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recents")
data class RecentEntity(
    @PrimaryKey val id: String, // format: "CHANNEL_${id}" or "MOVIE_${id}"
    val itemId: Int,
    val name: String,
    val imageUrl: String,
    val type: String, // "CHANNEL" or "MOVIE"
    val streamUrl: String,
    val streamType: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_channels")
data class CachedChannelEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val description: String?,
    val logoUrl: String,
    val streamType: String,
    val streamUrl: String,
    val drmKeyId: String?,
    val drmKey: String?,
    val category: String?,
    val status: String
)

@Entity(tableName = "cached_movies")
data class CachedMovieEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val description: String?,
    val posterUrl: String,
    val videoUrl: String,
    val format: String,
    val category: String?,
    val releaseYear: Int,
    val status: String
)
