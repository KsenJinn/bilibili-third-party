package com.bilipulse.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import com.bilipulse.app.data.model.DanmakuItem

/**
 * Lightweight, high-FPS danmaku renderer using Compose Canvas + native outline text paint.
 * Synchronizes directly to current playback position in seconds.
 */
@Composable
fun DanmakuOverlay(
    danmakuList: List<DanmakuItem>,
    currentTimeSec: Float,
    enabled: Boolean,
    opacity: Float = 0.85f,
    scrollDurationSec: Float = 7.5f,
    fixedDurationSec: Float = 4.0f,
    modifier: Modifier = Modifier
) {
    if (!enabled || danmakuList.isEmpty()) return

    val fillPaint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
            textSize = 36f
        }
    }
    val strokePaint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
            textSize = 36f
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = android.graphics.Color.BLACK
        }
    }

    // Assign deterministic lanes for smooth non-overlapping display
    val lanesMap = remember(danmakuList) {
        val scrollLaneEnd = FloatArray(8) { -10f }
        val topLaneEnd = FloatArray(4) { -10f }
        val bottomLaneEnd = FloatArray(3) { -10f }
        val result = HashMap<String, Int>(danmakuList.size)
        for (item in danmakuList) {
            when (item.mode) {
                5 -> {
                    val lane = topLaneEnd.indexOfFirst { item.timeSec >= it }.let { if (it >= 0) it else 0 }
                    topLaneEnd[lane] = item.timeSec + fixedDurationSec
                    result[item.id] = lane
                }
                4 -> {
                    val lane = bottomLaneEnd.indexOfFirst { item.timeSec >= it }.let { if (it >= 0) it else 0 }
                    bottomLaneEnd[lane] = item.timeSec + fixedDurationSec
                    result[item.id] = lane
                }
                else -> {
                    val lane = scrollLaneEnd.indexOfFirst { item.timeSec >= it }.let {
                        if (it >= 0) it else (item.id.hashCode().and(0x7fffffff) % scrollLaneEnd.size)
                    }
                    scrollLaneEnd[lane] = item.timeSec + 2.2f
                    result[item.id] = lane
                }
            }
        }
        result
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val alphaInt = (opacity.coerceIn(0.2f, 1f) * 255).toInt()
        val fontSizePx = (height * 0.072f).coerceIn(24f, 44f)
        fillPaint.textSize = fontSizePx
        strokePaint.textSize = fontSizePx
        val lineHeight = fontSizePx * 1.28f

        val nativeCanvas = drawContext.canvas.nativeCanvas
        for (item in danmakuList) {
            val elapsed = currentTimeSec - item.timeSec
            val dur = if (item.mode == 4 || item.mode == 5) fixedDurationSec else scrollDurationSec
            if (elapsed < 0f || elapsed > dur) continue

            val textWidth = fillPaint.measureText(item.text)
            val lane = lanesMap[item.id] ?: 0
            val rgb = item.color and 0x00FFFFFF
            fillPaint.color = (alphaInt shl 24) or rgb
            strokePaint.alpha = (alphaInt * 0.72f).toInt()

            val x: Float
            val y: Float
            when (item.mode) {
                5 -> { // Top fixed
                    x = (width - textWidth) / 2f
                    y = lineHeight * (lane + 1)
                }
                4 -> { // Bottom fixed
                    x = (width - textWidth) / 2f
                    y = height - lineHeight * (lane + 1.2f)
                }
                else -> { // Scrolling
                    val progress = elapsed / scrollDurationSec
                    x = width - progress * (width + textWidth)
                    y = lineHeight * (lane + 1)
                }
            }
            if (y < fontSizePx || y > height - 8f) continue
            nativeCanvas.drawText(item.text, x, y, strokePaint)
            nativeCanvas.drawText(item.text, x, y, fillPaint)
        }
    }
}
