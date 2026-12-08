package com.example.data.model

data class Genre(
    val id: Int,
    val name: String
)

data class MediaItem(
    val tmdbId: Int,
    val mediaType: MediaType,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double,
    val releaseYear: String,
    val genreIds: List<Int> = emptyList(),
    val genreLabel: String = "",
    val popularity: Double = 0.0
) {
    val mediaKey: String
        get() = "${mediaType.apiValue}_$tmdbId"

    fun fullPosterUrl(size: String = "w500"): String? = resolveTmdbImageUrl(posterPath, size)

    fun fullBackdropUrl(size: String = "w1280"): String? =
        resolveTmdbImageUrl(backdropPath ?: posterPath, size)
}

data class CastMember(
    val id: Int,
    val name: String,
    val character: String,
    val profilePath: String?
) {
    fun fullProfileUrl(): String? = resolveTmdbImageUrl(profilePath, "w185")
}

data class SeasonSummary(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
    val posterPath: String?
)

data class EpisodeItem(
    val episodeNumber: Int,
    val seasonNumber: Int,
    val name: String,
    val overview: String,
    val stillPath: String?,
    val runtimeMinutes: Int?,
    val airDate: String?
) {
    fun fullStillUrl(): String? = resolveTmdbImageUrl(stillPath, "w500")
}

data class MediaDetail(
    val item: MediaItem,
    val tagline: String = "",
    val runtimeMinutes: Int? = null,
    val numberOfSeasons: Int? = null,
    val status: String = "",
    val genres: List<Genre> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val seasons: List<SeasonSummary> = emptyList(),
    val recommendations: List<MediaItem> = emptyList()
)

fun resolveTmdbImageUrl(path: String?, size: String = "w500"): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("http://") || path.startsWith("https://")) return path
    val normalized = if (path.startsWith("/")) path else "/$path"
    return "https://image.tmdb.org/t/p/$size$normalized"
}
