package com.example.data.repository

import com.example.data.catalog.BuiltInCatalog
import com.example.data.model.CastMember
import com.example.data.model.EpisodeItem
import com.example.data.model.Genre
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SeasonSummary
import com.example.data.remote.TmdbApiService
import com.example.data.remote.TmdbClient
import com.example.data.remote.TmdbMediaDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class HomeCatalogData(
    val hero: MediaItem?,
    val trending: List<MediaItem>,
    val top10: List<MediaItem>,
    val newReleases: List<MediaItem>,
    val popularMovies: List<MediaItem>,
    val popularTv: List<MediaItem>,
    val genres: List<Genre>,
    val isLiveTmdb: Boolean
)

class CatalogRepository(
    private val api: TmdbApiService = TmdbClient.apiService
) {
    val isLiveTmdbEnabled: Boolean
        get() = TmdbClient.hasValidApiKey()

    suspend fun loadHomeCatalog(): HomeCatalogData = coroutineScope {
        if (!isLiveTmdbEnabled) {
            return@coroutineScope fallbackHomeCatalog()
        }

        try {
            val trendingDeferred = async { api.getTrendingAll() }
            val nowPlayingDeferred = async { api.getNowPlayingMovies() }
            val popularMoviesDeferred = async { api.getPopularMovies() }
            val popularTvDeferred = async { api.getPopularTv() }
            val movieGenresDeferred = async { api.getMovieGenres() }

            val trending = trendingDeferred.await().results
                .filter { it.mediaType == "movie" || it.mediaType == "tv" || it.title != null || it.name != null }
                .mapNotNull { it.toDomain() }
            val newReleases = nowPlayingDeferred.await().results.mapNotNull { it.toDomain(MediaType.MOVIE) }
            val movies = popularMoviesDeferred.await().results.mapNotNull { it.toDomain(MediaType.MOVIE) }
            val tvShows = popularTvDeferred.await().results.mapNotNull { it.toDomain(MediaType.TV) }

            val genresList = listOf(Genre(0, "All")) +
                movieGenresDeferred.await().genres.map { Genre(it.id, it.name) }

            val top10 = trending.take(10).ifEmpty { movies.take(10) }
            val hero = trending.firstOrNull { !it.backdropPath.isNullOrBlank() } ?: trending.firstOrNull()

            HomeCatalogData(
                hero = hero,
                trending = trending,
                top10 = top10,
                newReleases = newReleases,
                popularMovies = movies,
                popularTv = tvShows,
                genres = genresList,
                isLiveTmdb = true
            )
        } catch (_: Exception) {
            fallbackHomeCatalog()
        }
    }

    suspend fun discoverByGenre(genreId: Int, mediaType: MediaType?): List<MediaItem> {
        if (genreId == 0) {
            return when (mediaType) {
                MediaType.MOVIE -> BuiltInCatalog.movies
                MediaType.TV -> BuiltInCatalog.tvShows
                null -> BuiltInCatalog.items
            }
        }
        if (!isLiveTmdbEnabled) {
            return BuiltInCatalog.items.filter { item ->
                genreId in item.genreIds && (mediaType == null || item.mediaType == mediaType)
            }
        }
        return try {
            coroutineScope {
                when (mediaType) {
                    MediaType.MOVIE -> api.discoverMovies(genreId = genreId).results
                        .mapNotNull { it.toDomain(MediaType.MOVIE) }
                    MediaType.TV -> api.discoverTv(genreId = genreId).results
                        .mapNotNull { it.toDomain(MediaType.TV) }
                    null -> {
                        val moviesDef = async { api.discoverMovies(genreId = genreId) }
                        val tvDef = async { api.discoverTv(genreId = genreId) }
                        val combined = moviesDef.await().results.mapNotNull { it.toDomain(MediaType.MOVIE) } +
                            tvDef.await().results.mapNotNull { it.toDomain(MediaType.TV) }
                        combined.sortedByDescending { it.popularity }
                    }
                }
            }
        } catch (_: Exception) {
            BuiltInCatalog.items.filter { item ->
                genreId in item.genreIds && (mediaType == null || item.mediaType == mediaType)
            }
        }
    }

    suspend fun search(query: String, mediaTypeFilter: MediaType?): List<MediaItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (!isLiveTmdbEnabled) {
            return BuiltInCatalog.items.filter { item ->
                (mediaTypeFilter == null || item.mediaType == mediaTypeFilter) &&
                    (item.title.contains(trimmed, ignoreCase = true) ||
                        item.overview.contains(trimmed, ignoreCase = true) ||
                        item.genreLabel.contains(trimmed, ignoreCase = true))
            }
        }

        return try {
            api.searchMulti(trimmed).results
                .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                .mapNotNull { it.toDomain() }
                .filter { mediaTypeFilter == null || it.mediaType == mediaTypeFilter }
        } catch (_: Exception) {
            BuiltInCatalog.items.filter { item ->
                (mediaTypeFilter == null || item.mediaType == mediaTypeFilter) &&
                    item.title.contains(trimmed, ignoreCase = true)
            }
        }
    }

    suspend fun getMediaDetail(tmdbId: Int, mediaType: MediaType): MediaDetail {
        if (!isLiveTmdbEnabled) {
            return BuiltInCatalog.buildFallbackDetail(tmdbId, mediaType)
        }

        return try {
            when (mediaType) {
                MediaType.MOVIE -> {
                    val dto = api.getMovieDetail(tmdbId)
                    val genres = dto.genres.map { Genre(it.id, it.name) }
                    val item = MediaItem(
                        tmdbId = dto.id,
                        mediaType = MediaType.MOVIE,
                        title = dto.title,
                        overview = dto.overview.orEmpty(),
                        posterPath = dto.posterPath,
                        backdropPath = dto.backdropPath,
                        voteAverage = dto.voteAverage ?: 0.0,
                        releaseYear = dto.releaseDate?.take(4).orEmpty(),
                        genreIds = genres.map { it.id },
                        genreLabel = genres.take(2).joinToString(" • ") { it.name }
                    )
                    MediaDetail(
                        item = item,
                        tagline = dto.tagline.orEmpty(),
                        runtimeMinutes = dto.runtime,
                        numberOfSeasons = null,
                        status = dto.status.orEmpty(),
                        genres = genres,
                        cast = dto.credits?.cast.orEmpty().take(12).map {
                            CastMember(it.id, it.name, it.character.orEmpty(), it.profilePath)
                        },
                        seasons = emptyList(),
                        recommendations = dto.recommendations?.results.orEmpty()
                            .mapNotNull { it.toDomain(MediaType.MOVIE) }
                            .take(12)
                    )
                }

                MediaType.TV -> {
                    val dto = api.getTvDetail(tmdbId)
                    val genres = dto.genres.map { Genre(it.id, it.name) }
                    val item = MediaItem(
                        tmdbId = dto.id,
                        mediaType = MediaType.TV,
                        title = dto.name,
                        overview = dto.overview.orEmpty(),
                        posterPath = dto.posterPath,
                        backdropPath = dto.backdropPath,
                        voteAverage = dto.voteAverage ?: 0.0,
                        releaseYear = dto.firstAirDate?.take(4).orEmpty(),
                        genreIds = genres.map { it.id },
                        genreLabel = genres.take(2).joinToString(" • ") { it.name }
                    )
                    val seasons = dto.seasons
                        .filter { it.seasonNumber > 0 }
                        .map {
                            SeasonSummary(
                                seasonNumber = it.seasonNumber,
                                name = it.name ?: "Season ${it.seasonNumber}",
                                episodeCount = it.episodeCount,
                                posterPath = it.posterPath
                            )
                        }
                    MediaDetail(
                        item = item,
                        tagline = dto.tagline.orEmpty(),
                        runtimeMinutes = dto.episodeRunTime?.firstOrNull(),
                        numberOfSeasons = dto.numberOfSeasons ?: seasons.size,
                        status = dto.status.orEmpty(),
                        genres = genres,
                        cast = dto.credits?.cast.orEmpty().take(12).map {
                            CastMember(it.id, it.name, it.character.orEmpty(), it.profilePath)
                        },
                        seasons = seasons,
                        recommendations = dto.recommendations?.results.orEmpty()
                            .mapNotNull { it.toDomain(MediaType.TV) }
                            .take(12)
                    )
                }
            }
        } catch (_: Exception) {
            BuiltInCatalog.buildFallbackDetail(tmdbId, mediaType)
        }
    }

    suspend fun getSeasonEpisodes(tmdbId: Int, seasonNumber: Int): List<EpisodeItem> {
        if (!isLiveTmdbEnabled) {
            return BuiltInCatalog.buildFallbackEpisodes(tmdbId, seasonNumber)
        }
        return try {
            api.getTvSeason(tmdbId, seasonNumber).episodes.map { ep ->
                EpisodeItem(
                    episodeNumber = ep.episodeNumber,
                    seasonNumber = ep.seasonNumber,
                    name = ep.name ?: "Episode ${ep.episodeNumber}",
                    overview = ep.overview.orEmpty(),
                    stillPath = ep.stillPath,
                    runtimeMinutes = ep.runtime,
                    airDate = ep.airDate
                )
            }
        } catch (_: Exception) {
            BuiltInCatalog.buildFallbackEpisodes(tmdbId, seasonNumber)
        }
    }

    private fun fallbackHomeCatalog(): HomeCatalogData = HomeCatalogData(
        hero = BuiltInCatalog.items.firstOrNull(),
        trending = BuiltInCatalog.items,
        top10 = BuiltInCatalog.top10,
        newReleases = BuiltInCatalog.newReleases,
        popularMovies = BuiltInCatalog.movies,
        popularTv = BuiltInCatalog.tvShows,
        genres = BuiltInCatalog.genres,
        isLiveTmdb = false
    )

    private fun TmdbMediaDto.toDomain(forcedType: MediaType? = null): MediaItem? {
        val resolvedTitle = title ?: name ?: return null
        val type = forcedType ?: MediaType.fromApi(mediaType)
        val rawDate = releaseDate ?: firstAirDate
        val ids = genreIds.orEmpty()
        return MediaItem(
            tmdbId = id,
            mediaType = type,
            title = resolvedTitle,
            overview = overview.orEmpty(),
            posterPath = posterPath,
            backdropPath = backdropPath,
            voteAverage = voteAverage ?: 0.0,
            releaseYear = rawDate?.take(4).orEmpty(),
            genreIds = ids,
            genreLabel = BuiltInCatalog.formatGenres(ids),
            popularity = popularity ?: 0.0
        )
    }
}
