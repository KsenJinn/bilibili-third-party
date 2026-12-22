package com.bilipulse.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.model.DynamicType
import com.bilipulse.app.data.model.DynamicVideo
import com.bilipulse.app.data.model.FormatUtils
import com.bilipulse.app.ui.theme.BiliBlue
import com.bilipulse.app.ui.theme.BiliPink

@Composable
fun DynamicCard(
    item: DynamicItem,
    onCardClick: () -> Unit,
    onVideoClick: (String) -> Unit,
    onUserClick: (Long) -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewImageUrl by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Author Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    url = item.authorAvatar,
                    name = item.authorName,
                    size = 40.dp,
                    onClick = { onUserClick(item.authorMid) }
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onUserClick(item.authorMid) }
                ) {
                    Text(
                        text = item.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = BiliPink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(item.pubTimeDesc)
                            if (item.authorVerify.isNotBlank()) append(" · ${item.authorVerify}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val typeLabel = when (item.type) {
                    DynamicType.VIDEO -> "投稿影片"
                    DynamicType.DRAW -> "圖文動態"
                    DynamicType.FORWARD -> "轉發"
                    DynamicType.ARTICLE -> "專欄"
                    DynamicType.WORD -> "文字動態"
                    DynamicType.OTHER -> "動態"
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Dynamic Body Text
            if (item.text.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Image Grid (Draw / Opus)
            if (item.images.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                DynamicImageGrid(
                    images = item.images,
                    onImageClick = { previewImageUrl = it }
                )
            }

            // Embedded Video Card
            item.video?.let { vid ->
                Spacer(Modifier.height(10.dp))
                DynamicVideoPreview(video = vid, onClick = { onVideoClick(vid.bvid) })
            }

            // Article / Column Card
            if (!item.articleTitle.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = BiliBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Article,
                                    contentDescription = null,
                                    tint = BiliBlue
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.articleTitle,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!item.articleSummary.isNullOrBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = item.articleSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Forwarded Original Dynamic
            item.forwardOrig?.let { orig ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "@${orig.authorName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BiliBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onUserClick(orig.authorMid) }
                        )
                        if (orig.text.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = orig.text,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (orig.images.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            DynamicImageGrid(
                                images = orig.images.take(3),
                                onImageClick = { previewImageUrl = it }
                            )
                        }
                        orig.video?.let { origVid ->
                            Spacer(Modifier.height(6.dp))
                            DynamicVideoPreview(video = origVid, onClick = { onVideoClick(origVid.bvid) })
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
            Spacer(Modifier.height(8.dp))

            // Action Bar: Forward / Comment / Like
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCardClick)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = "轉發",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (item.forwardCount > 0) FormatUtils.formatCount(item.forwardCount) else "轉發",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCommentClick)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "評論",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (item.commentCount > 0) FormatUtils.formatCount(item.commentCount) else "評論",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onLikeClick)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (item.isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "按讚",
                        tint = if (item.isLiked) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (item.likeCount > 0) FormatUtils.formatCount(item.likeCount) else "讚",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.isLiked) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    previewImageUrl?.let { img ->
        ImagePreviewDialog(url = img, onDismiss = { previewImageUrl = null })
    }
}

@Composable
private fun DynamicImageGrid(
    images: List<String>,
    onImageClick: (String) -> Unit
) {
    val display = images.take(9)
    if (display.size == 1) {
        BiliImage(
            url = display[0],
            contentDescription = "動態圖片",
            seed = display[0],
            labelHint = "點擊放大",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onImageClick(display[0]) }
        )
    } else {
        val cols = if (display.size == 2 || display.size == 4) 2 else 3
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            display.chunked(cols).forEach { rowImages ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowImages.forEach { img ->
                        BiliImage(
                            url = img,
                            contentDescription = "動態圖片",
                            seed = img,
                            labelHint = "攝影圖集",
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onImageClick(img) }
                        )
                    }
                    repeat(cols - rowImages.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicVideoPreview(
    video: DynamicVideo,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                BiliImage(
                    url = video.cover,
                    contentDescription = video.title,
                    seed = video.bvid,
                    labelHint = video.durationText,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "播放影片",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                if (video.durationText.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = video.durationText,
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (video.viewText.isNotBlank() || video.danmakuText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            if (video.viewText.isNotBlank()) append("${video.viewText} 觀看")
                            if (video.viewText.isNotBlank() && video.danmakuText.isNotBlank()) append(" · ")
                            if (video.danmakuText.isNotBlank()) append("${video.danmakuText} 彈幕")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
