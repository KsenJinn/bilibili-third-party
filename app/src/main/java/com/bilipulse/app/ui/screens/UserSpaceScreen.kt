package com.bilipulse.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.model.FormatUtils
import com.bilipulse.app.data.model.UserProfile
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.DynamicCard
import com.bilipulse.app.ui.components.EmptyState
import com.bilipulse.app.ui.components.LevelBadge
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.UserAvatar
import com.bilipulse.app.ui.components.VideoRowItem
import com.bilipulse.app.ui.theme.BiliBlue
import com.bilipulse.app.ui.theme.BiliPink
import kotlinx.coroutines.launch

@Composable
fun UserSpaceScreen(
    mid: Long,
    repo: BiliRepository,
    onBack: () -> Unit,
    onVideoClick: (String) -> Unit,
    onDynamicClick: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var dynamics by remember { mutableStateOf<List<DynamicItem>>(emptyList()) }
    var videos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = 動態, 1 = 影片
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(mid) {
        isLoading = true
        profile = repo.getUserProfile(mid).data
        dynamics = repo.getSpaceDynamics(mid).data.items
        videos = repo.getSpaceVideos(mid).data
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isLoading || profile == null) {
            LoadingState("正在載入 UP 主空間…")
        } else {
            val p = profile!!
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    // Header Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(Brush.linearGradient(listOf(BiliPink, BiliBlue)))
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(url = p.face, name = p.name, size = 62.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                LevelBadge(p.level)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "關注 ${FormatUtils.formatCount(p.followingCount)} · 粉絲 ${FormatUtils.formatCount(p.followerCount)} · 獲讚 ${FormatUtils.formatCount(p.likeCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (p.isFollowed) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val nowFollowed = repo.toggleFollow(p.mid, false)
                                        profile = p.copy(isFollowed = nowFollowed)
                                    }
                                }
                            ) { Text("已關注") }
                        } else {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val nowFollowed = repo.toggleFollow(p.mid, true)
                                        profile = p.copy(isFollowed = nowFollowed)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
                            ) { Text("+ 關注") }
                        }
                    }
                    if (p.sign.isNotBlank()) {
                        Text(
                            text = p.sign,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))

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
                        listOf("動態 (${dynamics.size})", "影片 (${videos.size})").forEachIndexed { idx, title ->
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

            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedTab == 0) {
                    if (dynamics.isEmpty()) {
                        item { EmptyState("該 UP 主暫無公開動態") }
                    } else {
                        items(dynamics, key = { it.id }) { item ->
                            DynamicCard(
                                item = item,
                                onCardClick = { onDynamicClick(item.id) },
                                onVideoClick = onVideoClick,
                                onUserClick = {},
                                onCommentClick = { onDynamicClick(item.id) },
                                onLikeClick = {
                                    dynamics = dynamics.map { d ->
                                        if (d.id == item.id) {
                                            val next = !d.isLiked
                                            d.copy(
                                                isLiked = next,
                                                likeCount = (d.likeCount + if (next) 1 else -1).coerceAtLeast(0)
                                            )
                                        } else d
                                    }
                                }
                            )
                        }
                    }
                } else {
                    if (videos.isEmpty()) {
                        item { EmptyState("該 UP 主暫無公開影片") }
                    } else {
                        items(videos, key = { it.bvid }) { v ->
                            VideoRowItem(video = v, onClick = { onVideoClick(v.bvid) })
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                        }
                    }
                }
            }
        }
    }
}
