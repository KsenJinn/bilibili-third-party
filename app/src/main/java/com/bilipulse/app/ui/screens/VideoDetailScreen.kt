package com.bilipulse.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SubtitlesOff
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.bilipulse.app.data.model.CommentItem
import com.bilipulse.app.data.model.DanmakuItem
import com.bilipulse.app.data.model.FormatUtils
import com.bilipulse.app.data.model.VideoDetail
import com.bilipulse.app.data.model.VideoStream
import com.bilipulse.app.data.network.BiliApiClient
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.BiliImage
import com.bilipulse.app.ui.components.CommentHeaderRow
import com.bilipulse.app.ui.components.CommentInputBar
import com.bilipulse.app.ui.components.CommentItemCard
import com.bilipulse.app.ui.components.DanmakuOverlay
import com.bilipulse.app.ui.components.EmptyState
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.NoticeBanner
import com.bilipulse.app.ui.components.SubRepliesBottomSheet
import com.bilipulse.app.ui.components.UserAvatar
import com.bilipulse.app.ui.theme.BiliBlue
import com.bilipulse.app.ui.theme.BiliPink
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun VideoDetailScreen(
    bvid: String,
    repo: BiliRepository,
    onBack: () -> Unit,
    onUserClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val defaultDanmaku by repo.danmakuEnabled.collectAsState()

    var detail by remember { mutableStateOf<VideoDetail?>(null) }
    var isDemoSource by remember { mutableStateOf(false) }
    var selectedCid by remember { mutableStateOf(0L) }
    var stream by remember { mutableStateOf<VideoStream?>(null) }
    var danmakuList by remember { mutableStateOf<List<DanmakuItem>>(emptyList()) }
    var notice by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Player UI states
    var isFullscreen by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var danmakuEnabled by remember { mutableStateOf(defaultDanmaku) }
    var showControls by remember { mutableStateOf(true) }
    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var durationSec by remember { mutableFloatStateOf(60f) }

    // Tabs: 0 = 簡介, 1 = 評論
    var selectedTab by remember { mutableIntStateOf(1) } // Highlight Comments directly as requested!
    var descExpanded by remember { mutableStateOf(false) }

    // Comment states
    var comments by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var commentTotal by remember { mutableIntStateOf(0) }
    var commentSort by remember { mutableIntStateOf(3) }
    var commentsLoading by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<CommentItem?>(null) }
    var activeSubSheetRoot by remember { mutableStateOf<CommentItem?>(null) }
    var subReplies by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var subLoading by remember { mutableStateOf(false) }

    // ExoPlayer setup with OkHttp DataSource carrying Referer/User-Agent
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Load video detail & initial comments
    LaunchedEffect(bvid) {
        isLoading = true
        val res = repo.getVideoDetail(bvid)
        detail = res.data
        isDemoSource = res.isFromDemo
        notice = res.notice
        selectedCid = res.data.cid
        durationSec = (res.data.pages.firstOrNull()?.durationSec ?: 60).toFloat().coerceAtLeast(1f)
        isLoading = false
    }

    // Load stream + danmaku when cid changes
    LaunchedEffect(selectedCid) {
        if (selectedCid == 0L) return@LaunchedEffect
        val streamRes = repo.getPlayStream(bvid, selectedCid)
        stream = streamRes.data
        danmakuList = repo.getDanmaku(selectedCid, bvid)

        val s = streamRes.data
        if (!s.isDemo && s.videoUrl.isNotBlank()) {
            val dataSourceFactory = OkHttpDataSource.Factory(repo.api.okHttpClient)
                .setDefaultRequestProperties(
                    mapOf(
                        "Referer" to BiliApiClient.REFERER,
                        "User-Agent" to BiliApiClient.USER_AGENT
                    )
                )
            val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(s.videoUrl)))
            val mediaSource = if (s.isDash && !s.audioUrl.isNullOrBlank()) {
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(s.audioUrl)))
                MergingMediaSource(videoSource, audioSource)
            } else {
                videoSource
            }
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            isPlaying = true
        }
    }

    // Update playback time clock (real ExoPlayer or smooth demo timer)
    LaunchedEffect(isPlaying, stream?.isDemo) {
        while (true) {
            if (stream?.isDemo == false) {
                isPlaying = exoPlayer.isPlaying
                currentTimeSec = exoPlayer.currentPosition / 1000f
                val d = exoPlayer.duration
                if (d > 0) durationSec = d / 1000f
            } else if (isPlaying) {
                currentTimeSec += 0.1f
                if (currentTimeSec >= 24f) currentTimeSec = 0f // loop demo danmaku smoothly
            }
            delay(100L)
        }
    }

    // Load comments when detail or sort changes
    fun loadComments(oid: Long, sort: Int) {
        if (oid == 0L) return
        scope.launch {
            commentsLoading = true
            val res = repo.getComments(oid = oid, type = 1, sortMode = sort, isDemoSource = isDemoSource)
            comments = res.data.items
            commentTotal = res.data.totalCount.coerceAtLeast(res.data.items.size)
            commentsLoading = false
        }
    }

    LaunchedEffect(detail?.aid, commentSort) {
        detail?.aid?.let { loadComments(it, commentSort) }
    }

    fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        val act = context as? Activity
        act?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Player Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (isFullscreen) it.fillMaxSize() else it.aspectRatio(16f / 9f) }
                .background(Color.Black)
                .clickable { showControls = !showControls }
        ) {
            if (stream?.isDemo == false && !stream?.videoUrl.isNullOrBlank()) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            player = exoPlayer
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Demo / fallback preview surface with animated danmaku clock
                BiliImage(
                    url = detail?.cover.orEmpty(),
                    contentDescription = detail?.title,
                    seed = bvid,
                    labelHint = "示範播放預覽 · 彈幕即時同步中",
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Danmaku Canvas Layer
            DanmakuOverlay(
                danmakuList = danmakuList,
                currentTimeSec = currentTimeSec,
                enabled = danmakuEnabled,
                modifier = Modifier.fillMaxSize()
            )

            // Overlay Controls
            if (showControls) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent))
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (isFullscreen) toggleFullscreen() else onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                        }
                        Text(
                            text = detail?.bvid ?: bvid,
                            color = Color.White,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = stream?.qualityDesc ?: "HD",
                                color = Color.White,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            if (stream?.isDemo == false) {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            } else {
                                isPlaying = !isPlaying
                            }
                        }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "播放/暫停",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = FormatUtils.formatDuration(currentTimeSec.toInt()),
                            color = Color.White,
                            fontSize = 11.sp
                        )
                        Slider(
                            value = currentTimeSec.coerceIn(0f, durationSec),
                            onValueChange = { v ->
                                currentTimeSec = v
                                if (stream?.isDemo == false) {
                                    exoPlayer.seekTo((v * 1000f).toLong())
                                }
                            },
                            valueRange = 0f..durationSec,
                            colors = SliderDefaults.colors(
                                thumbColor = BiliPink,
                                activeTrackColor = BiliPink,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        )
                        Text(
                            text = FormatUtils.formatDuration(durationSec.toInt()),
                            color = Color.White,
                            fontSize = 11.sp
                        )
                        IconButton(onClick = { danmakuEnabled = !danmakuEnabled }) {
                            Icon(
                                imageVector = if (danmakuEnabled) Icons.Outlined.Subtitles else Icons.Outlined.SubtitlesOff,
                                contentDescription = "彈幕開關",
                                tint = if (danmakuEnabled) BiliPink else Color.White
                            )
                        }
                        IconButton(onClick = { toggleFullscreen() }) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "全螢幕",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        if (isFullscreen) return@Column

        // Tabs: 簡介 / 評論
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = BiliPink,
                        height = 2.5.dp
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "簡介",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "評論 ${if (commentTotal > 0) FormatUtils.formatCount(commentTotal) else ""}".trim(),
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (isLoading || detail == null) {
                LoadingState("正在載入影片資訊…")
            } else {
                val vd = detail!!
                if (selectedTab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        notice?.let { msg -> item { NoticeBanner(text = msg) } }
                        item {
                            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    // Owner Row
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onUserClick(vd.ownerMid) }
                                    ) {
                                        UserAvatar(url = vd.ownerFace, name = vd.ownerName, size = 40.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = vd.ownerName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BiliPink
                                            )
                                            Text(
                                                text = "點擊進入 UP 主主頁與動態",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = BiliPink.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Text(
                                                text = "主頁",
                                                color = BiliPink,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = vd.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "${FormatUtils.formatCount(vd.viewCount)} 觀看",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "${FormatUtils.formatCount(vd.danmakuCount)} 彈幕",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = FormatUtils.formatRelativeTime(vd.pubDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (vd.desc.isNotBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = vd.desc,
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = if (descExpanded) Int.MAX_VALUE else 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable { descExpanded = !descExpanded }
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    // Action buttons: Like / Coin / Favorite / Share
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceAround
                                    ) {
                                        VideoActionButton(
                                            icon = if (vd.isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                            label = FormatUtils.formatCount(vd.likeCount),
                                            active = vd.isLiked,
                                            onClick = {
                                                scope.launch {
                                                    val next = !vd.isLiked
                                                    repo.likeVideo(vd.aid, next)
                                                    detail = vd.copy(
                                                        isLiked = next,
                                                        likeCount = (vd.likeCount + if (next) 1 else -1).coerceAtLeast(0)
                                                    )
                                                }
                                            }
                                        )
                                        VideoActionButton(
                                            icon = Icons.Outlined.MonetizationOn,
                                            label = FormatUtils.formatCount(vd.coinCount),
                                            active = vd.isCoined,
                                            onClick = {
                                                scope.launch {
                                                    if (!vd.isCoined) {
                                                        repo.coinVideo(vd.aid)
                                                        detail = vd.copy(isCoined = true, coinCount = vd.coinCount + 1)
                                                        snackbarHostState.showSnackbar("已投幣支持 UP 主！")
                                                    }
                                                }
                                            }
                                        )
                                        VideoActionButton(
                                            icon = if (vd.isFav) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            label = FormatUtils.formatCount(vd.favCount),
                                            active = vd.isFav,
                                            onClick = {
                                                scope.launch {
                                                    val added = repo.toggleFavoriteVideo(vd.bvid, vd.aid)
                                                    detail = vd.copy(
                                                        isFav = added,
                                                        favCount = (vd.favCount + if (added) 1 else -1).coerceAtLeast(0)
                                                    )
                                                    snackbarHostState.showSnackbar(if (added) "已加入收藏" else "已取消收藏")
                                                }
                                            }
                                        )
                                        VideoActionButton(
                                            icon = Icons.Outlined.Share,
                                            label = "分享",
                                            active = false,
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "${vd.title} https://www.bilibili.com/video/${vd.bvid}")
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "分享影片"))
                                            }
                                        )
                                    }

                                    // Multi-part pages selector
                                    if (vd.pages.size > 1) {
                                        Spacer(Modifier.height(14.dp))
                                        Text("分P選集", style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.height(6.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(vd.pages, key = { it.cid }) { page ->
                                                val isSel = page.cid == selectedCid
                                                FilterChip(
                                                    selected = isSel,
                                                    onClick = { selectedCid = page.cid },
                                                    label = { Text("P${page.page} ${page.part}", maxLines = 1) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = BiliPink.copy(alpha = 0.14f),
                                                        selectedLabelColor = BiliPink
                                                    ),
                                                    border = null
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Comments Tab
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            notice?.let { msg -> item { NoticeBanner(text = msg) } }
                            item {
                                CommentHeaderRow(
                                    totalCount = commentTotal,
                                    sortMode = commentSort,
                                    onSortChange = { commentSort = it }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                            }
                            if (commentsLoading) {
                                item { LoadingState("正在載入評論區…") }
                            } else if (comments.isEmpty()) {
                                item { EmptyState("還沒有評論", "來搶沙發發表第一則留言吧！") }
                            } else {
                                items(comments, key = { it.rpid }) { c ->
                                    CommentItemCard(
                                        comment = c,
                                        onLike = {
                                            val nextLiked = !c.isLiked
                                            comments = comments.map {
                                                if (it.rpid == c.rpid) {
                                                    it.copy(
                                                        isLiked = nextLiked,
                                                        likeCount = (it.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                                    )
                                                } else it
                                            }
                                            scope.launch {
                                                repo.likeComment(vd.aid, 1, c.rpid, nextLiked, isDemoSource)
                                            }
                                        },
                                        onReply = { replyTarget = c },
                                        onOpenSubReplies = {
                                            activeSubSheetRoot = c
                                            scope.launch {
                                                subLoading = true
                                                val (subs, _) = repo.getSubReplies(
                                                    oid = vd.aid,
                                                    type = 1,
                                                    rootId = c.rpid,
                                                    isDemoSource = isDemoSource
                                                )
                                                subReplies = if (subs.isNotEmpty()) subs else c.subReplies
                                                subLoading = false
                                            }
                                        },
                                        onUserClick = onUserClick
                                    )
                                }
                            }
                        }

                        CommentInputBar(
                            replyTargetName = replyTarget?.userName,
                            onCancelReply = { replyTarget = null },
                            onSend = { text ->
                                scope.launch {
                                    val target = replyTarget
                                    val res = repo.postComment(
                                        oid = vd.aid,
                                        type = 1,
                                        message = text,
                                        rootId = if (target != null) (if (target.rootId > 0L) target.rootId else target.rpid) else 0L,
                                        parentId = target?.rpid ?: 0L,
                                        isDemoSource = isDemoSource
                                    )
                                    res.onSuccess { newComment ->
                                        if (target == null) {
                                            comments = listOf(newComment) + comments
                                            commentTotal += 1
                                        } else {
                                            comments = comments.map {
                                                if (it.rpid == target.rpid) {
                                                    it.copy(
                                                        subReplies = it.subReplies + newComment,
                                                        replyCount = it.replyCount + 1
                                                    )
                                                } else it
                                            }
                                        }
                                        replyTarget = null
                                        snackbarHostState.showSnackbar("評論已送出")
                                    }.onFailure { e ->
                                        snackbarHostState.showSnackbar("發送失敗：${e.message}")
                                    }
                                }
                            }
                        )
                    }
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    // Sub-replies Bottom Sheet (樓中樓)
    activeSubSheetRoot?.let { root ->
        val vd = detail
        SubRepliesBottomSheet(
            rootComment = root,
            subReplies = subReplies,
            isLoading = subLoading,
            onDismiss = { activeSubSheetRoot = null },
            onLikeComment = { target ->
                val nextLiked = !target.isLiked
                subReplies = subReplies.map {
                    if (it.rpid == target.rpid) {
                        it.copy(
                            isLiked = nextLiked,
                            likeCount = (it.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                        )
                    } else it
                }
                if (vd != null) {
                    scope.launch { repo.likeComment(vd.aid, 1, target.rpid, nextLiked, isDemoSource) }
                }
            },
            onSendReply = { msg, target ->
                if (vd == null) return@SubRepliesBottomSheet
                scope.launch {
                    val res = repo.postComment(
                        oid = vd.aid,
                        type = 1,
                        message = msg,
                        rootId = root.rpid,
                        parentId = target.rpid,
                        isDemoSource = isDemoSource
                    )
                    res.onSuccess { newReply ->
                        subReplies = subReplies + newReply
                        comments = comments.map {
                            if (it.rpid == root.rpid) {
                                it.copy(subReplies = subReplies, replyCount = it.replyCount + 1)
                            } else it
                        }
                    }
                }
            },
            onUserClick = onUserClick
        )
    }
}

@Composable
private fun VideoActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val tint = if (active) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
