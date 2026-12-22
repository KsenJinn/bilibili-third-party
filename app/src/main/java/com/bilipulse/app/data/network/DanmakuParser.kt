package com.bilipulse.app.data.network

import com.bilipulse.app.data.model.DanmakuItem
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.zip.Inflater

/**
 * Parses Bilibili XML danmaku payloads (https://comment.bilibili.com/{cid}.xml).
 * Handles raw DEFLATE compression if returned by the CDN.
 */
object DanmakuParser {
    fun decompressIfNeeded(bytes: ByteArray): String {
        val raw = bytes.toString(Charsets.UTF_8)
        if (raw.trimStart().startsWith("<")) return raw
        return runCatching {
            val inflater = Inflater(true)
            inflater.setInput(bytes)
            val buffer = ByteArray(4096)
            val out = java.io.ByteArrayOutputStream()
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput()) break
                } else {
                    out.write(buffer, 0, count)
                }
            }
            inflater.end()
            out.toString("UTF-8")
        }.getOrDefault(raw)
    }

    fun parseXml(xml: String): List<DanmakuItem> {
        if (xml.isBlank()) return emptyList()
        val items = mutableListOf<DanmakuItem>()
        runCatching {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var currentAttr: String? = null
            var idx = 0

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "d") {
                            currentAttr = parser.getAttributeValue(null, "p")
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val attr = currentAttr
                        val text = parser.text?.trim().orEmpty()
                        if (attr != null && text.isNotEmpty()) {
                            val parts = attr.split(",")
                            val timeSec = parts.getOrNull(0)?.toFloatOrNull() ?: 0f
                            val mode = parts.getOrNull(1)?.toIntOrNull() ?: 1
                            val fontSize = parts.getOrNull(2)?.toIntOrNull() ?: 25
                            val colorInt = parts.getOrNull(3)?.toLongOrNull() ?: 0xFFFFFFL
                            val argbColor = (0xFF000000L or (colorInt and 0xFFFFFFL)).toInt()
                            val dmid = parts.getOrNull(7) ?: "dm_${idx++}"
                            items.add(
                                DanmakuItem(
                                    id = dmid,
                                    timeSec = timeSec,
                                    mode = mode,
                                    fontSize = fontSize,
                                    color = argbColor,
                                    text = text
                                )
                            )
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "d") {
                            currentAttr = null
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return items.sortedBy { it.timeSec }
    }
}
