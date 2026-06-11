package com.example.data.api

import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Channel
import com.example.data.model.Movie
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url

interface TvApiService {

    @GET
    suspend fun getCategories(@Url url: String): List<Category>

    @GET
    suspend fun getChannels(@Url url: String): List<Channel>

    @GET
    suspend fun getMovies(@Url url: String): List<Movie>

    @GET
    suspend fun getBanners(@Url url: String): List<Banner>

    companion object {
        fun create(): TvApiService {
            val retrofit = Retrofit.Builder()
                .baseUrl("https://localhost/") // Base URL is dummy, full URL is provided at fetch time
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
            return retrofit.create(TvApiService::class.java)
        }
    }
}
