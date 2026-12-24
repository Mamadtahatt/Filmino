package com.mamadtaha.moviespy.data

import android.content.Context

/** Stores playback progress and watched state per movie/episode in SharedPreferences. */
object WatchStore {
    private fun prefs(context: Context) =
        context.getSharedPreferences("watch_progress", Context.MODE_PRIVATE)

    fun movieKey(titleId: Int) = "movie_$titleId"

    fun episodeKey(titleId: Int, seasonId: Int, episodeId: Int) =
        "ep_${titleId}_${seasonId}_$episodeId"

    fun savedPosition(context: Context, key: String): Long {
        if (key.isBlank()) return 0L
        val prefs = prefs(context)
        val position = prefs.getLong("pos_$key", 0L)
        val duration = prefs.getLong("dur_$key", 0L)
        // Near the end means finished; restart from the beginning.
        if (duration > 0 && position > duration * 0.95) return 0L
        return position
    }

    fun saveProgress(context: Context, key: String, positionMs: Long, durationMs: Long) {
        if (key.isBlank() || positionMs < 0) return
        val finished = durationMs > 0 && positionMs > durationMs * 0.95
        val watched = positionMs > 30_000 ||
            (durationMs > 0 && positionMs > durationMs * 0.05)
        val editor = prefs(context).edit()
            .putLong("pos_$key", if (finished) 0L else positionMs)
            .putLong("dur_$key", durationMs)
        if (watched || finished) editor.putBoolean("watched_$key", true)
        if (finished) editor.putBoolean("finished_$key", true)
        editor.apply()
    }

    fun isWatched(context: Context, key: String): Boolean =
        key.isNotBlank() && prefs(context).getBoolean("watched_$key", false)

    fun isFinished(context: Context, key: String): Boolean =
        key.isNotBlank() && prefs(context).getBoolean("finished_$key", false)
}
