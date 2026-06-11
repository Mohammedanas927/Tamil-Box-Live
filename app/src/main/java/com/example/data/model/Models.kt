package com.example.data.model

import androidx.annotation.Keep

@Keep
data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val type: String, // LiveTV, Movie, etc.
    val status: String = "Active"
)

@Keep
data class Channel(
    val id: Int,
    val name: String,
    val description: String?,
    val logo_url: String,
    val stream_type: String, // HLS, MPEG-TS, DASH, DASH_DRM, MP4, MKV
    val stream_url: String,
    val drm_key_id: String?,
    val drm_key: String?,
    val category: String?,
    val status: String = "Active"
)

@Keep
data class Movie(
    val id: Int,
    val name: String,
    val description: String?,
    val poster_url: String,
    val video_url: String,
    val format: String, // MP4, MKV, HLS, DASH
    val category: String?,
    val release_year: Int,
    val status: String = "Active"
)

@Keep
data class Banner(
    val id: Int,
    val title: String,
    val subtitle: String?,
    val image_url: String,
    val action_type: String, // Channel, Movie, External
    val action_id: Int?,
    val external_url: String?
)
