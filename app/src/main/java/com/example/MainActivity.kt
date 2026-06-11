package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.media3.common.util.UnstableApi
import com.example.data.model.Channel
import com.example.data.model.Movie
import com.example.ui.player.TvPlayerView
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TvViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TvViewModel by viewModels()

    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var playingChannel by remember { mutableStateOf<Channel?>(null) }
                    var playingMovie by remember { mutableStateOf<Movie?>(null) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (playingChannel != null) {
                            val ch = playingChannel!!
                            
                            // Log inside recents database
                            viewModel.registerPlayback(
                                itemId = ch.id,
                                name = ch.name,
                                imageUrl = ch.logo_url,
                                type = "CHANNEL",
                                url = ch.stream_url,
                                category = ch.category ?: "Live TV",
                                streamType = ch.stream_type
                            )

                            TvPlayerView(
                                streamUrl = ch.stream_url,
                                streamType = ch.stream_type,
                                title = ch.name,
                                description = ch.description,
                                logoUrl = ch.logo_url,
                                drmKeyId = ch.drm_key_id,
                                drmKey = ch.drm_key,
                                isLive = true,
                                onBack = {
                                    playingChannel = null
                                    // Restore orientations
                                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                }
                            )
                        } else if (playingMovie != null) {
                            val mv = playingMovie!!

                            // Log inside recents database
                            viewModel.registerPlayback(
                                itemId = mv.id,
                                name = mv.name,
                                imageUrl = mv.poster_url,
                                type = "MOVIE",
                                url = mv.video_url,
                                category = mv.category ?: "Movies",
                                streamType = mv.format
                            )

                            TvPlayerView(
                                streamUrl = mv.video_url,
                                streamType = mv.format,
                                title = mv.name,
                                description = mv.description,
                                logoUrl = mv.poster_url,
                                drmKeyId = null,
                                drmKey = null,
                                isLive = false,
                                onBack = {
                                    playingMovie = null
                                    // Restore orientations
                                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                }
                            )
                        } else {
                            MainScreen(
                                viewModel = viewModel,
                                onPlayChannel = { playingChannel = it },
                                onPlayMovie = { playingMovie = it }
                            )
                        }
                    }
                }
            }
        }
    }
}
