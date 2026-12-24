package com.mamadtaha.moviespy.data

data class Source(val id: Int = 0, val quality: String = "", val type: String = "", val url: String = "")
data class Genre(val id: Int = 0, val title: String = "")
data class Country(val id: Int = 0, val title: String = "", val image: String = "")

/** A movie or series; type is either movie or serie. */
data class Title(
    val id: Int = 0,
    val type: String = "movie",
    val title: String = "",
    val description: String = "",
    val year: Int = 0,
    val imdb: Double = 0.0,
    val rating: Double = 0.0,
    val duration: String? = null,
    val image: String = "",
    val cover: String = "",
    val genres: List<Genre> = emptyList(),
    val sources: List<Source> = emptyList(),
    val countries: List<Country> = emptyList()
) {
    val isSeries: Boolean get() = type == "serie" || type == "series"
}

data class Episode(
    val id: Int = 0,
    val title: String = "",
    val description: String = "",
    val duration: String? = null,
    val image: String = "",
    val sources: List<Source> = emptyList()
)

data class Season(val id: Int = 0, val title: String = "", val episodes: List<Episode> = emptyList())

/** The selected title for the details screen (kept simple, no serialization). */
object SelectedStore {
    var title: Title? = null
    var playerUrl: String = ""
    var playerTitle: String = ""
    var playerQuality: String = ""
    var playerKey: String = ""
}
