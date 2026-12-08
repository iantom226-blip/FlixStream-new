package com.example.data.catalog

import com.example.data.model.CastMember
import com.example.data.model.EpisodeItem
import com.example.data.model.Genre
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SeasonSummary

object BuiltInCatalog {

    val genres: List<Genre> = listOf(
        Genre(0, "All"),
        Genre(28, "Action"),
        Genre(12, "Adventure"),
        Genre(16, "Animation"),
        Genre(35, "Comedy"),
        Genre(80, "Crime"),
        Genre(18, "Drama"),
        Genre(14, "Fantasy"),
        Genre(27, "Horror"),
        Genre(9648, "Mystery"),
        Genre(878, "Sci-Fi"),
        Genre(53, "Thriller")
    )

    private val genreMap: Map<Int, String> = genres.associate { it.id to it.name }

    fun genreName(id: Int): String = genreMap[id] ?: ""

    fun formatGenres(ids: List<Int>): String =
        ids.mapNotNull { genreMap[it] }.take(2).joinToString(" • ").ifBlank { "Featured" }

    val items: List<MediaItem> = listOf(
        MediaItem(
            tmdbId = 693134,
            mediaType = MediaType.MOVIE,
            title = "Dune: Part Two",
            overview = "Follow the mythic journey of Paul Atreides as he unites with Chani and the Fremen while on a warpath of revenge against the conspirators who destroyed his family.",
            posterPath = "/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg",
            backdropPath = "/xOMo8BRK7PfcJv9JCnx7s5hj0PX.jpg",
            voteAverage = 8.2,
            releaseYear = "2024",
            genreIds = listOf(878, 12, 28),
            genreLabel = "Sci-Fi • Adventure",
            popularity = 980.0
        ),
        MediaItem(
            tmdbId = 95396,
            mediaType = MediaType.TV,
            title = "Severance",
            overview = "Mark leads a team of office workers whose memories have been surgically divided between their work and personal lives. When a mysterious colleague appears outside of work, it begins a journey to discover the truth about their jobs.",
            posterPath = "/pPHpeI2X1qEd1CS1SeyrdhZ4qnT.jpg",
            backdropPath = "/ixgFmf1X59PUasa2yKWNGY0l0yV.jpg",
            voteAverage = 8.4,
            releaseYear = "2022",
            genreIds = listOf(18, 9648, 878),
            genreLabel = "Drama • Mystery",
            popularity = 910.0
        ),
        MediaItem(
            tmdbId = 100088,
            mediaType = MediaType.TV,
            title = "The Last of Us",
            overview = "Twenty years after modern civilization has been destroyed, Joel, a hardened survivor, is hired to smuggle Ellie, a 14-year-old girl, out of an oppressive quarantine zone.",
            posterPath = "/uKvVjHNqB5VmOrdxqAt2F7J78ED.jpg",
            backdropPath = "/uDgy6hyPd82kOHh6I95FLtLnj6p.jpg",
            voteAverage = 8.6,
            releaseYear = "2023",
            genreIds = listOf(18, 28, 12),
            genreLabel = "Drama • Action",
            popularity = 890.0
        ),
        MediaItem(
            tmdbId = 872585,
            mediaType = MediaType.MOVIE,
            title = "Oppenheimer",
            overview = "The story of J. Robert Oppenheimer's role in the development of the atomic bomb during World War II.",
            posterPath = "/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg",
            backdropPath = "/fm6KqXpk3M2HVveHwCrBSSBaO0V.jpg",
            voteAverage = 8.1,
            releaseYear = "2023",
            genreIds = listOf(18, 53),
            genreLabel = "Drama • Thriller",
            popularity = 875.0
        ),
        MediaItem(
            tmdbId = 94605,
            mediaType = MediaType.TV,
            title = "Arcane",
            overview = "Amid the stark discord of twin cities Piltover and Zaun, two sisters fight on rival sides of a war between magic technologies and clashing convictions.",
            posterPath = "/fqldf2t8ztc93wn3kMxOcDRhEJz.jpg",
            backdropPath = "/q8eejfqfKlugCQ3m7rN2W1p9jV4.jpg",
            voteAverage = 8.8,
            releaseYear = "2021",
            genreIds = listOf(16, 14, 28),
            genreLabel = "Animation • Fantasy",
            popularity = 860.0
        ),
        MediaItem(
            tmdbId = 157336,
            mediaType = MediaType.MOVIE,
            title = "Interstellar",
            overview = "The adventures of a group of explorers who make use of a newly discovered wormhole to surpass the limitations on human space travel and conquer the vast distances involved in an interstellar voyage.",
            posterPath = "/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
            backdropPath = "/xJHokMbljvjADYdit5fK5VQsXEG.jpg",
            voteAverage = 8.4,
            releaseYear = "2014",
            genreIds = listOf(12, 18, 878),
            genreLabel = "Adventure • Sci-Fi",
            popularity = 840.0
        ),
        MediaItem(
            tmdbId = 106379,
            mediaType = MediaType.TV,
            title = "Fallout",
            overview = "The story of haves and have-nots in a world in which there's almost nothing left to have. 200 years after the apocalypse, the gentle denizens of luxury fallout shelters are forced to return to the irradiated hellscape.",
            posterPath = "/AnsSKR9LuK0T9bAOcPVA3PUvyWj.jpg",
            backdropPath = "/2rmK7mnchw9Xr3XdiTFSxTTLXqv.jpg",
            voteAverage = 8.3,
            releaseYear = "2024",
            genreIds = listOf(12, 878, 28),
            genreLabel = "Sci-Fi • Action",
            popularity = 830.0
        ),
        MediaItem(
            tmdbId = 569094,
            mediaType = MediaType.MOVIE,
            title = "Spider-Man: Across the Spider-Verse",
            overview = "After reuniting with Gwen Stacy, Brooklyn's full-time, friendly neighborhood Spider-Man is catapulted across the Multiverse, where he encounters the Spider Society.",
            posterPath = "/8Vt6mWEReuy4Of61Lnj5Xj704m8.jpg",
            backdropPath = "/4HodYYKEIsGOdinkGi2Ucz6X9i0.jpg",
            voteAverage = 8.4,
            releaseYear = "2023",
            genreIds = listOf(16, 28, 12),
            genreLabel = "Animation • Action",
            popularity = 815.0
        ),
        MediaItem(
            tmdbId = 66732,
            mediaType = MediaType.TV,
            title = "Stranger Things",
            overview = "When a young boy vanishes, a small town uncovers a mystery involving secret experiments, terrifying supernatural forces, and one strange little girl.",
            posterPath = "/49WJfeN0moxb9IPfGn8AIqMGskD.jpg",
            backdropPath = "/56v2KjBlU4XaOv9rVYEQypROD7P.jpg",
            voteAverage = 8.6,
            releaseYear = "2016",
            genreIds = listOf(18, 9648, 878),
            genreLabel = "Sci-Fi • Mystery",
            popularity = 805.0
        ),
        MediaItem(
            tmdbId = 1396,
            mediaType = MediaType.TV,
            title = "Breaking Bad",
            overview = "Walter White, a New Mexico chemistry teacher, is diagnosed with Stage III cancer and given a prognosis of only two years left to live. He chooses to enter the dangerous world of drugs and crime.",
            posterPath = "/ztkUQFLlC19CCMYHW9o1zWhJRNq.jpg",
            backdropPath = "/tsRy63Mu5cu8etL1X7ZLyf7UP1M.jpg",
            voteAverage = 8.9,
            releaseYear = "2008",
            genreIds = listOf(18, 80, 53),
            genreLabel = "Drama • Crime",
            popularity = 795.0
        ),
        MediaItem(
            tmdbId = 27205,
            mediaType = MediaType.MOVIE,
            title = "Inception",
            overview = "Cobb, a skilled thief who commits corporate espionage by infiltrating the subconscious of his targets is offered a chance to regain his old life as payment for a task considered to be impossible.",
            posterPath = "/oYuLEt3zVCKq57qu2F8dT7NIa6f.jpg",
            backdropPath = "/8ZTVqvKDQ8emSGUEMjsS4yHAwrp.jpg",
            voteAverage = 8.4,
            releaseYear = "2010",
            genreIds = listOf(28, 878, 12),
            genreLabel = "Action • Sci-Fi",
            popularity = 770.0
        ),
        MediaItem(
            tmdbId = 155,
            mediaType = MediaType.MOVIE,
            title = "The Dark Knight",
            overview = "Batman raises the stakes in his war on crime. With the help of Lt. Jim Gordon and District Attorney Harvey Dent, Batman sets out to dismantle the remaining criminal organizations that plague the streets.",
            posterPath = "/qJ2tW6WMUDux911r6m7haRef0WH.jpg",
            backdropPath = "/dqK9Hag1054tghRQSqLSfrkvQnA.jpg",
            voteAverage = 8.5,
            releaseYear = "2008",
            genreIds = listOf(18, 28, 80),
            genreLabel = "Action • Crime",
            popularity = 760.0
        ),
        MediaItem(
            tmdbId = 335984,
            mediaType = MediaType.MOVIE,
            title = "Blade Runner 2049",
            overview = "Thirty years after the events of the first film, a new blade runner, LAPD Officer K, unearths a long-buried secret that has the potential to plunge what's left of society into chaos.",
            posterPath = "/gajva2L0rPYkEWjzgFlBXCAVBE5.jpg",
            backdropPath = "/ilRyazdMJwN05exqhwK4tMKBYZs.jpg",
            voteAverage = 7.6,
            releaseYear = "2017",
            genreIds = listOf(878, 18, 9648),
            genreLabel = "Sci-Fi • Drama",
            popularity = 735.0
        ),
        MediaItem(
            tmdbId = 136315,
            mediaType = MediaType.TV,
            title = "The Bear",
            overview = "Carmy, a young fine-dining chef, comes home to Chicago to run his family sandwich shop after a heartbreaking death in his family.",
            posterPath = "/sHFlbKS3WLqMnp9t2ghADIJFnuQ.jpg",
            backdropPath = "/4j0PNHkMr5ax3IA8tjtxcmPU3QT.jpg",
            voteAverage = 8.3,
            releaseYear = "2022",
            genreIds = listOf(18, 35),
            genreLabel = "Drama • Comedy",
            popularity = 720.0
        ),
        MediaItem(
            tmdbId = 1399,
            mediaType = MediaType.TV,
            title = "Game of Thrones",
            overview = "Seven noble families fight for control of the mythical land of Westeros. Friction between the houses leads to full-scale war.",
            posterPath = "/1XS1oqL89opfnbLl8WnZY1O1uJx.jpg",
            backdropPath = "/zZqpAXxVSBtxV9qPBcscfXBcL2w.jpg",
            voteAverage = 8.5,
            releaseYear = "2011",
            genreIds = listOf(18, 14, 12),
            genreLabel = "Fantasy • Drama",
            popularity = 710.0
        ),
        MediaItem(
            tmdbId = 545611,
            mediaType = MediaType.MOVIE,
            title = "Everything Everywhere All at Once",
            overview = "An aging Chinese immigrant is swept up in an insane adventure, where she alone can save what's important to her by connecting with the lives she could have led in other universes.",
            posterPath = "/rKvCys0fMIIi1X9rmJBxTPLAtoU.jpg",
            backdropPath = "/ss0Os3uWJfQAENILHZUdX8Tt1OC.jpg",
            voteAverage = 7.8,
            releaseYear = "2022",
            genreIds = listOf(28, 12, 878),
            genreLabel = "Action • Sci-Fi",
            popularity = 695.0
        ),
        MediaItem(
            tmdbId = 496243,
            mediaType = MediaType.MOVIE,
            title = "Parasite",
            overview = "All unemployed, Ki-taek's family takes peculiar interest in the wealthy and glamorous Parks for their livelihood until they get entangled in an unexpected incident.",
            posterPath = "/7IiTTgloJzvGI1TAYymCfbfl3vT.jpg",
            backdropPath = "/ApiBzeaa95TNYliSbQ8pJv4Fje7.jpg",
            voteAverage = 8.5,
            releaseYear = "2019",
            genreIds = listOf(35, 53, 18),
            genreLabel = "Thriller • Drama",
            popularity = 680.0
        ),
        MediaItem(
            tmdbId = 119051,
            mediaType = MediaType.TV,
            title = "Wednesday",
            overview = "Wednesday Addams is sent to Nevermore Academy, a bizarre boarding school where she attempts to master her psychic powers, stop a monstrous killing spree, and solve the supernatural mystery.",
            posterPath = "/9PFonBhy4cQy7Jz20NpMygczOkv.jpg",
            backdropPath = "/iHSwvRVsRyxpX7FE7GbviaDvgGZ.jpg",
            voteAverage = 8.5,
            releaseYear = "2022",
            genreIds = listOf(9648, 35, 14),
            genreLabel = "Mystery • Fantasy",
            popularity = 670.0
        )
    )

    val movies: List<MediaItem> = items.filter { it.mediaType == MediaType.MOVIE }
    val tvShows: List<MediaItem> = items.filter { it.mediaType == MediaType.TV }
    val newReleases: List<MediaItem> = items.sortedByDescending { it.releaseYear }
    val top10: List<MediaItem> = items.sortedByDescending { it.popularity }.take(10)

    fun buildFallbackDetail(tmdbId: Int, mediaType: MediaType): MediaDetail {
        val item = items.firstOrNull { it.tmdbId == tmdbId && it.mediaType == mediaType }
            ?: items.firstOrNull { it.tmdbId == tmdbId }
            ?: items.first()

        val itemGenres = item.genreIds.mapNotNull { id ->
            genres.firstOrNull { it.id == id }
        }

        val seasons = if (item.mediaType == MediaType.TV) {
            listOf(
                SeasonSummary(1, "Season 1", 8, item.posterPath),
                SeasonSummary(2, "Season 2", 8, item.posterPath)
            )
        } else {
            emptyList()
        }

        val recommendations = items
            .filter { it.mediaKey != item.mediaKey }
            .sortedByDescending { candidate ->
                candidate.genreIds.count { it in item.genreIds }
            }
            .take(8)

        return MediaDetail(
            item = item,
            tagline = if (item.mediaType == MediaType.MOVIE) "Stream in Full HD" else "Original Series",
            runtimeMinutes = if (item.mediaType == MediaType.MOVIE) 142 else 52,
            numberOfSeasons = if (item.mediaType == MediaType.TV) seasons.size else null,
            status = if (item.mediaType == MediaType.MOVIE) "Released" else "Returning Series",
            genres = itemGenres,
            cast = defaultCastFor(item.tmdbId),
            seasons = seasons,
            recommendations = recommendations
        )
    }

    fun buildFallbackEpisodes(tmdbId: Int, seasonNumber: Int): List<EpisodeItem> {
        val show = items.firstOrNull { it.tmdbId == tmdbId }
        val count = 8
        return (1..count).map { ep ->
            EpisodeItem(
                episodeNumber = ep,
                seasonNumber = seasonNumber,
                name = "Episode $ep",
                overview = "Chapter $ep of ${show?.title ?: "this series"} Season $seasonNumber.",
                stillPath = show?.backdropPath,
                runtimeMinutes = 48 + (ep % 12),
                airDate = show?.releaseYear
            )
        }
    }

    private fun defaultCastFor(tmdbId: Int): List<CastMember> = when (tmdbId) {
        693134 -> listOf(
            CastMember(1190668, "Timothée Chalamet", "Paul Atreides", "/BE2sdjpgsa2rNTFa66f7upkaOP.jpg"),
            CastMember(505710, "Zendaya", "Chani", "/3WdOloHpjtjL96uVOhFRRCcYSwq.jpg"),
            CastMember(933238, "Rebecca Ferguson", "Lady Jessica", "/lJloTOheuQSirSLXNA3JHsrMNfH.jpg"),
            CastMember(16851, "Javier Bardem", "Stilgar", "/e2J99n9lF2c0Y5788m32v0w5sO3.jpg")
        )
        95396 -> listOf(
            CastMember(36801, "Adam Scott", "Mark Scout", "/b82nVVhYNRz20f17D2f520r7f0t.jpg"),
            CastMember(115440, "Britt Lower", "Helly Riggs", "/4M1e4R8t1lD1S1M2w3aX8f6B3.jpg"),
            CastMember(21163, "Zach Cherry", "Dylan George", "/8y99Z3W61N9e8X6f7m4x2V3q8.jpg"),
            CastMember(1241, "John Turturro", "Irving Bailiff", "/6O9W9c2e8r7T5y3u2i1o0p9a8.jpg")
        )
        100088 -> listOf(
            CastMember(1253360, "Pedro Pascal", "Joel Miller", "/9VYK7oxcqhjd5LAH6IXJ3XzAq5H.jpg"),
            CastMember(1564846, "Bella Ramsey", "Ellie Williams", "/4W8c2q2u3v9p9e2F8G1n8t7w4.jpg")
        )
        else -> emptyList()
    }
}
