package com.onek.rnbstar.data

import android.content.Context
import org.json.JSONArray

class RnBStarStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rnbstar_prefs", Context.MODE_PRIVATE)

    fun loadCachedCatalog(): CatalogResponse? {
        val raw = prefs.getString(KEY_CATALOG, null) ?: return null
        return runCatching { RnBStarJsonCodec.decodeCatalog(raw) }.getOrNull()
    }

    fun saveCachedCatalog(rawJson: String) {
        prefs.edit().putString(KEY_CATALOG, rawJson).apply()
    }

    fun loadSavedIds(): List<String> {
        val raw = prefs.getString(KEY_SAVED_IDS, null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "").trim()
                if (id.isNotEmpty() && !contains(id)) add(id)
            }
        }
    }

    fun saveSavedIds(ids: List<String>) {
        prefs.edit().putString(KEY_SAVED_IDS, JSONArray(ids).toString()).apply()
    }

    fun loadDownloadHistory(): List<DownloadHistoryEntry> {
        val raw = prefs.getString(KEY_DOWNLOAD_HISTORY, null) ?: return emptyList()
        return RnBStarJsonCodec.decodeDownloadHistory(raw)
    }

    fun saveDownloadHistory(entries: List<DownloadHistoryEntry>) {
        prefs.edit()
            .putString(KEY_DOWNLOAD_HISTORY, RnBStarJsonCodec.encodeDownloadHistory(entries.take(50)))
            .apply()
    }

    companion object {
        private const val KEY_CATALOG = "cached_catalog"
        private const val KEY_SAVED_IDS = "saved_release_ids"
        private const val KEY_DOWNLOAD_HISTORY = "download_history"
    }
}
