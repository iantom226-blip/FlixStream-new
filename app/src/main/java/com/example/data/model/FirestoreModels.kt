package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tmdbId: Long = 0L,
    val mediaType: String = "movie",
    val title: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val voteAverage: Double = 0.0,
    val releaseYear: String = "",
    val overview: String = "",
    val genreLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toMediaItem(): MediaItem = MediaItem(
        tmdbId = tmdbId.toInt(),
        mediaType = MediaType.fromApi(mediaType),
        title = title,
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        voteAverage = voteAverage,
        releaseYear = releaseYear,
        genreLabel = genreLabel
    )

    companion object {
        fun buildCreatePayload(userId: String, item: MediaItem): Map<String, Any> {
            val map = mutableMapOf<String, Any>(
                "userId" to userId,
                "tmdbId" to item.tmdbId.toLong(),
                "mediaType" to item.mediaType.apiValue,
                "title" to item.title.take(200).ifBlank { "Untitled" },
                "voteAverage" to item.voteAverage.coerceIn(0.0, 10.0),
                "releaseYear" to item.releaseYear.take(16),
                "overview" to item.overview.take(2000),
                "genreLabel" to item.genreLabel.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            item.posterPath?.takeIf { it.isNotBlank() }?.let { map["posterPath"] = it.take(300) }
            item.backdropPath?.takeIf { it.isNotBlank() }?.let { map["backdropPath"] = it.take(300) }
            return map
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tmdbId: Long = 0L,
    val mediaType: String = "movie",
    val title: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val voteAverage: Double = 0.0,
    val releaseYear: String = "",
    val seasonNumber: Long = 0L,
    val episodeNumber: Long = 0L,
    val episodeTitle: String? = null,
    val progressPercent: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toMediaItem(): MediaItem = MediaItem(
        tmdbId = tmdbId.toInt(),
        mediaType = MediaType.fromApi(mediaType),
        title = title,
        overview = "",
        posterPath = posterPath,
        backdropPath = backdropPath,
        voteAverage = voteAverage,
        releaseYear = releaseYear
    )

    companion object {
        fun buildCreatePayload(
            userId: String,
            item: MediaItem,
            seasonNumber: Int,
            episodeNumber: Int,
            episodeTitle: String?,
            progressPercent: Int
        ): Map<String, Any> {
            val map = mutableMapOf<String, Any>(
                "userId" to userId,
                "tmdbId" to item.tmdbId.toLong(),
                "mediaType" to item.mediaType.apiValue,
                "title" to item.title.take(200).ifBlank { "Untitled" },
                "voteAverage" to item.voteAverage.coerceIn(0.0, 10.0),
                "releaseYear" to item.releaseYear.take(16),
                "seasonNumber" to seasonNumber.coerceIn(0, 200).toLong(),
                "episodeNumber" to episodeNumber.coerceIn(0, 2000).toLong(),
                "progressPercent" to progressPercent.coerceIn(0, 100).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            item.posterPath?.takeIf { it.isNotBlank() }?.let { map["posterPath"] = it.take(300) }
            item.backdropPath?.takeIf { it.isNotBlank() }?.let { map["backdropPath"] = it.take(300) }
            episodeTitle?.takeIf { it.isNotBlank() }?.let { map["episodeTitle"] = it.take(200) }
            return map
        }

        fun buildUpdatePayload(
            item: MediaItem,
            seasonNumber: Int,
            episodeNumber: Int,
            episodeTitle: String?,
            progressPercent: Int
        ): Map<String, Any> {
            val map = mutableMapOf<String, Any>(
                "title" to item.title.take(200).ifBlank { "Untitled" },
                "voteAverage" to item.voteAverage.coerceIn(0.0, 10.0),
                "releaseYear" to item.releaseYear.take(16),
                "seasonNumber" to seasonNumber.coerceIn(0, 200).toLong(),
                "episodeNumber" to episodeNumber.coerceIn(0, 2000).toLong(),
                "progressPercent" to progressPercent.coerceIn(0, 100).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            item.posterPath?.takeIf { it.isNotBlank() }?.let { map["posterPath"] = it.take(300) }
            item.backdropPath?.takeIf { it.isNotBlank() }?.let { map["backdropPath"] = it.take(300) }
            episodeTitle?.takeIf { it.isNotBlank() }?.let { map["episodeTitle"] = it.take(200) }
            return map
        }
    }
}
