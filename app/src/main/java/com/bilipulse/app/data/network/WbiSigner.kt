package com.bilipulse.app.data.network

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.TreeMap

/**
 * Implements Bilibili's WBI request signing algorithm (mixinKey + wts + w_rid MD5).
 * Keys are obtained from GET /x/web-interface/nav (`data.wbi_img.img_url` & `sub_url`).
 */
object WbiSigner {
    private val mixinKeyEncTab = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
        27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
        37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
        22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
    )

    fun extractKey(url: String): String {
        val fileName = url.substringAfterLast('/')
        return fileName.substringBeforeLast('.')
    }

    fun getMixinKey(orig: String): String {
        val sb = StringBuilder(32)
        for (idx in mixinKeyEncTab) {
            if (idx < orig.length) {
                sb.append(orig[idx])
            }
            if (sb.length == 32) break
        }
        return sb.toString()
    }

    fun signQuery(
        params: Map<String, String>,
        imgKey: String,
        subKey: String,
        wtsSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val mixinKey = getMixinKey(imgKey + subKey)
        val sorted = TreeMap<String, String>()
        params.forEach { (k, v) ->
            sorted[k] = v.filterNot { it == '!' || it == '\'' || it == '(' || it == ')' || it == '*' }
        }
        sorted["wts"] = wtsSeconds.toString()

        val query = sorted.entries.joinToString("&") { (k, v) ->
            "${encodeURIComponent(k)}=${encodeURIComponent(v)}"
        }
        val wRid = md5(query + mixinKey)
        return "$query&w_rid=$wRid"
    }

    private fun encodeURIComponent(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("%7E", "~")
    }

    internal fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(StandardCharsets.UTF_8))
        val sb = StringBuilder(32)
        for (b in digest) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }
}
