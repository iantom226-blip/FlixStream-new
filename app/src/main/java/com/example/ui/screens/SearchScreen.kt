package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.BuiltInCatalog
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceElevated
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.tv.tvFocusHighlight
import com.example.ui.viewmodel.UiState

@Composable
fun SearchScreen(
    query: String,
    mediaTypeFilter: MediaType?,
    searchResults: UiState<List<MediaItem>>,
    isTv: Boolean = false,
    onQueryChange: (String) -> Unit,
    onFilterChange: (MediaType?) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalPad = if (isTv) 32.dp else 16.dp
    val minCellSize = if (isTv) 160.dp else 140.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding()
            .padding(top = if (isTv) 24.dp else 16.dp)
    ) {
        Text(
            text = stringResource(id = R.string.nav_search),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = horizontalPad)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(id = R.string.search_placeholder),
                    color = TextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextSecondary
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CinemaSurface,
                unfocusedContainerColor = CinemaSurface,
                focusedBorderColor = CrimsonPrimary,
                unfocusedBorderColor = OutlineSubtle,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
                .testTag("search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = horizontalPad)
        ) {
            listOf(
                null to "All",
                MediaType.MOVIE to "Movies",
                MediaType.TV to "TV Shows"
            ).forEach { (type, label) ->
                val selected = mediaTypeFilter == type
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(type) },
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

        Spacer(modifier = Modifier.height(12.dp))

        if (query.isBlank()) {
            val suggestions = BuiltInCatalog.items.filter {
                mediaTypeFilter == null || it.mediaType == mediaTypeFilter
            }
            SectionHeader(
                title = "Popular Searches",
                modifier = Modifier.padding(horizontal = horizontalPad, vertical = 6.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = minCellSize),
                contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(suggestions, key = { it.mediaKey }) { item ->
                    PosterCard(item = item, onClick = { onOpenDetails(item) })
                }
            }
        } else {
            when (searchResults) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CrimsonPrimary)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = searchResults.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                }

                is UiState.Success -> {
                    if (searchResults.data.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(id = R.string.empty_search_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(id = R.string.empty_search_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = minCellSize),
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(searchResults.data, key = { it.mediaKey }) { item ->
                                PosterCard(item = item, onClick = { onOpenDetails(item) })
                            }
                        }
                    }
                }
            }
        }
    }
}
