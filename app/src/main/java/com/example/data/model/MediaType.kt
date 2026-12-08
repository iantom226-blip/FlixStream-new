package com.example.data.model

enum class MediaType(val apiValue: String) {
    MOVIE("movie"),
    TV("tv");

    companion object {
        fun fromApi(raw: String?): MediaType =
            entries.firstOrNull { it.apiValue.equals(raw, ignoreCase = true) } ?: MOVIE
    }
}
