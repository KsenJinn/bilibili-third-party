package com.bilipulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilipulse.app.data.model.FormatUtils
import com.bilipulse.app.data.model.SearchUser
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.EmptyState
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.NoticeBanner
import com.bilipulse.app.ui.components.UserAvatar
import com.bilipulse.app.ui.components.VideoRowItem
import com.bilipulse.app.ui.theme.BiliPink
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    repo: BiliRepository,
    onBack: () -> Unit,
    onVideoClick: (String) -> Unit,
    onUserClick: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var submittedQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var hotKeywords by remember { mutableStateOf<List<String>>(emptyList()) }
    var history by remember { mutableStateOf(repo.prefs.getSearchHistory()) }
    var videos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var users by remember { mutableStateOf<List<SearchUser>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        hotKeywords = repo.getHotSearchKeywords()
    }

    fun executeSearch(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        // Direct BV number navigation
        if (trimmed.startsWith("BV", ignoreCase = true) && trimmed.length >= 10 && !trimmed.contains(" ")) {
            onVideoClick(trimmed)
            return
        }
        query = trimmed
        submittedQuery = trimmed
        scope.launch {
            isLoading = true
            val vRes = repo.searchVideos(trimmed)
            val uRes = repo.searchUsers(trimmed)
            videos = vRes.data
            users = uRes.data
            notice = vRes.notice
            history = repo.prefs.getSearchHistory()
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("輸入關鍵字或 BV 號") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                submittedQuery = ""
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "清除")
                            }
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BiliPink,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { executeSearch(query) }),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { executeSearch(query) }) {
                    Text("搜尋", color = BiliPink, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (submittedQuery.isBlank()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (history.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("搜尋紀錄", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                repo.prefs.clearSearchHistory()
                                history = emptyList()
                            }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "清除紀錄")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            history.forEach { term ->
                                AssistChip(
                                    onClick = { executeSearch(term) },
                                    label = { Text(term) }
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
                item {
                    Text("熱門搜尋", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        hotKeywords.forEach { kw ->
                            AssistChip(
                                onClick = { executeSearch(kw) },
                                label = { Text(kw) }
                            )
                        }
                    }
                }
            }
        } else {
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
                listOf("影片 (${videos.size})", "UP 主 (${users.size})").forEachIndexed { idx, title ->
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

            if (isLoading) {
                LoadingState("搜尋中…")
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    notice?.let { msg -> item { NoticeBanner(text = msg) } }
                    if (selectedTab == 0) {
                        if (videos.isEmpty()) {
                            item { EmptyState("找不到相關影片") }
                        } else {
                            items(videos, key = { it.bvid }) { video ->
                                VideoRowItem(video = video, onClick = { onVideoClick(video.bvid) })
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                            }
                        }
                    } else {
                        if (users.isEmpty()) {
                            item { EmptyState("找不到相關 UP 主") }
                        } else {
                            items(users, key = { it.mid }) { up ->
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
                                        UserAvatar(url = up.face, name = up.uname, size = 46.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(up.uname, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "粉絲 ${FormatUtils.formatCount(up.fans)} · 影片 ${up.videos}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (up.sign.isNotBlank()) {
                                                Text(
                                                    text = up.sign,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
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
