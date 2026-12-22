package com.bilipulse.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.bilipulse.app.data.model.HistoryItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("bilipulse_settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var isDemoMode: Boolean
        get() = prefs.getBoolean("demo_mode", false)
        set(value) = prefs.edit().putBoolean("demo_mode", value).apply()

    var isDarkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", false)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var danmakuEnabled: Boolean
        get() = prefs.getBoolean("danmaku_enabled", true)
        set(value) = prefs.edit().putBoolean("danmaku_enabled", value).apply()

    var danmakuOpacity: Float
        get() = prefs.getFloat("danmaku_opacity", 0.85f)
        set(value) = prefs.edit().putFloat("danmaku_opacity", value).apply()

    var preferredQuality: Int
        get() = prefs.getInt("preferred_qn", 64)
        set(value) = prefs.edit().putInt("preferred_qn", value).apply()

    fun getSearchHistory(): List<String> {
        val raw = prefs.getString("search_history", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    fun addSearchHistory(keyword: String) {
        val clean = keyword.trim()
        if (clean.isEmpty()) return
        val current = getSearchHistory().toMutableList()
        current.remove(clean)
        current.add(0, clean)
        prefs.edit().putString("search_history", json.encodeToString(current.take(15))).apply()
    }

    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }

    fun getLocalHistory(): List<HistoryItem> {
        val raw = prefs.getString("local_history", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<HistoryItem>>(raw) }.getOrDefault(emptyList())
    }

    fun saveLocalHistory(item: HistoryItem) {
        val current = getLocalHistory().toMutableList()
        current.removeAll { it.bvid == item.bvid }
        current.add(0, item)
        prefs.edit().putString("local_history", json.encodeToString(current.take(50))).apply()
    }

    fun getLocalFavBvids(): Set<String> {
        return prefs.getStringSet("local_fav_bvids", emptySet())?.toSet() ?: emptySet()
    }

    fun toggleLocalFav(bvid: String): Boolean {
        val current = getLocalFavBvids().toMutableSet()
        val added = if (current.contains(bvid)) {
            current.remove(bvid)
            false
        } else {
            current.add(bvid)
            true
        }
        prefs.edit().putStringSet("local_fav_bvids", current).apply()
        return added
    }

    fun getFollowedMids(): Set<Long> {
        return prefs.getStringSet("local_followed_mids", setOf("946974", "517327498", "1234567"))
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun toggleLocalFollow(mid: Long): Boolean {
        val current = getFollowedMids().toMutableSet()
        val followed = if (current.contains(mid)) {
            current.remove(mid)
            false
        } else {
            current.add(mid)
            true
        }
        prefs.edit().putStringSet("local_followed_mids", current.map { it.toString() }.toSet()).apply()
        return followed
    }
}
