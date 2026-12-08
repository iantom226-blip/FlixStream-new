package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.Top10RankedCard
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceElevated
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldBadge
import com.example.ui.theme.GoldRating
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary
import com.example.ui.tv.tvFocusHighlight
import com.example.ui.viewmodel.HomeFeedState
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun HomeScreen(
    homeState: UiState<HomeFeedState>,
    watchlistState: UiState<List<WatchlistItem>>,
    watchHistoryState: UiState<List<WatchHistoryItem>>,
    isTv: Boolean = false,
    onRetry: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem, Boolean) -> Unit,
    onSelectGenre: (Int) -> Unit,
    onSelectMediaType: (MediaType?) -> Unit,
    onRemoveHistory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val savedKeys = (watchlistState as? UiState.Success)?.data
        ?.map { it.id }
        ?.toSet()
        ?: emptySet()

    val historyItems = (watchHistoryState as? UiState.Success)?.data.orEmpty()
    val horizontalPad = if (isTv) 32.dp else 16.dp
    val cardWidth = if (isTv) 160.dp else 134.dp

    when (homeState) {
        is UiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(CinemaObsidian),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CrimsonPrimary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(CinemaObsidian)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = homeState.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry")
                    }
                }
            }
        }

        is UiState.Success -> {
            val state = homeState.data
            val catalog = state.catalog
            val featuredPool = remember(catalog.trending, catalog.hero) {
                catalog.trending.filter { !it.backdropPath.isNullOrBlank() }.take(6)
                    .ifEmpty { listOfNotNull(catalog.hero) }
            }
            var featuredIndex by remember(featuredPool.size) { mutableIntStateOf(0) }
            val activeHero = featuredPool.getOrNull(featuredIndex) ?: catalog.hero

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(CinemaObsidian),
                contentPadding = PaddingValues(bottom = if (isTv) 40.dp else 28.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 28.dp else 24.dp)
            ) {
                // Hero Showcase Banner (supports TV Spotlight carousel cycling + D-pad focus)
                if (activeHero != null) {
                    item(key = "hero") {
                        HeroShowcaseBanner(
                            hero = activeHero,
                            isTv = isTv,
                            canCycle = featuredPool.size > 1,
                            isLiveTmdb = catalog.isLiveTmdb,
                            isSaved = activeHero.mediaKey in savedKeys,
                            onPreviousHero = {
                                featuredIndex = if (featuredIndex == 0) featuredPool.lastIndex else featuredIndex - 1
                            },
                            onNextHero = {
                                featuredIndex = (featuredIndex + 1) % featuredPool.size
                            },
                            onOpenSearch = onOpenSearch,
                            onOpenDetails = { onOpenDetails(activeHero) },
                            onToggleWatchlist = {
                                onToggleWatchlist(activeHero, activeHero.mediaKey in savedKeys)
                            }
                        )
                    }
                }

                // Media Type + Genre Filter Chips
                item(key = "filters") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = horizontalPad)
                        ) {
                            listOf(
                                null to "All",
                                MediaType.MOVIE to "Movies",
                                MediaType.TV to "TV Shows"
                            ).forEach { (type, label) ->
                                val selected = state.selectedMediaType == type
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectMediaType(type) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = CinemaSurfaceElevated,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = OutlineSubtle
                                    ),
                                    modifier = Modifier.tvFocusHighlight(
                                        shape = RoundedCornerShape(8.dp),
                                        focusedScale = 1.04f
                                    )
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(catalog.genres, key = { it.id }) { genre ->
                                val selected = state.selectedGenreId == genre.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectGenre(genre.id) },
                                    label = { Text(genre.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = CinemaObsidian,
                                        containerColor = CinemaSurface,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = OutlineSubtle
                                    ),
                                    modifier = Modifier.tvFocusHighlight(
                                        shape = RoundedCornerShape(8.dp),
                                        focusedScale = 1.04f
                                    )
                                )
                            }
                        }
                    }
                }

                // Genre Filtered Results Row if a genre is active
                if (state.selectedGenreId != 0) {
                    val activeGenreName = catalog.genres
                        .firstOrNull { it.id == state.selectedGenreId }?.name ?: "Filtered"
                    item(key = "genre_results") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = "$activeGenreName Picks",
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            if (state.isFilteringGenre) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = CrimsonPrimary)
                                }
                            } else {
                                MediaHorizontalRow(
                                    items = state.genreItems,
                                    horizontalPad = horizontalPad,
                                    cardWidth = cardWidth,
                                    onItemClick = onOpenDetails
                                )
                            }
                        }
                    }
                }

                // Continue Watching
                if (historyItems.isNotEmpty()) {
                    item(key = "continue_watching") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(id = R.string.section_continue_watching),
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizontalPad),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(historyItems, key = { it.id }) { entry ->
                                    ContinueWatchingCard(
                                        entry = entry,
                                        onClick = { onOpenDetails(entry.toMediaItem()) },
                                        onRemove = { onRemoveHistory(entry.id) },
                                        modifier = Modifier.width(if (isTv) 272.dp else 236.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Top 10 Trending
                val filteredTop10 = catalog.top10.filterByType(state.selectedMediaType)
                if (filteredTop10.isNotEmpty()) {
                    item(key = "top_10") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(id = R.string.section_top_10),
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizontalPad),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                itemsIndexed(filteredTop10, key = { _, item -> "top10_${item.mediaKey}" }) { index, item ->
                                    Top10RankedCard(
                                        rank = index + 1,
                                        item = item,
                                        onClick = { onOpenDetails(item) },
                                        modifier = Modifier.width(if (isTv) 184.dp else 156.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Trending Now
                val filteredTrending = catalog.trending.filterByType(state.selectedMediaType)
                if (filteredTrending.isNotEmpty()) {
                    item(key = "trending") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(id = R.string.section_trending),
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            MediaHorizontalRow(
                                items = filteredTrending,
                                horizontalPad = horizontalPad,
                                cardWidth = cardWidth,
                                onItemClick = onOpenDetails
                            )
                        }
                    }
                }

                // New Releases
                val filteredNew = catalog.newReleases.filterByType(state.selectedMediaType)
                if (filteredNew.isNotEmpty()) {
                    item(key = "new_releases") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(id = R.string.section_new_releases),
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            MediaHorizontalRow(
                                items = filteredNew,
                                horizontalPad = horizontalPad,
                                cardWidth = cardWidth,
                                onItemClick = onOpenDetails
                            )
                        }
                    }
                }

                // Popular Movies
                if (state.selectedMediaType == null || state.selectedMediaType == MediaType.MOVIE) {
                    item(key = "popular_movies") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(id = R.string.section_popular_movies),
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            MediaHorizontalRow(
                                items = catalog.popularMovies,
                                horizontalPad = horizontalPad,
                                cardWidth = cardWidth,
                                onItemClick = onOpenDetails
                            )
                        }
                    }
                }

                // Popular TV Series
                if (state.selectedMediaType == null || state.selectedMediaType == MediaType.TV) {
                    item(key = "popular_tv") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(id = R.string.section_popular_tv),
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            MediaHorizontalRow(
                                items = catalog.popularTv,
                                horizontalPad = horizontalPad,
                                cardWidth = cardWidth,
                                onItemClick = onOpenDetails
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroShowcaseBanner(
    hero: MediaItem,
    isTv: Boolean,
    canCycle: Boolean,
    isLiveTmdb: Boolean,
    isSaved: Boolean,
    onPreviousHero: () -> Unit,
    onNextHero: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleWatchlist: () -> Unit
) {
    val horizontalPad = if (isTv) 32.dp else 16.dp
    val detailsFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isTv) {
        if (isTv) {
            runCatching { detailsFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTv) 390.dp else 450.dp)
            .clickable(onClick = onOpenDetails)
            .testTag("hero_banner_${hero.mediaKey}")
    ) {
        AsyncImage(
            model = hero.fullBackdropUrl("w1280"),
            contentDescription = hero.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Top & Bottom + Left-to-Right Scrim for TV widescreen readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CinemaObsidian.copy(alpha = 0.65f),
                            Color.Transparent,
                            CinemaObsidian.copy(alpha = 0.80f),
                            CinemaObsidian
                        )
                    )
                )
        )
        if (isTv) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                CinemaObsidian.copy(alpha = 0.88f),
                                CinemaObsidian.copy(alpha = 0.40f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Brand Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = horizontalPad, vertical = if (isTv) 20.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CrimsonPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = if (isLiveTmdb) EmeraldBadge.copy(alpha = 0.18f) else CinemaSurfaceElevated.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(
                        0.5.dp,
                        if (isLiveTmdb) EmeraldBadge.copy(alpha = 0.6f) else OutlineSubtle
                    )
                ) {
                    Text(
                        text = if (isLiveTmdb) "LIVE TMDB" else "CATALOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLiveTmdb) EmeraldBadge else TextSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isTv && canCycle) {
                    IconButton(
                        onClick = onPreviousHero,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous featured",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onNextHero,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next featured",
                            tint = Color.White
                        )
                    }
                }
                if (!isTv) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Bottom Hero Title + Actions
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = if (isTv) 620.dp else 720.dp)
                .padding(horizontal = horizontalPad, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = CrimsonPrimary,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "FEATURED",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (hero.voteAverage > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = GoldRating,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", hero.voteAverage),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (hero.releaseYear.isNotBlank()) {
                    Text(
                        text = "• ${hero.releaseYear}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                if (hero.genreLabel.isNotBlank()) {
                    Text(
                        text = "• ${hero.genreLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = hero.title,
                style = if (isTv) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = hero.overview,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = if (isTv) 3 else 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onOpenDetails,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .then(if (isTv) Modifier else Modifier.weight(1f))
                        .height(48.dp)
                        .focusRequester(detailsFocusRequester)
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        .testTag("hero_details_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Watch & Details",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onToggleWatchlist,
                    border = BorderStroke(1.dp, OutlineSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CinemaSurface.copy(alpha = 0.85f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        .testTag("hero_watchlist_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            id = if (isSaved) R.string.action_in_my_list else R.string.action_my_list
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaHorizontalRow(
    items: List<MediaItem>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    cardWidth: androidx.compose.ui.unit.Dp,
    onItemClick: (MediaItem) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = horizontalPad),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items, key = { it.mediaKey }) { item ->
            PosterCard(
                item = item,
                onClick = { onItemClick(item) },
                modifier = Modifier.width(cardWidth)
            )
        }
    }
}

private fun List<MediaItem>.filterByType(mediaType: MediaType?): List<MediaItem> =
    if (mediaType == null) this else filter { it.mediaType == mediaType }
