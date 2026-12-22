package com.bilipulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.DynamicCard
import com.bilipulse.app.ui.components.EmptyState
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.NoticeBanner
import com.bilipulse.app.ui.theme.BiliPink
import kotlinx.coroutines.launch

@Composable
fun DynamicsScreen(
    repo: BiliRepository,
    onDynamicClick: (String) -> Unit,
    onVideoClick: (String) -> Unit,
    onUserClick: (Long) -> Unit,
    onLoginClick: () -> Unit
) {
    val user by repo.currentUser.collectAsState()
    val isDemoMode by repo.isDemoMode.collectAsState()
    val scope = rememberCoroutineScope()

    var filterKey by remember { mutableStateOf("all") }
    var dynamics by remember { mutableStateOf<List<DynamicItem>>(emptyList()) }
    var nextOffset by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun loadFeed(reset: Boolean = true) {
        scope.launch {
            if (reset) isLoading = true
            val apiFilter = when (filterKey) {
                "video" -> "video"
                "article" -> "article"
                else -> "all"
            }
            val res = repo.getDynamicFeed(
                offset = if (reset) null else nextOffset,
                typeFilter = apiFilter
            )
            val filtered = when (filterKey) {
                "draw" -> res.data.items.filter { it.images.isNotEmpty() || it.type.name == "DRAW" }
                "forward" -> res.data.items.filter { it.type.name == "FORWARD" }
                else -> res.data.items
            }
            dynamics = if (reset) filtered else (dynamics + filtered).distinctBy { it.id }
            nextOffset = res.data.offset
            hasMore = res.data.hasMore
            notice = res.notice
            isLoading = false
        }
    }

    LaunchedEffect(filterKey, user.isLoggedIn, isDemoMode) {
        loadFeed(reset = true)
    }

    val filterOptions = listOf(
        "all" to "全部",
        "video" to "影片",
        "draw" to "圖文",
        "forward" to "轉發"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "動態",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    if (!user.isLoggedIn) {
                        TextButton(onClick = onLoginClick) {
                            Icon(
                                imageVector = Icons.Outlined.QrCodeScanner,
                                contentDescription = null,
                                tint = BiliPink
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("登入看關注", color = BiliPink, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    IconButton(onClick = { loadFeed(reset = true) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "重新整理")
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterOptions) { (key, label) ->
                        FilterChip(
                            selected = filterKey == key,
                            onClick = { filterKey = key },
                            label = { Text(label) },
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

        if (isLoading) {
            LoadingState("正在載入動態流…")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                notice?.let { msg ->
                    item {
                        NoticeBanner(
                            text = msg,
                            actionLabel = if (!user.isLoggedIn) "登入" else null,
                            onAction = if (!user.isLoggedIn) onLoginClick else null
                        )
                    }
                }
                if (dynamics.isEmpty()) {
                    item {
                        EmptyState("目前沒有符合篩選的動態", "切換篩選條件或重新整理試試")
                    }
                } else {
                    items(dynamics, key = { it.id }) { item ->
                        DynamicCard(
                            item = item,
                            onCardClick = { onDynamicClick(item.id) },
                            onVideoClick = onVideoClick,
                            onUserClick = onUserClick,
                            onCommentClick = { onDynamicClick(item.id) },
                            onLikeClick = {
                                dynamics = dynamics.map { d ->
                                    if (d.id == item.id) {
                                        val nextLiked = !d.isLiked
                                        d.copy(
                                            isLiked = nextLiked,
                                            likeCount = (d.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                        )
                                    } else d
                                }
                            }
                        )
                    }
                    if (hasMore && !nextOffset.isNullOrBlank()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                TextButton(onClick = { loadFeed(reset = false) }) {
                                    Text("載入更多動態", color = BiliPink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
