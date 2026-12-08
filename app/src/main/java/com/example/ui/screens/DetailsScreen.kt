package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CastMember
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.WatchHistoryItem
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceElevated
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GoldRating
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.tv.tvFocusHighlight
import com.example.ui.viewmodel.UiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailsScreen(
    detailsState: UiState<MediaDetail>,
    selectedSeason: Int,
    episodesState: UiState<List<EpisodeItem>>,
    isInWatchlist: Boolean,
    resumeEntry: WatchHistoryItem?,
    isTv: Boolean = false,
    onBack: () -> Unit,
    onPlayMovieOrResume: (MediaDetail, Int, Int, String?) -> Unit,
    onToggleWatchlist: (MediaItem, Boolean) -> Unit,
    onSelectSeason: (Int, Int) -> Unit,
    onPlayEpisode: (MediaDetail, EpisodeItem) -> Unit,
    onOpenRecommendation: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalPad = if (isTv) 48.dp else 16.dp
    val playFocusRequester = remember { FocusRequester() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian)
    ) {
        when (detailsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CrimsonPrimary)
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = detailsState.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBack,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text(stringResource(id = R.string.action_back))
                    }
                }
            }

            is UiState.Success -> {
                val detail = detailsState.data
                val item = detail.item
                val resumeSeason = resumeEntry?.seasonNumber?.toInt()?.takeIf { it > 0 } ?: 1
                val resumeEpisode = resumeEntry?.episodeNumber?.toInt()?.takeIf { it > 0 } ?: 1

                LaunchedEffect(isTv, item.mediaKey) {
                    if (isTv) {
                        runCatching { playFocusRequester.requestFocus() }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Backdrop + Header
                    item(key = "details_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTv) 360.dp else 320.dp)
                        ) {
                            AsyncImage(
                                model = item.fullBackdropUrl("w1280"),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                CinemaObsidian.copy(alpha = 0.5f),
                                                Color.Transparent,
                                                CinemaObsidian.copy(alpha = 0.85f),
                                                CinemaObsidian
                                            )
                                        )
                                    )
                            )

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalPad, vertical = 8.dp)
                            ) {
                                AsyncImage(
                                    model = item.fullPosterUrl("w342"),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(if (isTv) 132.dp else 104.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CinemaSurfaceElevated)
                                        .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
                                )

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = if (isTv) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (detail.tagline.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = detail.tagline,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (item.voteAverage > 0.0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = GoldRating,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", item.voteAverage),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        if (item.releaseYear.isNotBlank()) {
                                            Text(
                                                text = item.releaseYear,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                        val durationText = when {
                                            item.mediaType == MediaType.TV && (detail.numberOfSeasons ?: 0) > 0 ->
                                                "${detail.numberOfSeasons} Season${if ((detail.numberOfSeasons ?: 1) > 1) "s" else ""}"
                                            (detail.runtimeMinutes ?: 0) > 0 -> "${detail.runtimeMinutes}m"
                                            else -> null
                                        }
                                        if (durationText != null) {
                                            Text(
                                                text = "• $durationText",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary Play + My List Action Buttons
                    item(key = "details_actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        if (item.mediaType == MediaType.TV) {
                                            onPlayMovieOrResume(
                                                detail,
                                                resumeSeason,
                                                resumeEpisode,
                                                resumeEntry?.episodeTitle
                                            )
                                        } else {
                                            onPlayMovieOrResume(detail, 0, 0, null)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .then(if (isTv) Modifier.widthIn(min = 220.dp) else Modifier.weight(1f))
                                        .height(50.dp)
                                        .focusRequester(playFocusRequester)
                                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                        .testTag("details_play_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val playLabel = when {
                                        item.mediaType == MediaType.TV && resumeEntry != null && resumeEntry.seasonNumber > 0 ->
                                            "Resume S${resumeSeason} E${resumeEpisode}"
                                        item.mediaType == MediaType.TV -> "Play S1 E1"
                                        resumeEntry != null -> stringResource(id = R.string.action_resume)
                                        else -> stringResource(id = R.string.action_play)
                                    }
                                    Text(
                                        text = playLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onToggleWatchlist(item, isInWatchlist) },
                                    border = BorderStroke(1.dp, OutlineSubtle),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CinemaSurfaceElevated,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                        .testTag("details_watchlist_button")
                                ) {
                                    Icon(
                                        imageVector = if (isInWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(
                                            id = if (isInWatchlist) R.string.action_in_my_list else R.string.action_my_list
                                        ),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            if (detail.genres.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    detail.genres.forEach { genre ->
                                        Surface(
                                            color = CinemaSurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.5.dp, OutlineSubtle)
                                        ) {
                                            Text(
                                                text = genre.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (item.overview.isNotBlank()) {
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextSecondary,
                                    modifier = Modifier.widthIn(max = 820.dp)
                                )
                            }
                        }
                    }

                    // Cast
                    if (detail.cast.isNotEmpty()) {
                        item(key = "details_cast") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = stringResource(id = R.string.section_cast),
                                    modifier = Modifier.padding(horizontal = horizontalPad)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontalPad),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(detail.cast, key = { it.id }) { member ->
                                        CastAvatarCard(member = member)
                                    }
                                }
                            }
                        }
                    }

                    // Seasons & Episodes (TV Shows)
                    if (item.mediaType == MediaType.TV && detail.seasons.isNotEmpty()) {
                        item(key = "details_seasons") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = stringResource(id = R.string.section_episodes),
                                    modifier = Modifier.padding(horizontal = horizontalPad)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontalPad),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(detail.seasons, key = { it.seasonNumber }) { season ->
                                        val selected = season.seasonNumber == selectedSeason
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectSeason(item.tmdbId, season.seasonNumber) },
                                            label = { Text(season.name) },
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
                            }
                        }

                        when (episodesState) {
                            is UiState.Loading -> {
                                item(key = "episodes_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = CrimsonPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            is UiState.Error -> {
                                item(key = "episodes_error") {
                                    Text(
                                        text = episodesState.message,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = horizontalPad)
                                    )
                                }
                            }

                            is UiState.Success -> {
                                items(episodesState.data, key = { "ep_${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                                    EpisodeRowCard(
                                        episode = ep,
                                        onClick = { onPlayEpisode(detail, ep) },
                                        modifier = Modifier.padding(horizontal = horizontalPad)
                                    )
                                }
                            }
                        }
                    }

                    // Recommendations
                    if (detail.recommendations.isNotEmpty()) {
                        item(key = "details_recommendations") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = stringResource(id = R.string.section_recommendations),
                                    modifier = Modifier.padding(horizontal = horizontalPad)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontalPad),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(detail.recommendations, key = { "rec_${it.mediaKey}" }) { rec ->
                                        PosterCard(
                                            item = rec,
                                            onClick = { onOpenRecommendation(rec) },
                                            modifier = Modifier.width(if (isTv) 160.dp else 134.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Back Button (Top-Left)
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = if (isTv) 28.dp else 12.dp, vertical = 12.dp)
                .size(48.dp)
                .tvFocusHighlight(shape = CircleShape)
                .clip(CircleShape)
                .background(CinemaObsidian.copy(alpha = 0.72f))
                .align(Alignment.TopStart)
                .testTag("details_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.action_back),
                tint = Color.White
            )
        }
    }
}

@Composable
private fun CastAvatarCard(member: CastMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(86.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(CinemaSurfaceElevated)
                .border(1.dp, OutlineSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val url = member.fullProfileUrl()
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = member.name,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (member.character.isNotBlank()) {
            Text(
                text = member.character,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: EpisodeItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CinemaSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, OutlineSubtle),
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.02f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("episode_card_${episode.seasonNumber}_${episode.episodeNumber}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CinemaSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                val stillUrl = episode.fullStillUrl()
                if (stillUrl != null) {
                    AsyncImage(
                        model = stillUrl,
                        contentDescription = episode.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CinemaObsidian.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${episode.episodeNumber}. ${episode.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if ((episode.runtimeMinutes ?: 0) > 0) {
                    Text(
                        text = "${episode.runtimeMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                if (episode.overview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = episode.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
