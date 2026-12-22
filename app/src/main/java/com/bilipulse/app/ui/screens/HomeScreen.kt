package com.bilipulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.NoticeBanner
import com.bilipulse.app.ui.components.UserAvatar
import com.bilipulse.app.ui.components.VideoCardItem
import com.bilipulse.app.ui.components.VideoRowItem
import com.bilipulse.app.ui.theme.BiliPink
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repo: BiliRepository,
    onVideoClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val user by repo.currentUser.collectAsState()
    val isDemoMode by repo.isDemoMode.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var freshIdx by remember { mutableIntStateOf(1) }
    var rcmdVideos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var popularVideos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun loadData(tab: Int, forceRefresh: Boolean = false) {
        scope.launch {
            isLoading = true
            notice = null
            if (tab == 0) {
                if (forceRefresh) freshIdx++
                val res = repo.getHomeRecommendations(freshIdx)
                rcmdVideos = res.data
                notice = res.notice
            } else {
                val res = repo.getPopularVideos(1)
                popularVideos = res.data
                notice = res.notice
            }
            isLoading = false
        }
    }

    LaunchedEffect(selectedTab, isDemoMode) {
        loadData(selectedTab)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header with Search Pill
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        url = user.face,
                        name = if (user.isLoggedIn) user.uname else "B",
                        size = 34.dp,
                        onClick = onProfileClick
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onSearchClick)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "搜尋",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "搜尋影片、BV 號或 UP 主…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    if (isDemoMode) {
                        Surface(
                            color = BiliPink.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "示範",
                                color = BiliPink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = { loadData(selectedTab, forceRefresh = true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "重新整理",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = BiliPink,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = BiliPink,
                            height = 2.5.dp
                        )
                    }
                ) {
                    listOf("推薦", "熱門").forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == index) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }
            }
        }

        if (isLoading) {
            LoadingState("正在取得影片內容…")
        } else if (selectedTab == 0) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                notice?.let { msg ->
                    item(span = { GridItemSpan(2) }) {
                        NoticeBanner(text = msg)
                    }
                }
                items(rcmdVideos, key = { it.bvid }) { video ->
                    VideoCardItem(
                        video = video,
                        onClick = { onVideoClick(video.bvid) }
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                notice?.let { msg ->
                    item { NoticeBanner(text = msg) }
                }
                itemsIndexed(popularVideos, key = { _, v -> v.bvid }) { index, video ->
                    Box {
                        VideoRowItem(
                            video = video,
                            onClick = { onVideoClick(video.bvid) },
                            subtitleExtra = "熱門 #${index + 1}"
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                }
            }
        }
    }
}
