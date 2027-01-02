package com.onek.rnbstar.data

import android.content.Context

class RnBStarStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rnbstar_prefs", Context.MODE_PRIVATE)

    fun loadCachedCatalog(): CatalogResponse? {
        val raw = prefs.getString(KEY_CATALOG, null) ?: return null
        return runCatching { RnBStarJsonCodec.decodeCatalog(raw) }.getOrNull()
    }

    fun saveCachedCatalog(rawJson: String) {
        prefs.edit().putString(KEY_CATALOG, rawJson).apply()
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

    fun loadUserHandle(): String? {
        return prefs.getString(KEY_USER_HANDLE, null)?.takeIf { it.isNotBlank() }
    }

    fun saveUserHandle(handle: String?) {
        val editor = prefs.edit()
        if (handle.isNullOrBlank()) {
            editor.remove(KEY_USER_HANDLE)
        } else {
            editor.putString(KEY_USER_HANDLE, handle)
        }
        editor.apply()
    }

    fun loadDailyNotificationsEnabled(): Boolean =
        prefs.getBoolean(KEY_DAILY_NOTIFICATIONS_ENABLED, true)

    fun saveDailyNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DAILY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun hasAskedNotificationPermission(): Boolean =
        prefs.getBoolean(KEY_ASKED_NOTIFICATION_PERM, false)

    fun markAskedNotificationPermission() {
        prefs.edit().putBoolean(KEY_ASKED_NOTIFICATION_PERM, true).apply()
    }

    fun loadLastNotifiedEatDate(): String? =
        prefs.getString(KEY_LAST_NOTIFIED_EAT_DATE, null)?.takeIf { it.isNotBlank() }

    fun saveLastNotifiedEatDate(dateIso: String) {
        prefs.edit().putString(KEY_LAST_NOTIFIED_EAT_DATE, dateIso).apply()
    }

    fun loadLocalPollVote(pollId: String, handle: String): String? {
        if (pollId.isBlank() || handle.isBlank()) return null
        val key = "$KEY_POLL_VOTE_PREFIX${pollId}_${handle.lowercase()}"
        return prefs.getString(key, null)?.takeIf { it == "A" || it == "B" }
    }

    fun saveLocalPollVote(pollId: String, handle: String, option: String) {
        if (pollId.isBlank() || handle.isBlank() || (option != "A" && option != "B")) return
        val key = "$KEY_POLL_VOTE_PREFIX${pollId}_${handle.lowercase()}"
        prefs.edit().putString(key, option).apply()
    }

    companion object {
        private const val KEY_CATALOG = "cached_catalog"
        private const val KEY_DOWNLOAD_HISTORY = "download_history"
        private const val KEY_USER_HANDLE = "user_handle"
        private const val KEY_DAILY_NOTIFICATIONS_ENABLED = "daily_notifications_enabled"
        private const val KEY_ASKED_NOTIFICATION_PERM = "asked_notification_permission"
        private const val KEY_LAST_NOTIFIED_EAT_DATE = "last_notified_eat_date"
        private const val KEY_POLL_VOTE_PREFIX = "poll_vote_"
    }
}
