package com.example.kinohub

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("kinohub_store", Context.MODE_PRIVATE)

    fun getFavorites(): Set<String> =
        prefs.getStringSet(KEY_FAVS, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(id: String): Boolean = getFavorites().contains(id)

    fun toggleFavorite(id: String): Boolean {
        val next = getFavorites().toMutableSet()
        val added = if (next.contains(id)) {
            next.remove(id); false
        } else {
            next.add(id); true
        }
        prefs.edit().putStringSet(KEY_FAVS, next).apply()
        return added
    }

    fun getM3uUrl(): String = prefs.getString(KEY_M3U_URL, "") ?: ""
    fun setM3uUrl(url: String) = prefs.edit().putString(KEY_M3U_URL, url.trim()).apply()

    fun getJsonCatalogUrl(): String = prefs.getString(KEY_JSON_URL, "") ?: ""
    fun setJsonCatalogUrl(url: String) = prefs.edit().putString(KEY_JSON_URL, url.trim()).apply()

    fun getUseExternalPlayer(): Boolean = prefs.getBoolean(KEY_EXTERNAL_PLAYER, false)
    fun setUseExternalPlayer(enabled: Boolean) = prefs.edit().putBoolean(KEY_EXTERNAL_PLAYER, enabled).apply()

    fun saveWatchProgress(itemId: String, episodeNumber: Int, positionMs: Long, durationMs: Long) {
        if (itemId.isBlank()) return
        val map = loadHistoryMap().toMutableMap()
        val completed = durationMs > 0L && positionMs > (durationMs * 0.92).toLong()
        map[itemId] = WatchEntry(
            itemId = itemId,
            episodeNumber = episodeNumber,
            positionMs = if (completed) 0L else positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            updatedAt = System.currentTimeMillis()
        )
        saveHistoryMap(map)
    }

    fun getWatchEntry(itemId: String): WatchEntry? = loadHistoryMap()[itemId]

    fun getHistoryOrdered(): List<WatchEntry> =
        loadHistoryMap().values.sortedByDescending { it.updatedAt }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun loadHistoryMap(): Map<String, WatchEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyMap()
        return try {
            val arr = JSONArray(raw)
            val result = LinkedHashMap<String, WatchEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                result[id] = WatchEntry(
                    itemId = id,
                    episodeNumber = obj.optInt("ep", 0),
                    positionMs = obj.optLong("pos", 0L),
                    durationMs = obj.optLong("dur", 0L),
                    updatedAt = obj.optLong("ts", 0L)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveHistoryMap(map: Map<String, WatchEntry>) {
        val arr = JSONArray()
        map.values.sortedByDescending { it.updatedAt }.take(100).forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.itemId)
                    .put("ep", e.episodeNumber)
                    .put("pos", e.positionMs)
                    .put("dur", e.durationMs)
                    .put("ts", e.updatedAt)
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    companion object {
        private const val KEY_FAVS = "favorites"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_M3U_URL = "m3u_url"
        private const val KEY_JSON_URL = "json_url"
        private const val KEY_EXTERNAL_PLAYER = "external_player"
    }
}
