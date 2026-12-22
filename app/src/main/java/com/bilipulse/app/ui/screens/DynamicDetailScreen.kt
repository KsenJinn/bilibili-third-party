package com.bilipulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bilipulse.app.data.model.CommentItem
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.components.CommentHeaderRow
import com.bilipulse.app.ui.components.CommentInputBar
import com.bilipulse.app.ui.components.CommentItemCard
import com.bilipulse.app.ui.components.DynamicCard
import com.bilipulse.app.ui.components.EmptyState
import com.bilipulse.app.ui.components.LoadingState
import com.bilipulse.app.ui.components.SubRepliesBottomSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicDetailScreen(
    dynamicId: String,
    repo: BiliRepository,
    onBack: () -> Unit,
    onVideoClick: (String) -> Unit,
    onUserClick: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var dynamicItem by remember { mutableStateOf<DynamicItem?>(null) }
    var isDemoSource by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    var comments by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var commentTotal by remember { mutableIntStateOf(0) }
    var sortMode by remember { mutableIntStateOf(3) }
    var commentsLoading by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<CommentItem?>(null) }

    var activeSubSheetRoot by remember { mutableStateOf<CommentItem?>(null) }
    var subReplies by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var subLoading by remember { mutableStateOf(false) }

    LaunchedEffect(dynamicId) {
        isLoading = true
        val res = repo.getDynamicDetail(dynamicId)
        dynamicItem = res.data
        isDemoSource = res.isFromDemo
        isLoading = false
    }

    LaunchedEffect(dynamicItem?.commentOid, dynamicItem?.commentType, sortMode) {
        val d = dynamicItem ?: return@LaunchedEffect
        if (d.commentOid == 0L) return@LaunchedEffect
        commentsLoading = true
        val cRes = repo.getComments(
            oid = d.commentOid,
            type = d.commentType,
            sortMode = sortMode,
            isDemoSource = isDemoSource
        )
        comments = cRes.data.items
        commentTotal = cRes.data.totalCount.coerceAtLeast(cRes.data.items.size)
        commentsLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("動態詳情與評論") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            dynamicItem?.let { d ->
                CommentInputBar(
                    replyTargetName = replyTarget?.userName,
                    onCancelReply = { replyTarget = null },
                    onSend = { text ->
                        scope.launch {
                            val target = replyTarget
                            val res = repo.postComment(
                                oid = d.commentOid,
                                type = d.commentType,
                                message = text,
                                rootId = if (target != null) (if (target.rootId > 0L) target.rootId else target.rpid) else 0L,
                                parentId = target?.rpid ?: 0L,
                                isDemoSource = isDemoSource
                            )
                            res.onSuccess { newComment ->
                                if (target == null) {
                                    comments = listOf(newComment) + comments
                                    commentTotal += 1
                                    dynamicItem = d.copy(commentCount = d.commentCount + 1)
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
                                snackbarHostState.showSnackbar("評論已發表")
                            }.onFailure { e ->
                                snackbarHostState.showSnackbar("發表失敗：${e.message}")
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (isLoading) {
                LoadingState("正在載入動態內容…", modifier = Modifier.weight(1f))
            } else {
                val d = dynamicItem
                if (d == null) {
                    EmptyState("找不到這則動態")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding() + 12.dp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            DynamicCard(
                                item = d,
                                onCardClick = {},
                                onVideoClick = onVideoClick,
                                onUserClick = onUserClick,
                                onCommentClick = {},
                                onLikeClick = {
                                    val nextLiked = !d.isLiked
                                    dynamicItem = d.copy(
                                        isLiked = nextLiked,
                                        likeCount = (d.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                    )
                                }
                            )
                        }
                        item {
                            CommentHeaderRow(
                                totalCount = commentTotal,
                                sortMode = sortMode,
                                onSortChange = { sortMode = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                        }
                        if (commentsLoading) {
                            item { LoadingState("正在載入動態評論…") }
                        } else if (comments.isEmpty()) {
                            item { EmptyState("暫無評論", "成為第一個留言的人吧") }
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
                                            repo.likeComment(d.commentOid, d.commentType, c.rpid, nextLiked, isDemoSource)
                                        }
                                    },
                                    onReply = { replyTarget = c },
                                    onOpenSubReplies = {
                                        activeSubSheetRoot = c
                                        scope.launch {
                                            subLoading = true
                                            val (subs, _) = repo.getSubReplies(
                                                oid = d.commentOid,
                                                type = d.commentType,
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
                }
            }
        }
    }

    activeSubSheetRoot?.let { root ->
        val d = dynamicItem ?: return@let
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
                scope.launch {
                    repo.likeComment(d.commentOid, d.commentType, target.rpid, nextLiked, isDemoSource)
                }
            },
            onSendReply = { msg, target ->
                scope.launch {
                    val res = repo.postComment(
                        oid = d.commentOid,
                        type = d.commentType,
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
