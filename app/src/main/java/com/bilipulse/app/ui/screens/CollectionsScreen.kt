package com.bilipulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilipulse.app.data.model.FavFolder
import com.bilipulse.app.data.model.FormatUtils
import com.bilipulse.app.data.model.HistoryItem
import com.bilipulse.app.data.model.SearchUser
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.EmptyState
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.UserAvatar
import com.bilipulse.app.ui.components.VideoRowItem
import com.bilipulse.app.ui.theme.BiliBlue
import com.bilipulse.app.ui.theme.BiliPink
import kotlinx.coroutines.launch

@Composable
fun CollectionsScreen(
    repo: BiliRepository,
    onVideoClick: (String) -> Unit,
    onUserClick: (Long) -> Unit
) {
    val user by repo.currentUser.collectAsState()
    val isDemoMode by repo.isDemoMode.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var folders by remember { mutableStateOf<List<FavFolder>>(emptyList()) }
    var selectedFolder by remember { mutableStateOf<FavFolder?>(null) }
    var favVideos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var history by remember { mutableStateOf<List<HistoryItem>>(emptyList()) }
    var followings by remember { mutableStateOf<List<SearchUser>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(selectedTab, user.isLoggedIn, isDemoMode) {
        isLoading = true
        when (selectedTab) {
            0 -> {
                val res = repo.getFavoriteFolders()
                folders = res.data
                val first = res.data.firstOrNull()
                selectedFolder = first
                favVideos = if (first != null) repo.getFavoriteVideos(first.id).data else emptyList()
            }
            1 -> {
                history = repo.getWatchHistory().data
            }
            2 -> {
                followings = repo.getFollowings().data
            }
        }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column {
                Text(
                    text = "收藏與關注",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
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
                    listOf("收藏夾", "歷史紀錄", "關注列表").forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == idx) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }
            }
        }

        if (isLoading) {
            LoadingState()
        } else {
            when (selectedTab) {
                0 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(folders, key = { it.id }) { folder ->
                            val isSelected = selectedFolder?.id == folder.id
                            Surface(
                                color = if (isSelected) BiliPink.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedFolder = folder
                                        scope.launch {
                                            favVideos = repo.getFavoriteVideos(folder.id).data
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (isSelected) BiliPink.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = if (isSelected) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) BiliPink else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${folder.mediaCount} 支影片${if (folder.intro.isNotBlank()) " · ${folder.intro}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                        }
                        if (favVideos.isNotEmpty()) {
                            item {
                                Text(
                                    text = "${selectedFolder?.title ?: "收藏"} 內容",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            items(favVideos, key = { "fav_${it.bvid}" }) { video ->
                                VideoRowItem(video = video, onClick = { onVideoClick(video.bvid) })
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                            }
                        } else {
                            item { EmptyState("收藏夾目前是空的") }
                        }
                    }
                }
                1 -> {
                    if (history.isEmpty()) {
                        EmptyState("尚無觀看紀錄", "觀看過的影片會自動記錄在這裡")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(history, key = { it.bvid }) { h ->
                                VideoRowItem(
                                    video = VideoCard(
                                        bvid = h.bvid,
                                        aid = h.aid,
                                        cid = h.cid,
                                        title = h.title,
                                        cover = h.cover,
                                        ownerMid = h.ownerMid,
                                        ownerName = h.ownerName,
                                        durationSec = h.durationSec
                                    ),
                                    onClick = { onVideoClick(h.bvid) },
                                    subtitleExtra = FormatUtils.formatRelativeTime(h.viewAt)
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                            }
                        }
                    }
                }
                2 -> {
                    if (followings.isEmpty()) {
                        EmptyState("關注列表為空")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(followings, key = { it.mid }) { up ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onUserClick(up.mid) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(url = up.face, name = up.uname, size = 44.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = up.uname,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = up.sign.ifBlank { "點擊查看該 UP 主的動態與影片" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "查看動態",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BiliBlue
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
