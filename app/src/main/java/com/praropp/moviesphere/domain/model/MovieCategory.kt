package com.praropp.moviesphere.domain.model

enum class MovieCategory(val displayName: String) {
    Popular("Popular"),
    TopRated("Top Rated"),
    Upcoming("Upcoming"),
    AiringToday("Airing Today");

    companion object {
        fun getAllCategories(): List<MovieCategory> = entries.toList()
    }
}
