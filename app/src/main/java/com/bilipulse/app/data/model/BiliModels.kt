package com.bilipulse.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class VideoCard(
    val bvid: String,
    val aid: Long = 0L,
    val cid: Long = 0L,
    val title: String,
    val cover: String,
    val ownerMid: Long = 0L,
    val ownerName: String,
    val ownerFace: String = "",
    val viewCount: Long = 0L,
    val danmakuCount: Long = 0L,
    val durationSec: Int = 0,
    val pubDate: Long = 0L,
    val desc: String = "",
    val rcmdReason: String = ""
)

@Serializable
data class VideoPage(
    val cid: Long,
    val page: Int,
    val part: String,
    val durationSec: Int
)

@Serializable
data class VideoDetail(
    val bvid: String,
    val aid: Long,
    val cid: Long,
    val title: String,
    val cover: String,
    val desc: String,
    val ownerMid: Long,
    val ownerName: String,
    val ownerFace: String,
    val viewCount: Long,
    val danmakuCount: Long,
    val likeCount: Long,
    val coinCount: Long,
    val favCount: Long,
    val replyCount: Long,
    val shareCount: Long,
    val pubDate: Long,
    val pages: List<VideoPage> = emptyList(),
    val isLiked: Boolean = false,
    val isCoined: Boolean = false,
    val isFav: Boolean = false
)

data class VideoStream(
    val videoUrl: String,
    val audioUrl: String? = null,
    val isDash: Boolean = false,
    val qualityDesc: String = "720P",
    val isDemo: Boolean = false
)

data class DanmakuItem(
    val id: String,
    val timeSec: Float,
    val mode: Int, // 1=scroll, 4=bottom, 5=top
    val fontSize: Int,
    val color: Int,
    val text: String
)

data class CommentItem(
    val rpid: Long,
    val oid: Long,
    val type: Int,
    val rootId: Long = 0L,
    val parentId: Long = 0L,
    val mid: Long,
    val userName: String,
    val userAvatar: String,
    val level: Int = 0,
    val vipActive: Boolean = false,
    val content: String,
    val timeDesc: String,
    val ctime: Long = 0L,
    val ipLocation: String = "",
    val likeCount: Int = 0,
    val isLiked: Boolean = false,
    val replyCount: Int = 0,
    val pictures: List<String> = emptyList(),
    val emotes: Map<String, String> = emptyMap(),
    val subReplies: List<CommentItem> = emptyList(),
    val isPinned: Boolean = false,
    val isUpLiked: Boolean = false
)

data class CommentPage(
    val items: List<CommentItem>,
    val nextCursor: String? = null,
    val totalCount: Int = 0,
    val isEnd: Boolean = false,
    val sortMode: Int = 3 // 3=hot, 2=time
)

enum class DynamicType {
    WORD, DRAW, VIDEO, FORWARD, ARTICLE, OTHER
}

data class DynamicVideo(
    val bvid: String,
    val aid: Long,
    val title: String,
    val cover: String,
    val desc: String = "",
    val durationText: String = "",
    val viewText: String = "",
    val danmakuText: String = ""
)

data class DynamicItem(
    val id: String,
    val type: DynamicType,
    val authorMid: Long,
    val authorName: String,
    val authorAvatar: String,
    val authorVerify: String = "",
    val pubTimeDesc: String,
    val pubTimestamp: Long = 0L,
    val text: String = "",
    val images: List<String> = emptyList(),
    val video: DynamicVideo? = null,
    val forwardOrig: DynamicItem? = null,
    val articleTitle: String? = null,
    val articleSummary: String? = null,
    val articleCover: String? = null,
    val commentType: Int = 17, // 17=word/forward, 11=draw, 1=video, 12=article
    val commentOid: Long = 0L,
    val likeCount: Int = 0,
    val isLiked: Boolean = false,
    val commentCount: Int = 0,
    val forwardCount: Int = 0
)

data class DynamicPage(
    val items: List<DynamicItem>,
    val offset: String? = null,
    val hasMore: Boolean = false
)

data class UserProfile(
    val mid: Long,
    val name: String,
    val face: String,
    val sign: String = "",
    val level: Int = 0,
    val isVip: Boolean = false,
    val followingCount: Int = 0,
    val followerCount: Int = 0,
    val likeCount: Long = 0L,
    val isFollowed: Boolean = false,
    val topPhoto: String = ""
)

data class SearchUser(
    val mid: Long,
    val uname: String,
    val face: String,
    val sign: String = "",
    val fans: Int = 0,
    val videos: Int = 0,
    val level: Int = 0
)

data class FavFolder(
    val id: Long,
    val title: String,
    val cover: String = "",
    val mediaCount: Int = 0,
    val intro: String = ""
)

@Serializable
data class HistoryItem(
    val bvid: String,
    val aid: Long = 0L,
    val cid: Long = 0L,
    val title: String,
    val cover: String,
    val ownerName: String,
    val ownerMid: Long = 0L,
    val progressSec: Int = 0,
    val durationSec: Int = 0,
    val viewAt: Long = 0L
)

data class QrLoginSession(
    val url: String,
    val qrcodeKey: String
)

enum class QrLoginStatus {
    WAITING_SCAN,
    WAITING_CONFIRM,
    SUCCESS,
    EXPIRED,
    ERROR
}

data class QrPollResult(
    val status: QrLoginStatus,
    val message: String
)

data class AppUser(
    val mid: Long = 0L,
    val uname: String = "未登入訪客",
    val face: String = "",
    val level: Int = 0,
    val isVip: Boolean = false,
    val isLoggedIn: Boolean = false
)
