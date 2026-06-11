package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.api.TvApiService
import com.example.data.database.AppDatabase
import com.example.data.database.CachedChannelEntity
import com.example.data.database.CachedMovieEntity
import com.example.data.database.FavoriteEntity
import com.example.data.database.RecentEntity
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Channel
import com.example.data.model.Movie
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class TvRepository(
    private val context: Context,
    private val apiService: TvApiService = TvApiService.create(),
    private val database: AppDatabase = AppDatabase.getDatabase(context)
) {
    private val tvDao = database.tvDao()

    // Preferences for Custom API Endpoint URLs
    private val prefs = context.getSharedPreferences("tamil_box_live_prefs", Context.MODE_PRIVATE)

    fun getApiBaseUrl(): String {
        return prefs.getString("api_base_url", "") ?: ""
    }

    fun setApiBaseUrl(url: String) {
        prefs.edit().putString("api_base_url", url).apply()
    }

    // --- Favorites ---
    val favoritesFlow: Flow<List<FavoriteEntity>> = tvDao.getFavoritesFlow()

    suspend fun addFavorite(itemId: Int, name: String, imageUrl: String, type: String, url: String, category: String, streamType: String) {
        val id = "${type}_${itemId}"
        val entity = FavoriteEntity(
            id = id,
            itemId = itemId,
            name = name,
            imageUrl = imageUrl,
            type = type,
            streamUrl = url,
            streamType = streamType,
            category = category
        )
        tvDao.insertFavorite(entity)
    }

    suspend fun removeFavorite(itemId: Int, type: String) {
        val id = "${type}_${itemId}"
        tvDao.deleteFavoriteById(id)
    }

    fun isFavorite(itemId: Int, type: String): Flow<Boolean> {
        return tvDao.isFavoriteFlow("${type}_${itemId}")
    }

    suspend fun isFavoriteDirect(itemId: Int, type: String): Boolean {
        return tvDao.isFavoriteDirect("${type}_${itemId}")
    }

    // --- Recents Watch History ---
    val recentsFlow: Flow<List<RecentEntity>> = tvDao.getRecentsFlow()

    suspend fun addRecent(itemId: Int, name: String, imageUrl: String, type: String, url: String, category: String, streamType: String) {
        val id = "${type}_${itemId}"
        val entity = RecentEntity(
            id = id,
            itemId = itemId,
            name = name,
            imageUrl = imageUrl,
            type = type,
            streamUrl = url,
            streamType = streamType,
            category = category,
            timestamp = System.currentTimeMillis()
        )
        tvDao.insertRecent(entity)
    }

    // --- Category Listing ---
    fun getCategories(): Flow<List<Category>> = flow {
        // We use static categories as mandated by JioHotstar inspired genres
        val list = listOf(
            Category(1, "Live TV", "live-tv", "LiveTV"),
            Category(2, "Movies", "movies", "Movie"),
            Category(3, "Sports", "sports", "LiveTV"),
            Category(4, "News", "news", "LiveTV"),
            Category(5, "Entertainment", "entertainment", "LiveTV"),
            Category(6, "Kids", "kids", "LiveTV"),
            Category(7, "Music", "music", "LiveTV")
        )
        
        val url = getApiBaseUrl()
        if (url.isNotEmpty()) {
            try {
                val fullUrl = if (url.endsWith("/")) "${url}api/categories.json" else "$url/api/categories.json"
                val remoteList = apiService.getCategories(fullUrl)
                if (remoteList.isNotEmpty()) {
                    emit(remoteList)
                    return@flow
                }
            } catch (e: Exception) {
                Log.e("TvRepository", "Error loading categories: ${e.message}")
            }
        }
        emit(list)
    }.flowOn(Dispatchers.IO)

    // --- Channels Caching & Loading ---
    val cachedChannelsFlow: Flow<List<Channel>> = tvDao.getCachedChannelsFlow().map { list ->
        list.map {
            Channel(
                id = it.id,
                name = it.name,
                description = it.description,
                logo_url = it.logoUrl,
                stream_type = it.streamType,
                stream_url = it.streamUrl,
                drm_key_id = it.drmKeyId,
                drm_key = it.drmKey,
                category = it.category,
                status = it.status
            )
        }
    }

    suspend fun refreshChannels(): Result<Unit> = withContext(Dispatchers.IO) {
        val hasSeededAnas = prefs.getBoolean("seeded_v5_anas_data", false)
        if (!hasSeededAnas) {
            tvDao.clearChannelsCache()
            tvDao.clearMoviesCache()
            prefs.edit().putBoolean("seeded_v5_anas_data", true).apply()
        }

        val url = getApiBaseUrl()
        if (url.isNotEmpty()) {
            try {
                val fullUrl = if (url.endsWith("/")) "${url}api/channels.json" else "$url/api/channels.json"
                val remoteList = apiService.getChannels(fullUrl)
                if (remoteList.isNotEmpty()) {
                    tvDao.clearChannelsCache()
                    tvDao.insertChannels(remoteList.map {
                        CachedChannelEntity(
                            id = it.id,
                            name = it.name,
                            description = it.description,
                            logoUrl = it.logo_url,
                            streamType = it.stream_type,
                            streamUrl = it.stream_url,
                            drmKeyId = it.drm_key_id,
                            drmKey = it.drm_key,
                            category = it.category,
                            status = it.status
                        )
                    })
                    return@withContext Result.success(Unit)
                }
            } catch (e: Exception) {
                Log.e("TvRepository", "Error syncing channels: ${e.message}")
                return@withContext Result.failure(e)
            }
        }

        // Generate Default Seed Data on first launch if cache is empty
        val currentCache = tvDao.getCachedChannelsList()
        if (currentCache.isEmpty()) {
            val seed = getSeedChannels()
            tvDao.insertChannels(seed.map {
                CachedChannelEntity(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    logoUrl = it.logo_url,
                    streamType = it.stream_type,
                    streamUrl = it.stream_url,
                    drmKeyId = it.drm_key_id,
                    drmKey = it.drm_key,
                    category = it.category,
                    status = it.status
                )
            })
        }
        Result.success(Unit)
    }

    // --- Movies Caching & Loading ---
    val cachedMoviesFlow: Flow<List<Movie>> = tvDao.getCachedMoviesFlow().map { list ->
        list.map {
            Movie(
                id = it.id,
                name = it.name,
                description = it.description,
                poster_url = it.posterUrl,
                video_url = it.videoUrl,
                format = it.format,
                category = it.category,
                release_year = it.releaseYear,
                status = it.status
            )
        }
    }

    suspend fun refreshMovies(): Result<Unit> = withContext(Dispatchers.IO) {
        val url = getApiBaseUrl()
        if (url.isNotEmpty()) {
            try {
                val fullUrl = if (url.endsWith("/")) "${url}api/movies.json" else "$url/api/movies.json"
                val remoteList = apiService.getMovies(fullUrl)
                if (remoteList.isNotEmpty()) {
                    tvDao.clearMoviesCache()
                    tvDao.insertMovies(remoteList.map {
                        CachedMovieEntity(
                            id = it.id,
                            name = it.name,
                            description = it.description,
                            posterUrl = it.poster_url,
                            videoUrl = it.video_url,
                            format = it.format,
                            category = it.category,
                            releaseYear = it.release_year,
                            status = it.status
                        )
                    })
                    return@withContext Result.success(Unit)
                }
            } catch (e: Exception) {
                Log.e("TvRepository", "Error syncing movies: ${e.message}")
                return@withContext Result.failure(e)
            }
        }

        // Generate default seed movies if empty
        val currentCache = tvDao.getCachedMoviesList()
        if (currentCache.isEmpty()) {
            val seed = getSeedMovies()
            tvDao.insertMovies(seed.map {
                CachedMovieEntity(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    posterUrl = it.poster_url,
                    videoUrl = it.video_url,
                    format = it.format,
                    category = it.category,
                    releaseYear = it.release_year,
                    status = it.status
                )
            })
        }
        Result.success(Unit)
    }

    // --- Dynamic Banners ---
    fun getBanners(): Flow<List<Banner>> = flow {
        val url = getApiBaseUrl()
        if (url.isNotEmpty()) {
            try {
                val fullUrl = if (url.endsWith("/")) "${url}api/banner.json" else "$url/api/banner.json"
                val remoteList = apiService.getBanners(fullUrl)
                if (remoteList.isNotEmpty()) {
                    emit(remoteList)
                    return@flow
                }
            } catch (e: Exception) {
                Log.e("TvRepository", "Error loading banners: ${e.message}")
            }
        }
        // Emit high quality seed banners
        emit(getSeedBanners())
    }.flowOn(Dispatchers.IO)


    // --- Seed Datasets ---
    private fun getSeedChannels(): List<Channel> {
        return listOf(
            Channel(
                id = 1,
                name = "Asianet News",
                description = "Asianet News is a leading Malayalam news channel, offering the latest news updates, political discussions, and breaking stories from Kerala and around the globe.",
                logo_url = "https://mohammedanas927.github.io/Images/Asianet.png",
                stream_type = "HLS",
                stream_url = "https://amg13737-amg13737c1-amgplt0016.playout.now3.amagi.tv/playlist/amg13737-amg13737c1-amgplt0016/playlist.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "News",
                status = "Active"
            ),
            Channel(
                id = 2,
                name = "Shinchan Tamil",
                description = "Watch your favorite mischievous kid Shinchan and his family on hilarious adventures in Tamil. Non-stop entertainment for children of all ages.",
                logo_url = "https://mohammedanas927.github.io/Images/Shinchan.jpg",
                stream_type = "HLS",
                stream_url = "https://hls.mohammedanas18745.workers.dev/live/index.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Kids",
                status = "Active"
            ),
            Channel(
                id = 3,
                name = "Mazhavil Manorama SD",
                description = "Mazhavil Manorama is a leading Malayalam entertainment channel known for high-production dramas, reality TV programs, and blockbuster cinema.",
                logo_url = "https://mohammedanas927.github.io/Images/MazhavilManoramaSD.jpg",
                stream_type = "HLS",
                stream_url = "https://yuppmedtaorire.akamaized.net/v1/master/a0d007312bfd99c47f76b77ae26b1ccdaae76cb1/mazhavilmanorama_nim_https/050522/mazhavilmanorama/playlist.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Malayalam",
                status = "Active"
            ),
            Channel(
                id = 4,
                name = "Manorama News",
                description = "Manorama News delivers up-to-the-minute news coverage, debates, and analytical talk shows. Stay informed with credible journalism in Malayalam.",
                logo_url = "https://mohammedanas927.github.io/Images/ManoramaNews.jpg",
                stream_type = "HLS",
                stream_url = "https://mmtvnews1.akamaized.net/v1/master/673630b269b766886555eebfddd4f27f3de3ab50/mmtvNewsCampaign1/index.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "News",
                status = "Active"
            ),
            Channel(
                id = 5,
                name = "Mazhavil Manorama HD",
                description = "Enjoy Mazhavil Manorama in crystal-clear High Definition. Premium serials, blockbuster movies, and top-tier reality programs at their best visual quality.",
                logo_url = "https://mohammedanas927.github.io/Images/mazhavilmanoramahd.jpg",
                stream_type = "HLS",
                stream_url = "https://cdn-7.pishow.tv/live/1129/master.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Malayalam",
                status = "Active"
            ),
            Channel(
                id = 6,
                name = "Safari TV",
                description = "Safari TV is a unique exploration and travel channel in Malayalam, bringing you the wonders of history, geography, and world cultures through visual diaries.",
                logo_url = "https://mohammedanas927.github.io/Images/Safari.png",
                stream_type = "HLS",
                stream_url = "https://j78dp346yq5r-hls-live.5centscdn.com/safari/live.stream/playlist.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Malayalam",
                status = "Active"
            ),
            Channel(
                id = 7,
                name = "Kairali News",
                description = "Kairali News is a leading Malayalam news channel, offering credible news reporting, political analyses, and round-the-clock news flashes.",
                logo_url = "https://mohammedanas927.github.io/Images/KairaliNews.png",
                stream_type = "HLS",
                stream_url = "https://cdn-3.pishow.tv/live/1469/master.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "News",
                status = "Active"
            ),
            Channel(
                id = 8,
                name = "Kairali We",
                description = "Kairali We is a youth-centric entertainment channel from Kairali TV network, bringing comedy, music, lifestyle, and modern serials.",
                logo_url = "https://mohammedanas927.github.io/Images/kairaliWe.jpg",
                stream_type = "HLS",
                stream_url = "https://cdn-3.pishow.tv/live/1530/master.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Malayalam",
                status = "Active"
            ),
            Channel(
                id = 9,
                name = "Media One News",
                description = "Media One is a popular Malayalam news broadcasting channel covering debates, human interest journalism, national highlights, and global reports.",
                logo_url = "https://mohammedanas927.github.io/Images/MediaOne.jpg",
                stream_type = "HLS",
                stream_url = "https://cdn-3.pishow.tv/live/1481/master.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "News",
                status = "Active"
            ),
            Channel(
                id = 11,
                name = "Star Sports 1 HD",
                description = "Star Sports 1 HD brings live cricket, football, kabaddi, tennis, and other major sporting events in high-definition quality.",
                logo_url = "https://raw.githubusercontent.com/Mohammedanas927/Live/refs/heads/main/assets/StarSports1HD.jpg",
                stream_type = "HLS",
                stream_url = "https://tvsen7.aynaott.com/sspts1/index.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Sports",
                status = "Active"
            ),
            Channel(
                id = 12,
                name = "Star Sports 2 HD",
                description = "Star Sports 2 HD offers live coverage of international and domestic sports including cricket, football, motorsports, and more in HD.",
                logo_url = "https://github.com/Mohammedanas927/Live/blob/main/assets/Starsports2HD.jpg?raw=true",
                stream_type = "HLS",
                stream_url = "https://tvsen7.aynaott.com/ssport2hd/mono.m3u8",
                drm_key_id = null,
                drm_key = null,
                category = "Sports",
                status = "Active"
            )
        )
    }

    private fun getSeedMovies(): List<Movie> {
        return listOf(
            Movie(
                id = 10,
                name = "Karuppu Tamil 2026",
                description = "Karuppu (கருப்பு) is a Tamil action drama film that shows the story of a strong hero who fights against injustice in a village. The film focuses on themes like justice, power, and protecting innocent people.",
                poster_url = "https://c.saavncdn.com/199/Verappa-From-Karuppu-Tamil-2025-20250724002422-500x500.jpg",
                video_url = "https://s34.cdnserver04.xyz/Karuppu_2026_HQ_PreDVD_(v2)_1080p_HD.mp4",
                format = "MP4",
                category = "Movies",
                release_year = 2026,
                status = "Active"
            )
        )
    }

    private fun getSeedBanners(): List<Banner> {
        return listOf(
            Banner(
                id = 1,
                title = "Star Sports 1 Live Action",
                subtitle = "Stream live international cricket matches, kabaddi and football live on Star Sports.",
                image_url = "https://raw.githubusercontent.com/Mohammedanas927/Live/refs/heads/main/assets/StarSports1HD.jpg",
                action_type = "Channel",
                action_id = 11,
                external_url = null
            ),
            Banner(
                id = 2,
                title = "Karuppu Action Drama 2026",
                subtitle = "Watch the blockbuster hit 'Karuppu (கருப்பு)' featuring highly fast-paced village defense saga.",
                image_url = "https://c.saavncdn.com/199/Verappa-From-Karuppu-Tamil-2025-20250724002422-500x500.jpg",
                action_type = "Movie",
                action_id = 10,
                external_url = null
            )
        )
    }
}
