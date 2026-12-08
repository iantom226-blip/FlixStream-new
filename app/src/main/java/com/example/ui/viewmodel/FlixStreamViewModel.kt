package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.example.data.repository.CatalogRepository
import com.example.data.repository.HomeCatalogData
import com.example.data.repository.UserLibraryRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class HomeFeedState(
    val catalog: HomeCatalogData,
    val selectedGenreId: Int = 0,
    val selectedMediaType: MediaType? = null,
    val genreItems: List<MediaItem> = emptyList(),
    val isFilteringGenre: Boolean = false
)

@OptIn(FlowPreview::class)
class FlixStreamViewModel(
    private val catalogRepository: CatalogRepository,
    private val libraryRepository: UserLibraryRepository,
    val currentUserId: String
) : ViewModel() {

    private val _homeState = MutableStateFlow<UiState<HomeFeedState>>(UiState.Loading)
    val homeState: StateFlow<UiState<HomeFeedState>> = _homeState.asStateFlow()

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> =
        libraryRepository.observeWatchlist(currentUserId)
            .map<List<WatchlistItem>, UiState<List<WatchlistItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing watchlist", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load My List"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryItem>>> =
        libraryRepository.observeWatchHistory(currentUserId)
            .map<List<WatchHistoryItem>, UiState<List<WatchHistoryItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing watch history", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load Continue Watching"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchTypeFilter = MutableStateFlow<MediaType?>(null)
    val searchTypeFilter: StateFlow<MediaType?> = _searchTypeFilter.asStateFlow()

    private val _searchResults = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Success(emptyList()))
    val searchResults: StateFlow<UiState<List<MediaItem>>> = _searchResults.asStateFlow()

    private val _detailsState = MutableStateFlow<UiState<MediaDetail>>(UiState.Loading)
    val detailsState: StateFlow<UiState<MediaDetail>> = _detailsState.asStateFlow()

    private val _selectedSeason = MutableStateFlow(1)
    val selectedSeason: StateFlow<Int> = _selectedSeason.asStateFlow()

    private val _episodesState = MutableStateFlow<UiState<List<EpisodeItem>>>(UiState.Loading)
    val episodesState: StateFlow<UiState<List<EpisodeItem>>> = _episodesState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        loadHome()
        observeSearchInputs()
    }

    fun loadHome() {
        viewModelScope.launch {
            _homeState.value = UiState.Loading
            try {
                val catalog = catalogRepository.loadHomeCatalog()
                _homeState.value = UiState.Success(
                    HomeFeedState(catalog = catalog)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _homeState.value = UiState.Error(e.localizedMessage ?: "Failed to load catalog")
            }
        }
    }

    fun selectGenre(genreId: Int) {
        val current = (_homeState.value as? UiState.Success)?.data ?: return
        _homeState.value = UiState.Success(
            current.copy(selectedGenreId = genreId, isFilteringGenre = genreId != 0)
        )
        if (genreId == 0) {
            _homeState.value = UiState.Success(
                current.copy(selectedGenreId = 0, genreItems = emptyList(), isFilteringGenre = false)
            )
            return
        }
        viewModelScope.launch {
            try {
                val filtered = catalogRepository.discoverByGenre(genreId, current.selectedMediaType)
                val latest = (_homeState.value as? UiState.Success)?.data ?: return@launch
                if (latest.selectedGenreId == genreId) {
                    _homeState.value = UiState.Success(
                        latest.copy(genreItems = filtered, isFilteringGenre = false)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                val latest = (_homeState.value as? UiState.Success)?.data ?: return@launch
                _homeState.value = UiState.Success(latest.copy(isFilteringGenre = false))
            }
        }
    }

    fun selectMediaTypeFilter(mediaType: MediaType?) {
        val current = (_homeState.value as? UiState.Success)?.data ?: return
        _homeState.value = UiState.Success(current.copy(selectedMediaType = mediaType))
        if (current.selectedGenreId != 0) {
            selectGenre(current.selectedGenreId)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(mediaType: MediaType?) {
        _searchTypeFilter.value = mediaType
    }

    private fun observeSearchInputs() {
        viewModelScope.launch {
            combine(_searchQuery.debounce(300L), _searchTypeFilter) { query, filter ->
                query.trim() to filter
            }
                .distinctUntilChanged()
                .collect { (query, filter) ->
                    if (query.isEmpty()) {
                        _searchResults.value = UiState.Success(emptyList())
                    } else {
                        _searchResults.value = UiState.Loading
                        try {
                            val results = catalogRepository.search(query, filter)
                            _searchResults.value = UiState.Success(results)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            _searchResults.value = UiState.Error(e.localizedMessage ?: "Search failed")
                        }
                    }
                }
        }
    }

    fun openDetails(tmdbId: Int, mediaType: MediaType) {
        viewModelScope.launch {
            _detailsState.value = UiState.Loading
            _episodesState.value = UiState.Loading
            try {
                val detail = catalogRepository.getMediaDetail(tmdbId, mediaType)
                _detailsState.value = UiState.Success(detail)
                if (mediaType == MediaType.TV) {
                    val defaultSeason = detail.seasons.firstOrNull()?.seasonNumber ?: 1
                    _selectedSeason.value = defaultSeason
                    loadSeasonEpisodes(tmdbId, defaultSeason)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _detailsState.value = UiState.Error(e.localizedMessage ?: "Failed to load details")
            }
        }
    }

    fun selectSeason(tmdbId: Int, seasonNumber: Int) {
        _selectedSeason.value = seasonNumber
        viewModelScope.launch {
            loadSeasonEpisodes(tmdbId, seasonNumber)
        }
    }

    private suspend fun loadSeasonEpisodes(tmdbId: Int, seasonNumber: Int) {
        _episodesState.value = UiState.Loading
        try {
            val episodes = catalogRepository.getSeasonEpisodes(tmdbId, seasonNumber)
            _episodesState.value = UiState.Success(episodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _episodesState.value = UiState.Error(e.localizedMessage ?: "Failed to load episodes")
        }
    }

    fun toggleWatchlist(item: MediaItem, isCurrentlySaved: Boolean) {
        viewModelScope.launch {
            val result = libraryRepository.toggleWatchlist(currentUserId, item, isCurrentlySaved)
            result.onSuccess { savedNow ->
                _snackbarEvents.tryEmit(
                    if (savedNow) "Added \"${item.title}\" to My List"
                    else "Removed \"${item.title}\" from My List"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not update My List")
            }
        }
    }

    fun recordPlayback(
        item: MediaItem,
        seasonNumber: Int = 0,
        episodeNumber: Int = 0,
        episodeTitle: String? = null,
        progressPercent: Int = 15
    ) {
        viewModelScope.launch {
            libraryRepository.recordWatchProgress(
                userId = currentUserId,
                item = item,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                episodeTitle = episodeTitle,
                progressPercent = progressPercent
            )
        }
    }

    fun removeFromContinueWatching(mediaKey: String) {
        viewModelScope.launch {
            libraryRepository.removeFromWatchHistory(currentUserId, mediaKey)
        }
    }

    private companion object {
        const val TAG = "FlixStreamVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
