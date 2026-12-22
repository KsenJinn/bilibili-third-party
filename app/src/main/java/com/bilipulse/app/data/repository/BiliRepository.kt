package com.bilipulse.app.data.repository

import com.bilipulse.app.data.model.AppUser
import com.bilipulse.app.data.model.CommentItem
import com.bilipulse.app.data.model.CommentPage
import com.bilipulse.app.data.model.DanmakuItem
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.model.DynamicPage
import com.bilipulse.app.data.model.DynamicType
import com.bilipulse.app.data.model.FavFolder
import com.bilipulse.app.data.model.HistoryItem
import com.bilipulse.app.data.model.QrLoginSession
import com.bilipulse.app.data.model.QrPollResult
import com.bilipulse.app.data.model.SearchUser
import com.bilipulse.app.data.model.UserProfile
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.model.VideoDetail
import com.bilipulse.app.data.model.VideoStream
import com.bilipulse.app.data.network.BiliApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DataResult<T>(
    val data: T,
    val isFromDemo: Boolean = false,
    val notice: String? = null
)

class BiliRepository(
    val api: BiliApiClient,
    val prefs: AppPreferences
) {
    private val _currentUser = MutableStateFlow(AppUser())
    val currentUser: StateFlow<AppUser> = _currentUser.asStateFlow()

    private val _isDemoMode = MutableStateFlow(prefs.isDemoMode)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(prefs.isDarkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _danmakuEnabled = MutableStateFlow(prefs.danmakuEnabled)
    val danmakuEnabled: StateFlow<Boolean> = _danmakuEnabled.asStateFlow()

    fun setDemoMode(enabled: Boolean) {
        prefs.isDemoMode = enabled
        _isDemoMode.value = enabled
    }

    fun setDarkTheme(enabled: Boolean) {
        prefs.isDarkTheme = enabled
        _isDarkTheme.value = enabled
    }

    fun setDanmakuEnabled(enabled: Boolean) {
        prefs.danmakuEnabled = enabled
        _danmakuEnabled.value = enabled
    }

    suspend fun refreshAuthUser(): AppUser {
        if (_isDemoMode.value) {
            return _currentUser.value
        }
        return runCatching {
            val user = api.getNavUser()
            _currentUser.value = user
            user
        }.getOrElse {
            _currentUser.value
        }
    }

    suspend fun generateQrLogin(): QrLoginSession = api.generateQrLogin()

    suspend fun pollQrLogin(qrcodeKey: String): QrPollResult = api.pollQrLogin(qrcodeKey)

    suspend fun applyManualCookie(cookieStr: String): AppUser {
        api.cookieStore.setManualCookieString(cookieStr)
        val user = api.getNavUser()
        _currentUser.value = user
        return user
    }

    fun logout() {
        api.cookieStore.clearAuthCookies()
        _currentUser.value = AppUser(isLoggedIn = false)
    }

    suspend fun getHomeRecommendations(freshIdx: Int = 1): DataResult<List<VideoCard>> {
        if (_isDemoMode.value) {
            return DataResult(DemoDataProvider.videos, isFromDemo = true)
        }
        return runCatching {
            val list = api.getHomeRecommendations(freshIdx)
            if (list.isEmpty()) throw IllegalStateException("推薦內容為空")
            DataResult(list)
        }.getOrElse { e ->
            DataResult(
                data = DemoDataProvider.videos,
                isFromDemo = true,
                notice = "即時推薦連線受限（${e.message}），已切換示範資料"
            )
        }
    }

    suspend fun getPopularVideos(page: Int = 1): DataResult<List<VideoCard>> {
        if (_isDemoMode.value) {
            return DataResult(DemoDataProvider.videos.sortedByDescending { it.viewCount }, isFromDemo = true)
        }
        return runCatching {
            val list = api.getPopularVideos(page)
            if (list.isEmpty()) throw IllegalStateException("熱門列表為空")
            DataResult(list)
        }.getOrElse { e ->
            DataResult(
                data = DemoDataProvider.videos.sortedByDescending { it.viewCount },
                isFromDemo = true,
                notice = "熱門榜連線受限（${e.message}），已切換示範資料"
            )
        }
    }

    suspend fun getHotSearchKeywords(): List<String> {
        if (_isDemoMode.value) return DemoDataProvider.hotSearchKeywords
        return runCatching {
            api.getHotSearchKeywords().ifEmpty { DemoDataProvider.hotSearchKeywords }
        }.getOrDefault(DemoDataProvider.hotSearchKeywords)
    }

    suspend fun searchVideos(keyword: String, page: Int = 1): DataResult<List<VideoCard>> {
        prefs.addSearchHistory(keyword)
        if (_isDemoMode.value) {
            val matched = DemoDataProvider.videos.filter {
                it.title.contains(keyword, true) ||
                    it.ownerName.contains(keyword, true) ||
                    it.desc.contains(keyword, true)
            }.ifEmpty { DemoDataProvider.videos }
            return DataResult(matched, isFromDemo = true)
        }
        return runCatching {
            DataResult(api.searchVideos(keyword, page))
        }.getOrElse { e ->
            DataResult(
                data = DemoDataProvider.videos.filter {
                    it.title.contains(keyword, true) || it.ownerName.contains(keyword, true)
                }.ifEmpty { DemoDataProvider.videos },
                isFromDemo = true,
                notice = "搜尋連線受限（${e.message}），顯示示範結果"
            )
        }
    }

    suspend fun searchUsers(keyword: String, page: Int = 1): DataResult<List<SearchUser>> {
        if (_isDemoMode.value) {
            val matched = DemoDataProvider.popularUps.filter {
                it.uname.contains(keyword, true) || it.sign.contains(keyword, true)
            }.ifEmpty { DemoDataProvider.popularUps }
            return DataResult(matched, isFromDemo = true)
        }
        return runCatching {
            DataResult(api.searchUsers(keyword, page))
        }.getOrElse {
            DataResult(DemoDataProvider.popularUps, isFromDemo = true)
        }
    }

    suspend fun getVideoDetail(bvid: String): DataResult<VideoDetail> {
        if (_isDemoMode.value || bvid.startsWith("BV1demo")) {
            val detail = DemoDataProvider.getVideoDetail(bvid)
            return DataResult(detail.copy(isFav = prefs.getLocalFavBvids().contains(bvid)), isFromDemo = true)
        }
        return runCatching {
            val detail = api.getVideoDetail(bvid)
            prefs.saveLocalHistory(
                HistoryItem(
                    bvid = detail.bvid,
                    aid = detail.aid,
                    cid = detail.cid,
                    title = detail.title,
                    cover = detail.cover,
                    ownerName = detail.ownerName,
                    ownerMid = detail.ownerMid,
                    progressSec = 0,
                    durationSec = detail.pages.firstOrNull()?.durationSec ?: 0,
                    viewAt = System.currentTimeMillis() / 1000L
                )
            )
            DataResult(detail.copy(isFav = prefs.getLocalFavBvids().contains(bvid)))
        }.getOrElse { e ->
            DataResult(
                DemoDataProvider.getVideoDetail(bvid),
                isFromDemo = true,
                notice = "影片詳情連線受限（${e.message}），顯示示範資料"
            )
        }
    }

    suspend fun getPlayStream(bvid: String, cid: Long): DataResult<VideoStream> {
        if (_isDemoMode.value || bvid.startsWith("BV1demo")) {
            return DataResult(
                VideoStream(videoUrl = "", qualityDesc = "示範預覽", isDemo = true),
                isFromDemo = true
            )
        }
        return runCatching {
            DataResult(api.getPlayStream(bvid, cid, prefs.preferredQuality))
        }.getOrElse { e ->
            DataResult(
                VideoStream(videoUrl = "", qualityDesc = "離線預覽", isDemo = true),
                isFromDemo = true,
                notice = "串流解析失敗（${e.message}）"
            )
        }
    }

    suspend fun getDanmaku(cid: Long, bvid: String): List<DanmakuItem> {
        if (_isDemoMode.value || bvid.startsWith("BV1demo")) {
            return DemoDataProvider.getDanmaku()
        }
        return runCatching {
            api.getDanmakuList(cid).ifEmpty { DemoDataProvider.getDanmaku() }
        }.getOrDefault(DemoDataProvider.getDanmaku())
    }

    suspend fun getComments(
        oid: Long,
        type: Int = 1,
        sortMode: Int = 3,
        nextCursor: String? = null,
        isDemoSource: Boolean = false
    ): DataResult<CommentPage> {
        if (_isDemoMode.value || isDemoSource) {
            return DataResult(DemoDataProvider.getComments(oid, type, sortMode), isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getComments(oid, type, sortMode, nextCursor))
        }.getOrElse { e ->
            DataResult(
                DemoDataProvider.getComments(oid, type, sortMode),
                isFromDemo = true,
                notice = "評論區連線受限（${e.message}），顯示示範評論"
            )
        }
    }

    suspend fun getSubReplies(
        oid: Long,
        type: Int,
        rootId: Long,
        page: Int = 1,
        isDemoSource: Boolean = false
    ): Pair<List<CommentItem>, Boolean> {
        if (_isDemoMode.value || isDemoSource) {
            val found = DemoDataProvider.getComments(oid, type, 3).items.find { it.rpid == rootId }
            return (found?.subReplies.orEmpty()) to true
        }
        return runCatching {
            api.getSubReplies(oid, type, rootId, page)
        }.getOrDefault(emptyList<CommentItem>() to true)
    }

    suspend fun postComment(
        oid: Long,
        type: Int,
        message: String,
        rootId: Long = 0L,
        parentId: Long = 0L,
        isDemoSource: Boolean = false
    ): Result<CommentItem> {
        if (_isDemoMode.value || isDemoSource || !_currentUser.value.isLoggedIn) {
            val user = _currentUser.value
            return Result.success(
                CommentItem(
                    rpid = System.currentTimeMillis(),
                    oid = oid,
                    type = type,
                    rootId = rootId,
                    parentId = parentId,
                    mid = user.mid,
                    userName = if (user.isLoggedIn) user.uname else "訪客（本地預覽）",
                    userAvatar = user.face,
                    level = if (user.isLoggedIn) user.level else 4,
                    content = message,
                    timeDesc = "剛剛",
                    ctime = System.currentTimeMillis() / 1000L,
                    ipLocation = "本地"
                )
            )
        }
        return runCatching { api.postComment(oid, type, message, rootId, parentId) }
    }

    suspend fun likeComment(oid: Long, type: Int, rpid: Long, like: Boolean, isDemoSource: Boolean) {
        if (_isDemoMode.value || isDemoSource || !_currentUser.value.isLoggedIn) return
        runCatching { api.likeComment(oid, type, rpid, like) }
    }

    suspend fun getDynamicFeed(
        offset: String? = null,
        typeFilter: String = "all"
    ): DataResult<DynamicPage> {
        if (_isDemoMode.value) {
            val filtered = filterDemoDynamics(typeFilter)
            return DataResult(DynamicPage(filtered, hasMore = false), isFromDemo = true)
        }
        if (!_currentUser.value.isLoggedIn) {
            // Try loading real public dynamics from a popular UP so guest users see real data if reachable
            val publicItems = runCatching {
                api.getSpaceDynamics(946974L).items
            }.getOrNull()
            if (!publicItems.isNullOrEmpty()) {
                return DataResult(
                    DynamicPage(publicItems, hasMore = false),
                    isFromDemo = false,
                    notice = "尚未登入：目前顯示精選公開 UP 主動態，掃碼登入後可查看個人關注動態"
                )
            }
            return DataResult(
                DynamicPage(filterDemoDynamics(typeFilter), hasMore = false),
                isFromDemo = true,
                notice = "尚未登入個人帳號：顯示示範動態，點擊右上角「登入」可查看真實關注動態"
            )
        }
        return runCatching {
            DataResult(api.getFollowingDynamics(offset, typeFilter))
        }.getOrElse { e ->
            DataResult(
                DynamicPage(filterDemoDynamics(typeFilter), hasMore = false),
                isFromDemo = true,
                notice = "關注動態連線失敗（${e.message}），已切換示範動態"
            )
        }
    }

    private fun filterDemoDynamics(typeFilter: String): List<DynamicItem> {
        return when (typeFilter) {
            "video" -> DemoDataProvider.dynamics.filter { it.type == DynamicType.VIDEO }
            "draw" -> DemoDataProvider.dynamics.filter { it.type == DynamicType.DRAW }
            "forward" -> DemoDataProvider.dynamics.filter { it.type == DynamicType.FORWARD }
            else -> DemoDataProvider.dynamics
        }
    }

    suspend fun getDynamicDetail(dynamicId: String): DataResult<DynamicItem?> {
        val demoHit = DemoDataProvider.dynamics.find { it.id == dynamicId }
        if (_isDemoMode.value || demoHit != null) {
            return DataResult(demoHit ?: DemoDataProvider.dynamics.first(), isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getDynamicDetail(dynamicId))
        }.getOrElse {
            DataResult(demoHit, isFromDemo = true)
        }
    }

    suspend fun getUserProfile(mid: Long): DataResult<UserProfile> {
        if (_isDemoMode.value) {
            val p = DemoDataProvider.getUserProfile(mid)
            return DataResult(p.copy(isFollowed = prefs.getFollowedMids().contains(mid)), isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getUserProfile(mid))
        }.getOrElse {
            val p = DemoDataProvider.getUserProfile(mid)
            DataResult(p.copy(isFollowed = prefs.getFollowedMids().contains(mid)), isFromDemo = true)
        }
    }

    suspend fun getSpaceDynamics(mid: Long, offset: String? = null): DataResult<DynamicPage> {
        if (_isDemoMode.value) {
            val items = DemoDataProvider.dynamics.filter { it.authorMid == mid }
                .ifEmpty { DemoDataProvider.dynamics.take(2) }
            return DataResult(DynamicPage(items), isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getSpaceDynamics(mid, offset))
        }.getOrElse {
            val items = DemoDataProvider.dynamics.filter { it.authorMid == mid }
                .ifEmpty { DemoDataProvider.dynamics.take(2) }
            DataResult(DynamicPage(items), isFromDemo = true)
        }
    }

    suspend fun getSpaceVideos(mid: Long, page: Int = 1): DataResult<List<VideoCard>> {
        if (_isDemoMode.value) {
            val items = DemoDataProvider.videos.filter { it.ownerMid == mid }
                .ifEmpty { DemoDataProvider.videos.take(3) }
            return DataResult(items, isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getSpaceVideos(mid, page))
        }.getOrElse {
            val items = DemoDataProvider.videos.filter { it.ownerMid == mid }
                .ifEmpty { DemoDataProvider.videos.take(3) }
            DataResult(items, isFromDemo = true)
        }
    }

    suspend fun getFollowings(): DataResult<List<SearchUser>> {
        if (_isDemoMode.value || !_currentUser.value.isLoggedIn) {
            return DataResult(DemoDataProvider.popularUps, isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getFollowings(_currentUser.value.mid))
        }.getOrElse {
            DataResult(DemoDataProvider.popularUps, isFromDemo = true)
        }
    }

    suspend fun toggleFollow(targetMid: Long, follow: Boolean): Boolean {
        if (_isDemoMode.value || !_currentUser.value.isLoggedIn) {
            return prefs.toggleLocalFollow(targetMid)
        }
        return runCatching {
            api.modifyRelation(targetMid, follow)
            follow
        }.getOrDefault(prefs.toggleLocalFollow(targetMid))
    }

    suspend fun getFavoriteFolders(): DataResult<List<FavFolder>> {
        if (_isDemoMode.value || !_currentUser.value.isLoggedIn) {
            return DataResult(DemoDataProvider.getFavFolders(), isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getFavoriteFolders(_currentUser.value.mid))
        }.getOrElse {
            DataResult(DemoDataProvider.getFavFolders(), isFromDemo = true)
        }
    }

    suspend fun getFavoriteVideos(mediaId: Long): DataResult<List<VideoCard>> {
        if (_isDemoMode.value || !_currentUser.value.isLoggedIn) {
            val localFavs = prefs.getLocalFavBvids()
            val list = DemoDataProvider.videos.filter { it.bvid in localFavs }
                .ifEmpty { DemoDataProvider.videos.take(3) }
            return DataResult(list, isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getFavoriteVideos(mediaId))
        }.getOrElse {
            DataResult(DemoDataProvider.videos.take(3), isFromDemo = true)
        }
    }

    suspend fun getWatchHistory(): DataResult<List<HistoryItem>> {
        if (_isDemoMode.value || !_currentUser.value.isLoggedIn) {
            val combined = (prefs.getLocalHistory() + DemoDataProvider.getHistory())
                .distinctBy { it.bvid }
            return DataResult(combined, isFromDemo = true)
        }
        return runCatching {
            DataResult(api.getWatchHistory())
        }.getOrElse {
            val combined = (prefs.getLocalHistory() + DemoDataProvider.getHistory())
                .distinctBy { it.bvid }
            DataResult(combined, isFromDemo = true)
        }
    }

    suspend fun likeVideo(aid: Long, like: Boolean): Boolean {
        if (!_isDemoMode.value && _currentUser.value.isLoggedIn && aid > 0L) {
            runCatching { api.likeVideo(aid, like) }
        }
        return like
    }

    suspend fun coinVideo(aid: Long): Boolean {
        if (!_isDemoMode.value && _currentUser.value.isLoggedIn && aid > 0L) {
            runCatching { api.coinVideo(aid, 1) }
        }
        return true
    }

    suspend fun toggleFavoriteVideo(bvid: String, aid: Long): Boolean {
        val added = prefs.toggleLocalFav(bvid)
        if (!_isDemoMode.value && _currentUser.value.isLoggedIn && aid > 0L) {
            runCatching {
                val folders = api.getFavoriteFolders(_currentUser.value.mid)
                folders.firstOrNull()?.let { defaultFolder ->
                    api.favoriteVideo(aid, defaultFolder.id, added)
                }
            }
        }
        return added
    }
}
