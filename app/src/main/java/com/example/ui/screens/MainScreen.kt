package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.filled.Lock
import coil.compose.AsyncImage
import com.example.data.database.FavoriteEntity
import com.example.data.database.RecentEntity
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Channel
import com.example.data.model.Movie
import com.example.ui.viewmodel.TvViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    viewModel: TvViewModel,
    onPlayChannel: (Channel) -> Unit,
    onPlayMovie: (Movie) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val sleekPrimary = MaterialTheme.colorScheme.primary
    val sleekPrimaryContainer = MaterialTheme.colorScheme.primaryContainer
    val sleekUnselected = Color(0xFF64748B) // Slate-500 unselected state
    val barContainerColor = Color(0xFFF1F5F9) // Slate-100 container block for the sleek bar

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = barContainerColor,
                tonalElevation = 2.dp,
                modifier = Modifier.testTag("parent_bottom_navigation")
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = sleekPrimary,
                        selectedTextColor = sleekPrimary,
                        indicatorColor = sleekPrimaryContainer,
                        unselectedIconColor = sleekUnselected,
                        unselectedTextColor = sleekUnselected
                    ),
                    modifier = Modifier.testTag("home_tab")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
                    label = { Text("Search", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = sleekPrimary,
                        selectedTextColor = sleekPrimary,
                        indicatorColor = sleekPrimaryContainer,
                        unselectedIconColor = sleekUnselected,
                        unselectedTextColor = sleekUnselected
                    ),
                    modifier = Modifier.testTag("search_tab")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(imageVector = Icons.Default.Bookmark, contentDescription = "Watchlist") },
                    label = { Text("Watchlist", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = sleekPrimary,
                        selectedTextColor = sleekPrimary,
                        indicatorColor = sleekPrimaryContainer,
                        unselectedIconColor = sleekUnselected,
                        unselectedTextColor = sleekUnselected
                    ),
                    modifier = Modifier.testTag("watchlist_tab")
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background // SleekBackground Color(0xFFFDFBFF)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    viewModel = viewModel,
                    onPlayChannel = onPlayChannel,
                    onPlayMovie = onPlayMovie
                )
                1 -> SearchScreen(
                    viewModel = viewModel,
                    onPlayChannel = onPlayChannel,
                    onPlayMovie = onPlayMovie
                )
                2 -> WatchlistScreen(
                    viewModel = viewModel,
                    onPlayChannel = onPlayChannel,
                    onPlayMovie = onPlayMovie
                )
            }
        }
    }
}

// ---------------------- 1. HOME SCREEN ----------------------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: TvViewModel,
    onPlayChannel: (Channel) -> Unit,
    onPlayMovie: (Movie) -> Unit
) {
    val context = LocalContext.current
    val bannersState by viewModel.bannersState.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val recents by viewModel.recents.collectAsState()
    val channels by viewModel.filteredChannels.collectAsState()
    val movies by viewModel.filteredMovies.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    var logoClickCount by remember { mutableStateOf(0) }
    var lastLogoClickTime by remember { mutableStateOf(0L) }
    var showSecretAdminDialog by remember { mutableStateOf(false) }

    if (showSecretAdminDialog) {
        SecretAdminDialog(viewModel = viewModel, onDismiss = { showSecretAdminDialog = false })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_scrollable_container"),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // App header title inspired by JioHotstar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastLogoClickTime < 1500) {
                            logoClickCount++
                            if (logoClickCount >= 5) {
                                showSecretAdminDialog = true
                                logoClickCount = 0
                            }
                        } else {
                            logoClickCount = 1
                        }
                        lastLogoClickTime = now
                    }
                ) {
                    // Two-tone blue box icon matching HTML design:
                    // w-10 h-10 bg-[#D3E4FF] rounded-xl flex items-center justify-center
                    // w-6 h-6 bg-[#004A77] rounded-sm
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                            .align(Alignment.CenterVertically),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("TB", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Tamil Box",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "LIVE TV",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            lineHeight = 12.sp
                        )
                    }
                }

                // Dynamic live refresh badge styled as white border pill
                IconButton(
                    onClick = {
                        scope.launch {
                            isRefreshing = true
                            viewModel.refreshContent()
                            Toast.makeText(context, "Updating Channel list...", Toast.LENGTH_SHORT).show()
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White, CircleShape)
                        .border(BorderStroke(1.dp, Color(0xFFE2E8F0)), CircleShape)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = "Sync Streams",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Hero Banners Slider Carousel
        item {
            when (val state = bannersState) {
                is UiState.Success -> {
                    val banners = state.data
                    if (banners.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { banners.size })
                        Column(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                            HorizontalPager(
                                state = pagerState,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                pageSpacing = 12.dp,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val b = banners[page]
                                BannerSlideCard(banner = b, onClick = {
                                    if (b.action_type.equals("Channel", ignoreCase = true) && b.action_id != null) {
                                        // Reroutes play directly
                                        val target = channels.firstOrNull { it.id == b.action_id }
                                        if (target != null) {
                                            onPlayChannel(target)
                                        } else {
                                            Toast.makeText(context, "Streaming link offline.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else if (b.action_type.equals("Movie", ignoreCase = true) && b.action_id != null) {
                                        val target = movies.firstOrNull { it.id == b.action_id }
                                        if (target != null) {
                                            onPlayMovie(target)
                                        } else {
                                            Toast.makeText(context, "Movie link offline.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else if (!b.external_url.isNullOrEmpty()) {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(b.external_url))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            // Handle
                                        }
                                    }
                                })
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
                else -> {
                    // Banner placeholder skeleton
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.LightGray.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        // Categories Chips Horizontal Scroller
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // "All Collection" default optionchip
                item {
                    CategoryChip(
                        categoryName = "All Channels",
                        isSelected = selectedCategory == null,
                        onClick = { viewModel.selectCategory(null) }
                    )
                }
                items(categories) { cat ->
                    CategoryChip(
                        categoryName = cat.name,
                        isSelected = selectedCategory?.id == cat.id,
                        onClick = { viewModel.selectCategory(cat) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Recently Watched Section (Dynamic - client persistent state!)
        if (recents.isNotEmpty()) {
            item {
                Text(
                    text = "Recently Watched",
                    color = Color(0xFF1C1C1E),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(recents) { rec ->
                        RecentWatchCard(recent = rec, onClick = {
                            if (rec.type == "CHANNEL") {
                                onPlayChannel(
                                    Channel(
                                        id = rec.itemId,
                                        name = rec.name,
                                        description = "",
                                        logo_url = rec.imageUrl,
                                        stream_type = rec.streamType,
                                        stream_url = rec.streamUrl,
                                        drm_key_id = null,
                                        drm_key = null,
                                        category = rec.category,
                                        status = "Active"
                                    )
                                )
                            } else {
                                onPlayMovie(
                                    Movie(
                                        id = rec.itemId,
                                        name = rec.name,
                                        description = "",
                                        poster_url = rec.imageUrl,
                                        video_url = rec.streamUrl,
                                        format = rec.streamType,
                                        category = rec.category,
                                        release_year = 2026,
                                        status = "Active"
                                    )
                                )
                            }
                        })
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Live Channels horizontal gallery
        item {
            Text(
                text = if (selectedCategory != null) "${selectedCategory?.name} Channels" else "Tamil Live TV Channels",
                color = Color(0xFF1C1C1E),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (channels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No live channels matching filter.", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(channels) { ch ->
                        ChannelCard(channel = ch, onClick = { onPlayChannel(ch) })
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Movies VOD Section (Grid lists)
        item {
            Text(
                text = "Premium Video On Demand (VOD)",
                color = Color(0xFF1C1C1E),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (movies.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No movies available.", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(movies) { mv ->
                        MovieCard(movie = mv, onClick = { onPlayMovie(mv) })
                    }
                }
            }
        }
    }
}

// ---------------------- 2. SEARCH SCREEN ----------------------
@Composable
fun SearchScreen(
    viewModel: TvViewModel,
    onPlayChannel: (Channel) -> Unit,
    onPlayMovie: (Movie) -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val channels by viewModel.filteredChannels.collectAsState()
    val movies by viewModel.filteredMovies.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_container")
            .padding(top = 8.dp)
    ) {
        // Search text input field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            prefix = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            suffix = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = Color.Gray)
                    }
                }
            },
            placeholder = { Text("Search channel names, movies, or genres...", color = Color.Gray) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("search_text_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color(0xFFE2E8F0), // Slate-200
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            // Live TV results
            if (channels.isNotEmpty()) {
                item {
                    Text(
                        text = "Match Live TV CHs (${channels.size})",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
                items(channels) { ch ->
                    SearchItemChRow(channel = ch, onClick = { onPlayChannel(ch) })
                }
            }

            // Movie results
            if (movies.isNotEmpty()) {
                item {
                    Text(
                        text = "Match Movies (${movies.size})",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
                items(movies) { mv ->
                    SearchItemMvRow(movie = mv, onClick = { onPlayMovie(mv) })
                }
            }

            if (channels.isEmpty() && movies.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Find programs instantly.",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Type any keyword to filter current listings",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// ---------------------- 3. WATCHLIST / FAVORITES SCREEN ----------------------
@Composable
fun WatchlistScreen(
    viewModel: TvViewModel,
    onPlayChannel: (Channel) -> Unit,
    onPlayMovie: (Movie) -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("watchlist_container")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "My Watchlist",
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(text = "Uncompleted sessions and bookmarked streams", color = Color.Gray, fontSize = 12.sp)
            }
        }

        if (favorites.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    tint = Color.LightGray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Watchlist is currently empty",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap heart/bookmark button inside player to save here",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favorites) { fav ->
                    WatchlistItemRow(favorite = fav, onClick = {
                        if (fav.type == "CHANNEL") {
                            onPlayChannel(
                                Channel(
                                    id = fav.itemId,
                                    name = fav.name,
                                    description = "",
                                    logo_url = fav.imageUrl,
                                    stream_type = fav.streamType,
                                    stream_url = fav.streamUrl,
                                    drm_key_id = null,
                                    drm_key = null,
                                    category = fav.category,
                                    status = "Active"
                                )
                            )
                        } else {
                            onPlayMovie(
                                Movie(
                                    id = fav.itemId,
                                    name = fav.name,
                                    description = "",
                                    poster_url = fav.imageUrl,
                                    video_url = fav.streamUrl,
                                    format = fav.streamType,
                                    category = fav.category,
                                    release_year = 2026,
                                    status = "Active"
                                )
                            )
                        }
                    }, onRemove = {
                        viewModel.toggleFavorite(
                            itemId = fav.itemId,
                            name = fav.name,
                            imageUrl = fav.imageUrl,
                            type = fav.type,
                            url = fav.streamUrl,
                            category = fav.category,
                            streamType = fav.streamType
                        )
                    })
                }
            }
        }
    }
}

// ---------------------- 4. HOSTING SETTING CONFIGURATION SCREEN ----------------------
@Composable
fun HostingSetupScreen(viewModel: TvViewModel) {
    val apiBaseUrl by viewModel.apiBaseUrl.collectAsState()
    var baseInput by remember { mutableStateOf(apiBaseUrl) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_setup_container"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Link, contentDescription = null, tint = Color.White)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Server Configuration",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(text = "Connect Tamil Box Live to your PHP backend", color = Color.Gray, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "PHP Admin URL",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Provide the deployed URL of your server root or local IP address representing the generated endpoints.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = baseInput,
                        onValueChange = { baseInput = it },
                        placeholder = { Text("https://yourdomain.com/", color = Color.LightGray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color(0xFFE2E8F0), // Slate-200
                            focusedContainerColor = Color(0xFFF8FAFC), // Slate-50 background for matching HTML aesthetic
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            viewModel.updateApiUrl(baseInput.trim())
                            Toast.makeText(context, "Server Endpoint Configured!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("Connect and Synced Now", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Local Server Deployment Guide",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "1. Place root files (database.sql, Anas, upload, api) inside your web host (Apache/XAMPP).\n" +
                                "2. Admin URL: https://yourdomain.com/Anas\n" +
                                "3. Fill channels/movies inside the admin dashboard.\n" +
                                "4. Click \"Force Rebuild Static APIs\" inside dashboard.\n" +
                                "5. Link the backend here to fetch real-time updates.",
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}


// --- ------------------ INDIVIDUAL DISPLAY UI WIDGET CARDS ------------------ ---

@Composable
fun BannerSlideCard(banner: Banner, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = banner.image_url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )
            // Text Details
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        "PREMIER FEATURE",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = banner.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!banner.subtitle.isNullOrEmpty()) {
                    Text(
                        text = banner.subtitle,
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryChip(categoryName: String, isSelected: Boolean, onClick: () -> Unit) {
    val containerBg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF475569)
    val modifier = if (isSelected) {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerBg)
    } else {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerBg)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
    }

    Box(
        modifier = modifier
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = categoryName,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ChannelCard(channel: Channel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .height(130.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = channel.logo_url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF5F6F8))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = channel.name,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = channel.category ?: "Tamil TV",
                fontSize = 9.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MovieCard(movie: Movie, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(120.dp)
            .height(190.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AsyncImage(
                    model = movie.poster_url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Format badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = movie.format,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = movie.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "${movie.release_year}", fontSize = 9.sp, color = Color.Gray)
                    Text(text = movie.category ?: "VOD", fontSize = 9.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RecentWatchCard(recent: RecentEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(200.dp)
            .height(84.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = recent.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF5F6F8))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recent.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = recent.category,
                    fontSize = 10.sp,
                    color = Color.Gray
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(imageVector = Icons.Default.History, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(10.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(text = "Resume", fontSize = 9.sp, color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun SearchItemChRow(channel: Channel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = channel.logo_url,
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF5F6F8)),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = channel.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                Text(text = channel.category ?: "Live TV", fontSize = 11.sp, color = Color.Gray)
            }
            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun SearchItemMvRow(movie: Movie, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = movie.poster_url,
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF5F6F8)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = movie.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                Text(text = "${movie.release_year} • ${movie.category ?: "VOD"}", fontSize = 11.sp, color = Color.Gray)
            }
            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun WatchlistItemRow(favorite: FavoriteEntity, onClick: () -> Unit, onRemove: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = favorite.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF5F6F8)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = favorite.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${favorite.type} • ${favorite.category}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
            IconButton(onClick = onRemove) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Delete", tint = Color.LightGray)
            }
        }
    }
}

@Composable
fun SecretAdminDialog(
    viewModel: TvViewModel,
    onDismiss: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var loggedIn by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.85f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            if (!loggedIn) {
                // Secure Admin Login form
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Anas Administrator",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.Black
                    )
                    Text(
                        text = "Enter your admin credentials to access server setup",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; errorMsg = "" },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = "" },
                        label = { Text("Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = "Toggle password")
                            }
                        }
                    )

                    if (errorMsg.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMsg,
                            color = Color(0xFFBA1A1A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Cancel", color = Color.DarkGray, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (username.trim().lowercase() == "anas" && password == "Anas1810384") {
                                    loggedIn = true
                                } else {
                                    errorMsg = "Incorrect admin user or password"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Sign In", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Authorized Server Sync panel
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFE2E8F0), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("A", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Logged in as Anas", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 14.sp)
                        }
                        Button(
                            onClick = { loggedIn = false; username = ""; password = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Logout", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        HostingSetupScreen(viewModel = viewModel)
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
