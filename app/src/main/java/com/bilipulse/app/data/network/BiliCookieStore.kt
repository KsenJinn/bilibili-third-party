package com.bilipulse.app.data.network

import android.content.Context
import android.content.SharedPreferences
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

/**
 * Persistent Cookie store for Bilibili domains (.bilibili.com),
 * retaining SESSDATA, bili_jct (CSRF), DedeUserID, and buvid3/buvid4 fingerprints.
 */
class BiliCookieStore(context: Context) : CookieJar {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("bili_cookies_prefs", Context.MODE_PRIVATE)
    private val cache = ConcurrentHashMap<String, String>()

    init {
        prefs.all.forEach { (k, v) ->
            if (v is String) {
                cache[k] = v
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (!url.host.endsWith("bilibili.com") && !url.host.endsWith("bilivideo.com")) return
        val editor = prefs.edit()
        for (cookie in cookies) {
            if (cookie.value.isBlank() || cookie.expiresAt < System.currentTimeMillis()) {
                continue
            }
            cache[cookie.name] = cookie.value
            editor.putString(cookie.name, cookie.value)
        }
        editor.apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!url.host.endsWith("bilibili.com") && !url.host.endsWith("bilivideo.com")) {
            return emptyList()
        }
        return cache.entries.mapNotNull { (name, value) ->
            runCatching {
                Cookie.Builder()
                    .name(name)
                    .value(value)
                    .domain("bilibili.com")
                    .path("/")
                    .build()
            }.getOrNull()
        }
    }

    fun get(name: String): String? = cache[name]

    fun getCsrf(): String = cache["bili_jct"].orEmpty()

    fun getUserId(): Long = cache["DedeUserID"]?.toLongOrNull() ?: 0L

    fun hasLoginSession(): Boolean = !cache["SESSDATA"].isNullOrBlank()

    fun getCookieHeader(): String =
        cache.entries.joinToString("; ") { (k, v) -> "$k=$v" }

    fun setManualCookieString(rawCookie: String) {
        val editor = prefs.edit()
        rawCookie.split(";").forEach { segment ->
            val parts = segment.trim().split("=", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                val key = parts[0].trim()
                val value = parts[1].trim()
                cache[key] = value
                editor.putString(key, value)
            }
        }
        editor.apply()
    }

    fun putCookie(name: String, value: String) {
        if (value.isBlank()) return
        cache[name] = value
        prefs.edit().putString(name, value).apply()
    }

    fun clearAuthCookies() {
        val authKeys = listOf("SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5", "sid")
        val editor = prefs.edit()
        for (key in authKeys) {
            cache.remove(key)
            editor.remove(key)
        }
        editor.apply()
    }
}
