package com.mamadtaha.moviespy.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Movie/series API client — the same servers as the MoviesPy library.
 * If the main server does not respond, the fallback servers are tried.
 * Note: the spellings filtres and serie come from the API itself.
 */
object ApiClient {
    private val servers = listOf(
        "https://server-hi-speed-iran.info",
        "https://hostinnegar.com",
        "https://windowsdiba.info"
    )
    private const val API_KEY = "4F5A9C3D9A86FA54EACEDDD635185"

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (server in servers) {
            try {
                val request = Request.Builder()
                    .url(server + path)
                    .header("User-Agent", "MoviesPy-Android/1.0")
                    .build()
                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                    return@withContext response.body?.string() ?: throw IllegalStateException("پاسخ خالی")
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw IllegalStateException("اتصال به سرور برقرار نشد", lastError)
    }

    // sort: created | year | imdb
    suspend fun movies(genreId: Int = 0, sort: String = "created", page: Int = 1): List<Title> =
        parseTitles(get("/api/movie/by/filtres/$genreId/$sort/$page/$API_KEY"))

    suspend fun series(genreId: Int = 0, sort: String = "created", page: Int = 1): List<Title> =
        parseTitles(get("/api/serie/by/filtres/$genreId/$sort/$page/$API_KEY"))

    suspend fun postersByCountry(countryId: Int, sort: String = "created", page: Int = 1): List<Title> =
        parseTitles(get("/api/poster/by/filtres/0/$countryId/$sort/$page/$API_KEY"))

    suspend fun seasons(seriesId: Int): List<Season> {
        val array = JSONArray(get("/api/season/by/serie/$seriesId/$API_KEY/"))
        return List(array.length()) { i ->
            val o = array.optJSONObject(i) ?: JSONObject()
            val eps = o.optJSONArray("episodes") ?: JSONArray()
            Season(
                id = o.optInt("id"),
                title = o.optString("title"),
                episodes = List(eps.length()) { j ->
                    val e = eps.optJSONObject(j) ?: JSONObject()
                    Episode(
                        id = e.optInt("id"),
                        title = e.optString("title"),
                        description = e.optString("description"),
                        duration = e.optString("duration").ifBlank { null },
                        image = e.optString("image"),
                        sources = parseSources(e.optJSONArray("sources"))
                    )
                }
            )
        }
    }

    suspend fun search(query: String): List<Title> {
        val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val body = get("/api/search/$encoded/$API_KEY/")
        val trimmed = body.trimStart()
        return if (trimmed.startsWith("{")) {
            val posters = JSONObject(body).optJSONArray("posters") ?: JSONArray()
            parseTitles(posters)
        } else parseTitles(body)
    }

    suspend fun genres(): List<Genre> {
        val array = JSONArray(get("/api/genre/all/$API_KEY"))
        return List(array.length()) { i ->
            val o = array.optJSONObject(i) ?: JSONObject()
            Genre(o.optInt("id"), o.optString("title"))
        }.filter { it.title.isNotBlank() }
    }

    suspend fun countries(): List<Country> {
        val array = JSONArray(get("/api/country/all/$API_KEY/"))
        return List(array.length()) { i ->
            val o = array.optJSONObject(i) ?: JSONObject()
            Country(o.optInt("id"), o.optString("title"), o.optString("image"))
        }.filter { it.title.isNotBlank() }
    }

    private fun parseTitles(body: String): List<Title> = parseTitles(JSONArray(body))

    private fun parseTitles(array: JSONArray): List<Title> =
        List(array.length()) { i -> parseTitle(array.optJSONObject(i) ?: JSONObject()) }
            .filter { it.title.isNotBlank() }

    private fun parseTitle(o: JSONObject): Title = Title(
        id = o.optInt("id"),
        type = o.optString("type", "movie"),
        title = o.optString("title"),
        description = o.optString("description"),
        year = o.optInt("year", o.optString("year").toIntOrNull() ?: 0),
        imdb = o.optDouble("imdb", o.optString("imdb").toDoubleOrNull() ?: 0.0),
        rating = o.optDouble("rating", 0.0),
        duration = o.optString("duration").ifBlank { null },
        image = o.optString("image"),
        cover = o.optString("cover"),
        genres = parseGenres(o.optJSONArray("genres")),
        sources = parseSources(o.optJSONArray("sources")),
        countries = parseCountries(o.optJSONArray("country"))
    )

    private fun parseGenres(array: JSONArray?): List<Genre> {
        if (array == null) return emptyList()
        return List(array.length()) { i ->
            val o = array.optJSONObject(i) ?: JSONObject()
            Genre(o.optInt("id"), o.optString("title"))
        }.filter { it.title.isNotBlank() }
    }

    private fun parseCountries(array: JSONArray?): List<Country> {
        if (array == null) return emptyList()
        return List(array.length()) { i ->
            val o = array.optJSONObject(i) ?: JSONObject()
            Country(o.optInt("id"), o.optString("title"), o.optString("image"))
        }.filter { it.title.isNotBlank() }
    }

    private fun parseSources(array: JSONArray?): List<Source> {
        if (array == null) return emptyList()
        return List(array.length()) { i ->
            val o = array.optJSONObject(i) ?: JSONObject()
            Source(o.optInt("id"), o.optString("quality"), o.optString("type"), o.optString("url"))
        }.filter { it.url.isNotBlank() }
    }
}
