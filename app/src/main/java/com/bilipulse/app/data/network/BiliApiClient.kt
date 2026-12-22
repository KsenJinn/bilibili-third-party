package com.bilipulse.app.data.network

import com.bilipulse.app.data.model.AppUser
import com.bilipulse.app.data.model.CommentItem
import com.bilipulse.app.data.model.CommentPage
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.model.DynamicPage
import com.bilipulse.app.data.model.DynamicType
import com.bilipulse.app.data.model.DynamicVideo
import com.bilipulse.app.data.model.FavFolder
import com.bilipulse.app.data.model.FormatUtils
import com.bilipulse.app.data.model.HistoryItem
import com.bilipulse.app.data.model.QrLoginSession
import com.bilipulse.app.data.model.QrLoginStatus
import com.bilipulse.app.data.model.QrPollResult
import com.bilipulse.app.data.model.SearchUser
import com.bilipulse.app.data.model.UserProfile
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.model.VideoDetail
import com.bilipulse.app.data.model.VideoPage
import com.bilipulse.app.data.model.VideoStream
import com.bilipulse.app.data.model.DanmakuItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class BiliApiException(val code: Int, message: String) : IOException(message)

class BiliApiClient(
    val cookieStore: BiliCookieStore
) {
    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
        const val REFERER = "https://www.bilibili.com/"
        private const val API_BASE = "https://api.bilibili.com"
        private const val PASSPORT_BASE = "https://passport.bilibili.com"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieStore)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val orig = chain.request()
            val req = orig.newBuilder()
                .header("User-Agent", USER_AGENT)
                .header("Referer", orig.header("Referer") ?: REFERER)
                .header("Origin", "https://www.bilibili.com")
                .header("Accept", "application/json, text/plain, */*")
                .build()
            chain.proceed(req)
        }
        .build()

    @Volatile
    private var wbiImgKey: String = ""

    @Volatile
    private var wbiSubKey: String = ""

    @Volatile
    private var fingerprintInitialized = false

    private suspend fun ensureFingerprint() {
        if (fingerprintInitialized && !cookieStore.get("buvid3").isNullOrBlank()) return
        runCatching {
            val root = getJson("$API_BASE/x/frontend/finger/spi")
            val data = root.obj("data")
            val b3 = data.str("b_3")
            val b4 = data.str("b_4")
            if (b3.isNotBlank()) cookieStore.putCookie("buvid3", b3)
            if (b4.isNotBlank()) cookieStore.putCookie("buvid4", b4)
            fingerprintInitialized = true
        }
    }

    private suspend fun ensureWbiKeys(): Pair<String, String> {
        if (wbiImgKey.isNotBlank() && wbiSubKey.isNotBlank()) {
            return wbiImgKey to wbiSubKey
        }
        ensureFingerprint()
        val root = getJson("$API_BASE/x/web-interface/nav")
        val wbiImg = root.obj("data")?.obj("wbi_img")
        val imgUrl = wbiImg.str("img_url")
        val subUrl = wbiImg.str("sub_url")
        if (imgUrl.isNotBlank() && subUrl.isNotBlank()) {
            wbiImgKey = WbiSigner.extractKey(imgUrl)
            wbiSubKey = WbiSigner.extractKey(subUrl)
        }
        return wbiImgKey to wbiSubKey
    }

    private suspend fun getSignedJson(path: String, params: Map<String, String>): JsonObject {
        val (imgKey, subKey) = ensureWbiKeys()
        val query = if (imgKey.isNotBlank() && subKey.isNotBlank()) {
            WbiSigner.signQuery(params, imgKey, subKey)
        } else {
            params.entries.joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, StandardCharsets.UTF_8.name())}=${
                    URLEncoder.encode(v, StandardCharsets.UTF_8.name())
                }"
            }
        }
        return getJson("$API_BASE$path?$query")
    }

    private suspend fun getJson(url: String, referer: String = REFERER): JsonObject =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).header("Referer", referer).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw BiliApiException(resp.code, "HTTP ${resp.code} 連線失敗")
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) throw BiliApiException(-1, "伺服器回傳空白內容")
                json.parseToJsonElement(body).jsonObject
            }
        }

    private suspend fun postForm(
        url: String,
        fields: Map<String, String>,
        referer: String = REFERER
    ): JsonObject = withContext(Dispatchers.IO) {
        val formBuilder = FormBody.Builder()
        fields.forEach { (k, v) -> formBuilder.add(k, v) }
        val req = Request.Builder()
            .url(url)
            .header("Referer", referer)
            .post(formBuilder.build())
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw BiliApiException(resp.code, "HTTP ${resp.code} 請求失敗")
            }
            val body = resp.body?.string().orEmpty()
            json.parseToJsonElement(body).jsonObject
        }
    }

    private fun checkCode(root: JsonObject): JsonObject {
        val code = root.int("code", -1)
        if (code != 0) {
            val msg = root.str("message", "API 錯誤 ($code)")
            throw BiliApiException(code, msg)
        }
        return root
    }

    // ==================== Auth & Profile ====================

    suspend fun getNavUser(): AppUser {
        ensureFingerprint()
        val root = getJson("$API_BASE/x/web-interface/nav")
        val data = root.obj("data")
        val wbiImg = data.obj("wbi_img")
        val imgUrl = wbiImg.str("img_url")
        val subUrl = wbiImg.str("sub_url")
        if (imgUrl.isNotBlank() && subUrl.isNotBlank()) {
            wbiImgKey = WbiSigner.extractKey(imgUrl)
            wbiSubKey = WbiSigner.extractKey(subUrl)
        }
        val isLogin = data.bool("isLogin", false)
        if (!isLogin) return AppUser(isLoggedIn = false)
        return AppUser(
            mid = data.long("mid"),
            uname = data.str("uname", "嗶哩用戶"),
            face = FormatUtils.fixUrl(data.str("face")),
            level = data.obj("level_info").int("current_level", 0),
            isVip = data.int("vipStatus", 0) == 1,
            isLoggedIn = true
        )
    }

    suspend fun generateQrLogin(): QrLoginSession {
        val root = checkCode(getJson("$PASSPORT_BASE/x/passport-login/web/qrcode/generate"))
        val data = root.obj("data") ?: throw BiliApiException(-1, "無法取得 QR Code")
        return QrLoginSession(
            url = data.str("url"),
            qrcodeKey = data.str("qrcode_key")
        )
    }

    suspend fun pollQrLogin(qrcodeKey: String): QrPollResult {
        val root = checkCode(
            getJson("$PASSPORT_BASE/x/passport-login/web/qrcode/poll?qrcode_key=$qrcodeKey")
        )
        val data = root.obj("data") ?: return QrPollResult(QrLoginStatus.ERROR, "回應異常")
        val code = data.int("code", -1)
        return when (code) {
            86101 -> QrPollResult(QrLoginStatus.WAITING_SCAN, "請使用嗶哩嗶哩 App 掃描 QR Code")
            86090 -> QrPollResult(QrLoginStatus.WAITING_CONFIRM, "已掃描，請在手機上點擊確認登入")
            86038 -> QrPollResult(QrLoginStatus.EXPIRED, "QR Code 已過期，請點擊重新整理")
            0 -> {
                // Parse cookies from redirect URL if OkHttp CookieJar didn't capture them
                val loginUrl = data.str("url")
                if (loginUrl.contains("?")) {
                    val query = loginUrl.substringAfter("?")
                    query.split("&").forEach { pair ->
                        val kv = pair.split("=", limit = 2)
                        if (kv.size == 2 && kv[0] in setOf("SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5")) {
                            val decoded = java.net.URLDecoder.decode(kv[1], "UTF-8")
                            cookieStore.putCookie(kv[0], decoded)
                        }
                    }
                }
                QrPollResult(QrLoginStatus.SUCCESS, "登入成功！正在同步帳號資料…")
            }
            else -> QrPollResult(QrLoginStatus.ERROR, data.str("message", "登入失敗 ($code)"))
        }
    }

    // ==================== Home & Discovery ====================

    suspend fun getHomeRecommendations(freshIdx: Int = 1, pageSize: Int = 16): List<VideoCard> {
        ensureFingerprint()
        val root = checkCode(
            getSignedJson(
                "/x/web-interface/wbi/index/top/feed/rcmd",
                mapOf(
                    "y_num" to "4",
                    "fresh_type" to "3",
                    "feed_version" to "V8",
                    "fresh_idx_1h" to freshIdx.toString(),
                    "fetch_row" to "1",
                    "web_location" to "1430650",
                    "ps" to pageSize.toString(),
                    "fresh_idx" to freshIdx.toString()
                )
            )
        )
        val items = root.obj("data").arr("item") ?: return emptyList()
        return items.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            val bvid = obj.str("bvid")
            if (bvid.isBlank()) return@mapNotNull null
            val owner = obj.obj("owner")
            val stat = obj.obj("stat")
            VideoCard(
                bvid = bvid,
                aid = obj.long("id"),
                cid = obj.long("cid"),
                title = obj.str("title"),
                cover = FormatUtils.fixUrl(obj.str("pic")),
                ownerMid = owner.long("mid"),
                ownerName = owner.str("name"),
                ownerFace = FormatUtils.fixUrl(owner.str("face")),
                viewCount = stat.long("view"),
                danmakuCount = stat.long("danmaku"),
                durationSec = obj.int("duration"),
                pubDate = obj.long("pubdate"),
                rcmdReason = obj.obj("rcmd_reason").str("content")
            )
        }
    }

    suspend fun getPopularVideos(page: Int = 1, pageSize: Int = 20): List<VideoCard> {
        ensureFingerprint()
        val root = checkCode(getJson("$API_BASE/x/web-interface/popular?ps=$pageSize&pn=$page"))
        val list = root.obj("data").arr("list") ?: return emptyList()
        return list.mapNotNull { el -> parseVideoCardFromObj(el.asObj()) }
    }

    private fun parseVideoCardFromObj(obj: JsonObject?): VideoCard? {
        if (obj == null) return null
        val bvid = obj.str("bvid")
        if (bvid.isBlank()) return null
        val owner = obj.obj("owner")
        val stat = obj.obj("stat")
        return VideoCard(
            bvid = bvid,
            aid = obj.long("aid"),
            cid = obj.long("cid"),
            title = FormatUtils.stripHtmlTags(obj.str("title")),
            cover = FormatUtils.fixUrl(obj.str("pic")),
            ownerMid = owner.long("mid", obj.long("mid")),
            ownerName = owner.str("name", obj.str("author")),
            ownerFace = FormatUtils.fixUrl(owner.str("face")),
            viewCount = stat.long("view", obj.long("play")),
            danmakuCount = stat.long("danmaku", obj.long("video_review")),
            durationSec = obj.int("duration", FormatUtils.parseDurationText(obj.str("length"))),
            pubDate = obj.long("pubdate", obj.long("created")),
            desc = obj.str("desc", obj.str("description")),
            rcmdReason = obj.obj("rcmd_reason").str("content")
        )
    }

    // ==================== Search ====================

    suspend fun getHotSearchKeywords(): List<String> {
        ensureFingerprint()
        val root = checkCode(getJson("$API_BASE/x/web-interface/wbi/search/square?limit=12"))
        val list = root.obj("data")?.obj("trending").arr("list") ?: return emptyList()
        return list.mapNotNull { it.asObj()?.str("show_name")?.takeIf { s -> s.isNotBlank() } }
    }

    suspend fun searchVideos(keyword: String, page: Int = 1): List<VideoCard> {
        ensureFingerprint()
        val root = checkCode(
            getSignedJson(
                "/x/web-interface/wbi/search/type",
                mapOf(
                    "search_type" to "video",
                    "keyword" to keyword,
                    "page" to page.toString()
                )
            )
        )
        val results = root.obj("data").arr("result") ?: return emptyList()
        return results.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            val bvid = obj.str("bvid")
            if (bvid.isBlank()) return@mapNotNull null
            VideoCard(
                bvid = bvid,
                aid = obj.long("aid"),
                title = FormatUtils.stripHtmlTags(obj.str("title")),
                cover = FormatUtils.fixUrl(obj.str("pic")),
                ownerMid = obj.long("mid"),
                ownerName = obj.str("author"),
                ownerFace = FormatUtils.fixUrl(obj.str("upic")),
                viewCount = obj.long("play"),
                danmakuCount = obj.long("danmaku"),
                durationSec = FormatUtils.parseDurationText(obj.str("duration")),
                pubDate = obj.long("pubdate"),
                desc = obj.str("description")
            )
        }
    }

    suspend fun searchUsers(keyword: String, page: Int = 1): List<SearchUser> {
        ensureFingerprint()
        val root = checkCode(
            getSignedJson(
                "/x/web-interface/wbi/search/type",
                mapOf(
                    "search_type" to "bili_user",
                    "keyword" to keyword,
                    "page" to page.toString()
                )
            )
        )
        val results = root.obj("data").arr("result") ?: return emptyList()
        return results.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            val mid = obj.long("mid")
            if (mid == 0L) return@mapNotNull null
            SearchUser(
                mid = mid,
                uname = obj.str("uname"),
                face = FormatUtils.fixUrl(obj.str("upic")),
                sign = obj.str("usign"),
                fans = obj.int("fans"),
                videos = obj.int("videos"),
                level = obj.int("level")
            )
        }
    }

    // ==================== Video Detail, Stream & Danmaku ====================

    suspend fun getVideoDetail(bvid: String): VideoDetail {
        ensureFingerprint()
        val root = checkCode(getJson("$API_BASE/x/web-interface/view?bvid=$bvid"))
        val data = root.obj("data") ?: throw BiliApiException(-1, "找不到影片資料")
        val owner = data.obj("owner")
        val stat = data.obj("stat")
        val pages = data.arr("pages")?.mapNotNull { el ->
            val p = el.asObj() ?: return@mapNotNull null
            VideoPage(
                cid = p.long("cid"),
                page = p.int("page"),
                part = p.str("part", "P${p.int("page")}"),
                durationSec = p.int("duration")
            )
        }.orEmpty()
        return VideoDetail(
            bvid = data.str("bvid", bvid),
            aid = data.long("aid"),
            cid = data.long("cid"),
            title = data.str("title"),
            cover = FormatUtils.fixUrl(data.str("pic")),
            desc = data.str("desc"),
            ownerMid = owner.long("mid"),
            ownerName = owner.str("name"),
            ownerFace = FormatUtils.fixUrl(owner.str("face")),
            viewCount = stat.long("view"),
            danmakuCount = stat.long("danmaku"),
            likeCount = stat.long("like"),
            coinCount = stat.long("coin"),
            favCount = stat.long("favorite"),
            replyCount = stat.long("reply"),
            shareCount = stat.long("share"),
            pubDate = data.long("pubdate"),
            pages = pages
        )
    }

    suspend fun getPlayStream(bvid: String, cid: Long, qn: Int = 64): VideoStream {
        ensureFingerprint()
        // Try MP4 progressive stream first (fnval=1) for smooth ExoPlayer compatibility
        val mp4Root = checkCode(
            getSignedJson(
                "/x/player/wbi/playurl",
                mapOf(
                    "bvid" to bvid,
                    "cid" to cid.toString(),
                    "qn" to qn.toString(),
                    "fnval" to "1",
                    "fnver" to "0",
                    "fourk" to "0",
                    "platform" to "html5",
                    "high_quality" to "1"
                )
            )
        )
        val mp4Data = mp4Root.obj("data")
        val durl = mp4Data.arr("durl")
        val firstMp4 = durl?.firstOrNull()?.asObj()?.str("url").orEmpty()
        if (firstMp4.isNotBlank()) {
            val qualityDesc = when (mp4Data.int("quality", qn)) {
                16 -> "360P"
                32 -> "480P"
                64 -> "720P"
                80 -> "1080P"
                else -> "HD"
            }
            return VideoStream(videoUrl = firstMp4, isDash = false, qualityDesc = qualityDesc)
        }

        // Fallback to DASH video + audio stream
        val dashRoot = checkCode(
            getSignedJson(
                "/x/player/wbi/playurl",
                mapOf(
                    "bvid" to bvid,
                    "cid" to cid.toString(),
                    "qn" to qn.toString(),
                    "fnval" to "16",
                    "fnver" to "0",
                    "fourk" to "0"
                )
            )
        )
        val dash = dashRoot.obj("data")?.obj("dash")
        val videos = dash.arr("video")
        val audios = dash.arr("audio")
        // Prefer AVC (codecs starting with avc1) for widest Android decoder support
        val pickedVideo = videos?.firstOrNull {
            it.asObj()?.str("codecs").orEmpty().startsWith("avc")
        }?.asObj() ?: videos?.firstOrNull()?.asObj()
        val pickedAudio = audios?.firstOrNull()?.asObj()
        val vUrl = pickedVideo?.str("baseUrl").orEmpty().ifBlank { pickedVideo?.str("base_url").orEmpty() }
        val aUrl = pickedAudio?.str("baseUrl").orEmpty().ifBlank { pickedAudio?.str("base_url").orEmpty() }
        if (vUrl.isBlank()) throw BiliApiException(-1, "無法解析影片串流位址")
        return VideoStream(
            videoUrl = vUrl,
            audioUrl = aUrl.takeIf { it.isNotBlank() },
            isDash = aUrl.isNotBlank(),
            qualityDesc = pickedVideo?.int("height")?.let { "${it}P" } ?: "HD"
        )
    }

    suspend fun getDanmakuList(cid: Long): List<DanmakuItem> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://comment.bilibili.com/$cid.xml")
            .header("Referer", REFERER)
            .get()
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext emptyList()
            val bytes = resp.body?.bytes() ?: return@withContext emptyList()
            val xml = DanmakuParser.decompressIfNeeded(bytes)
            DanmakuParser.parseXml(xml)
        }
    }

    // ==================== Comments (Videos & Dynamics!) ====================

    suspend fun getComments(
        oid: Long,
        type: Int = 1,
        sortMode: Int = 3, // 3=hot, 2=time
        nextCursor: String? = null
    ): CommentPage {
        ensureFingerprint()
        val params = mutableMapOf(
            "oid" to oid.toString(),
            "type" to type.toString(),
            "mode" to sortMode.toString(),
            "plat" to "1",
            "web_location" to "1315875"
        )
        if (!nextCursor.isNullOrBlank()) {
            params["pagination_str"] = """{"offset":"$nextCursor"}"""
        }
        val root = runCatching {
            checkCode(getSignedJson("/x/v2/reply/wbi/main", params))
        }.getOrElse {
            val pn = nextCursor?.toIntOrNull() ?: 1
            val sortLegacy = if (sortMode == 3) 2 else 0
            checkCode(
                getJson("$API_BASE/x/v2/reply?type=$type&oid=$oid&sort=$sortLegacy&pn=$pn&ps=20")
            )
        }
        val data = root.obj("data") ?: return CommentPage(emptyList(), isEnd = true, sortMode = sortMode)
        val cursor = data.obj("cursor")
        val nextOffset = cursor?.obj("pagination_reply")?.str("next_offset")
            ?.takeIf { it.isNotBlank() }
            ?: cursor?.int("next", 0)?.takeIf { it > 0 }?.toString()
        val isEnd = cursor.bool("is_end", false)
        val allCount = cursor.int("all_count", data.obj("page").int("count", 0))

        val list = mutableListOf<CommentItem>()
        // Pinned top comment
        data.obj("upper")?.obj("top")?.let { topObj ->
            parseComment(topObj, oid, type, isPinned = true)?.let { list.add(it) }
        }
        data.arr("top_replies")?.forEach { el ->
            el.asObj()?.let { obj ->
                parseComment(obj, oid, type, isPinned = true)?.let { item ->
                    if (list.none { it.rpid == item.rpid }) list.add(item)
                }
            }
        }
        // Regular replies
        data.arr("replies")?.forEach { el ->
            el.asObj()?.let { obj ->
                parseComment(obj, oid, type)?.let { item ->
                    if (list.none { it.rpid == item.rpid }) list.add(item)
                }
            }
        }
        return CommentPage(
            items = list,
            nextCursor = nextOffset,
            totalCount = allCount,
            isEnd = isEnd || nextOffset.isNullOrBlank(),
            sortMode = sortMode
        )
    }

    suspend fun getSubReplies(
        oid: Long,
        type: Int,
        rootId: Long,
        page: Int = 1,
        pageSize: Int = 20
    ): Pair<List<CommentItem>, Boolean> {
        ensureFingerprint()
        val root = checkCode(
            getJson("$API_BASE/x/v2/reply/reply?type=$type&oid=$oid&root=$rootId&pn=$page&ps=$pageSize")
        )
        val data = root.obj("data") ?: return emptyList<CommentItem>() to true
        val replies = data.arr("replies")?.mapNotNull { el ->
            parseComment(el.asObj(), oid, type)
        }.orEmpty()
        val count = data.obj("page").int("count", 0)
        val isEnd = page * pageSize >= count || replies.isEmpty()
        return replies to isEnd
    }

    suspend fun postComment(
        oid: Long,
        type: Int,
        message: String,
        rootId: Long = 0L,
        parentId: Long = 0L
    ): CommentItem {
        val csrf = cookieStore.getCsrf()
        if (csrf.isBlank()) throw BiliApiException(-101, "請先登入後再發表評論")
        val fields = mutableMapOf(
            "oid" to oid.toString(),
            "type" to type.toString(),
            "message" to message,
            "plat" to "1",
            "csrf" to csrf
        )
        if (rootId > 0L) fields["root"] = rootId.toString()
        if (parentId > 0L) fields["parent"] = parentId.toString()
        val root = checkCode(postForm("$API_BASE/x/v2/reply/add", fields))
        val replyObj = root.obj("data")?.obj("reply")
        return parseComment(replyObj, oid, type) ?: CommentItem(
            rpid = System.currentTimeMillis(),
            oid = oid,
            type = type,
            rootId = rootId,
            parentId = parentId,
            mid = cookieStore.getUserId(),
            userName = "我",
            userAvatar = "",
            content = message,
            timeDesc = "剛剛",
            ctime = System.currentTimeMillis() / 1000L
        )
    }

    suspend fun likeComment(oid: Long, type: Int, rpid: Long, like: Boolean) {
        val csrf = cookieStore.getCsrf()
        if (csrf.isBlank()) throw BiliApiException(-101, "請先登入後再按讚評論")
        checkCode(
            postForm(
                "$API_BASE/x/v2/reply/action",
                mapOf(
                    "oid" to oid.toString(),
                    "type" to type.toString(),
                    "rpid" to rpid.toString(),
                    "action" to if (like) "1" else "0",
                    "csrf" to csrf
                )
            )
        )
    }

    private fun parseComment(
        obj: JsonObject?,
        oid: Long,
        type: Int,
        isPinned: Boolean = false
    ): CommentItem? {
        if (obj == null) return null
        val rpid = obj.long("rpid")
        if (rpid == 0L) return null
        val member = obj.obj("member")
        val contentObj = obj.obj("content")
        val ctime = obj.long("ctime")
        val replyControl = obj.obj("reply_control")
        val ipLoc = replyControl.str("location").removePrefix("IP属地：").removePrefix("IP屬地：")
        val timeDesc = replyControl.str("time_desc").ifBlank { FormatUtils.formatRelativeTime(ctime) }

        val pictures = contentObj.arr("pictures")?.mapNotNull { picEl ->
            picEl.asObj()?.str("img_src")?.let { FormatUtils.fixUrl(it) }?.takeIf { it.isNotBlank() }
        }.orEmpty()

        val emotes = mutableMapOf<String, String>()
        contentObj.obj("emote")?.forEach { (key, el) ->
            val url = el.asObj()?.str("url")?.let { FormatUtils.fixUrl(it) }.orEmpty()
            if (url.isNotBlank()) emotes[key] = url
        }

        val subReplies = obj.arr("replies")?.mapNotNull { subEl ->
            parseComment(subEl.asObj(), oid, type)
        }.orEmpty()

        val upAction = obj.obj("up_action")
        return CommentItem(
            rpid = rpid,
            oid = obj.long("oid", oid),
            type = obj.int("type", type),
            rootId = obj.long("root"),
            parentId = obj.long("parent"),
            mid = member.long("mid", obj.long("mid")),
            userName = member.str("uname", "用戶"),
            userAvatar = FormatUtils.fixUrl(member.str("avatar")),
            level = member.obj("level_info").int("current_level", 0),
            vipActive = member.obj("vip").int("vipStatus", 0) == 1,
            content = contentObj.str("message"),
            timeDesc = timeDesc,
            ctime = ctime,
            ipLocation = ipLoc,
            likeCount = obj.int("like"),
            isLiked = obj.int("action", 0) == 1,
            replyCount = obj.int("rcount", subReplies.size),
            pictures = pictures,
            emotes = emotes,
            subReplies = subReplies,
            isPinned = isPinned,
            isUpLiked = upAction.bool("like", false)
        )
    }

    // ==================== Dynamics Feed ====================

    suspend fun getFollowingDynamics(
        offset: String? = null,
        typeFilter: String = "all" // all, video, article
    ): DynamicPage {
        ensureFingerprint()
        val url = buildString {
            append("$API_BASE/x/polymer/web-dynamic/v1/feed/all?timezone_offset=-480&type=$typeFilter")
            if (!offset.isNullOrBlank()) append("&offset=$offset")
        }
        val root = checkCode(getJson(url, referer = "https://t.bilibili.com/"))
        return parseDynamicPage(root.obj("data"))
    }

    suspend fun getSpaceDynamics(hostMid: Long, offset: String? = null): DynamicPage {
        ensureFingerprint()
        val params = mutableMapOf(
            "host_mid" to hostMid.toString(),
            "timezone_offset" to "-480"
        )
        if (!offset.isNullOrBlank()) params["offset"] = offset
        val root = runCatching {
            checkCode(getSignedJson("/x/polymer/web-dynamic/v1/feed/space", params))
        }.getOrElse {
            val url = buildString {
                append("$API_BASE/x/polymer/web-dynamic/v1/feed/space?host_mid=$hostMid&timezone_offset=-480")
                if (!offset.isNullOrBlank()) append("&offset=$offset")
            }
            checkCode(getJson(url, referer = "https://space.bilibili.com/$hostMid/dynamic"))
        }
        return parseDynamicPage(root.obj("data"))
    }

    suspend fun getDynamicDetail(dynamicId: String): DynamicItem? {
        ensureFingerprint()
        val root = checkCode(
            getJson(
                "$API_BASE/x/polymer/web-dynamic/v1/detail?timezone_offset=-480&id=$dynamicId",
                referer = "https://t.bilibili.com/$dynamicId"
            )
        )
        return parseDynamicItem(root.obj("data")?.obj("item"))
    }

    private fun parseDynamicPage(data: JsonObject?): DynamicPage {
        if (data == null) return DynamicPage(emptyList())
        val items = data.arr("items")?.mapNotNull { el -> parseDynamicItem(el.asObj()) }.orEmpty()
        val offset = data.str("offset").takeIf { it.isNotBlank() }
        val hasMore = data.bool("has_more", false)
        return DynamicPage(items = items, offset = offset, hasMore = hasMore)
    }

    private fun parseDynamicItem(item: JsonObject?): DynamicItem? {
        if (item == null) return null
        val id = item.str("id_str").ifBlank { item.str("id") }
        if (id.isBlank()) return null
        val typeStr = item.str("type")
        val basic = item.obj("basic")
        val modules = item.obj("modules")
        val author = modules.obj("module_author")
        val dyn = modules.obj("module_dynamic")
        val stat = modules.obj("module_stat")

        val descText = dyn.obj("desc").str("text")
        val major = dyn.obj("major")
        val majorType = major.str("type")

        val dynamicType = when (typeStr) {
            "DYNAMIC_TYPE_WORD" -> DynamicType.WORD
            "DYNAMIC_TYPE_DRAW" -> DynamicType.DRAW
            "DYNAMIC_TYPE_AV" -> DynamicType.VIDEO
            "DYNAMIC_TYPE_FORWARD" -> DynamicType.FORWARD
            "DYNAMIC_TYPE_ARTICLE" -> DynamicType.ARTICLE
            else -> DynamicType.OTHER
        }

        val images = mutableListOf<String>()
        if (majorType == "MAJOR_TYPE_DRAW") {
            major.obj("draw").arr("items")?.forEach { picEl ->
                picEl.asObj()?.str("src")?.let { FormatUtils.fixUrl(it) }?.takeIf { it.isNotBlank() }
                    ?.let { images.add(it) }
            }
        } else if (majorType == "MAJOR_TYPE_OPUS") {
            major.obj("opus").arr("pics")?.forEach { picEl ->
                picEl.asObj()?.str("url")?.let { FormatUtils.fixUrl(it) }?.takeIf { it.isNotBlank() }
                    ?.let { images.add(it) }
            }
        }

        val video = if (majorType == "MAJOR_TYPE_ARCHIVE") {
            val arch = major.obj("archive")
            val bvid = arch.str("bvid")
            if (bvid.isNotBlank()) {
                DynamicVideo(
                    bvid = bvid,
                    aid = arch.long("aid"),
                    title = arch.str("title"),
                    cover = FormatUtils.fixUrl(arch.str("cover")),
                    desc = arch.str("desc"),
                    durationText = arch.str("duration_text"),
                    viewText = arch.obj("stat").str("play"),
                    danmakuText = arch.obj("stat").str("danmaku")
                )
            } else null
        } else null

        val opusSummaryText = if (descText.isBlank() && majorType == "MAJOR_TYPE_OPUS") {
            major.obj("opus")?.obj("summary").str("text")
        } else descText

        val articleTitle = when (majorType) {
            "MAJOR_TYPE_ARTICLE" -> major.obj("article").str("title").takeIf { it.isNotBlank() }
            "MAJOR_TYPE_OPUS" -> major.obj("opus").str("title").takeIf { it.isNotBlank() }
            else -> null
        }
        val articleSummary = when (majorType) {
            "MAJOR_TYPE_ARTICLE" -> major.obj("article").str("desc").takeIf { it.isNotBlank() }
            else -> null
        }
        val articleCover = if (majorType == "MAJOR_TYPE_ARTICLE") {
            major.obj("article").arr("covers")?.firstOrNull()?.toString()?.trim('"')
                ?.let { FormatUtils.fixUrl(it) }
        } else null

        val forwardOrig = item.obj("orig")?.let { parseDynamicItem(it) }

        val commentType = basic.int(
            "comment_type",
            when (dynamicType) {
                DynamicType.VIDEO -> 1
                DynamicType.DRAW -> 11
                DynamicType.ARTICLE -> 12
                else -> 17
            }
        )
        val commentOid = basic.str("comment_id_str").toLongOrNull()
            ?: video?.aid?.takeIf { it > 0L }
            ?: id.toLongOrNull()
            ?: 0L

        val pubTs = author.long("pub_ts")
        val pubTimeDesc = author.str("pub_time").ifBlank { FormatUtils.formatRelativeTime(pubTs) }

        return DynamicItem(
            id = id,
            type = dynamicType,
            authorMid = author.long("mid"),
            authorName = author.str("name", "UP主"),
            authorAvatar = FormatUtils.fixUrl(author.str("face")),
            authorVerify = author.obj("official_verify").str("desc"),
            pubTimeDesc = pubTimeDesc,
            pubTimestamp = pubTs,
            text = opusSummaryText,
            images = images,
            video = video,
            forwardOrig = forwardOrig,
            articleTitle = articleTitle,
            articleSummary = articleSummary,
            articleCover = articleCover,
            commentType = commentType,
            commentOid = commentOid,
            likeCount = stat.obj("like").int("count"),
            isLiked = stat.obj("like").bool("status", false),
            commentCount = stat.obj("comment").int("count"),
            forwardCount = stat.obj("forward").int("count")
        )
    }

    // ==================== User Space, Followings, Favorites, History ====================

    suspend fun getUserProfile(mid: Long): UserProfile {
        ensureFingerprint()
        val infoRoot = checkCode(
            getSignedJson("/x/space/wbi/acc/info", mapOf("mid" to mid.toString()))
        )
        val info = infoRoot.obj("data") ?: throw BiliApiException(-1, "無法取得用戶資料")
        val relRoot = runCatching {
            checkCode(getJson("$API_BASE/x/relation/stat?vmid=$mid"))
        }.getOrNull()
        val rel = relRoot?.obj("data")

        val upStatRoot = runCatching {
            checkCode(getJson("$API_BASE/x/space/upstat?mid=$mid"))
        }.getOrNull()
        val likes = upStatRoot?.obj("data")?.long("likes") ?: 0L

        return UserProfile(
            mid = info.long("mid", mid),
            name = info.str("name"),
            face = FormatUtils.fixUrl(info.str("face")),
            sign = info.str("sign"),
            level = info.int("level"),
            isVip = info.obj("vip").int("status", 0) == 1,
            followingCount = rel.int("following"),
            followerCount = rel.int("follower"),
            likeCount = likes,
            isFollowed = info.bool("is_followed", false),
            topPhoto = FormatUtils.fixUrl(info.str("top_photo"))
        )
    }

    suspend fun getSpaceVideos(mid: Long, page: Int = 1, pageSize: Int = 20): List<VideoCard> {
        ensureFingerprint()
        val root = checkCode(
            getSignedJson(
                "/x/space/wbi/arc/search",
                mapOf(
                    "mid" to mid.toString(),
                    "pn" to page.toString(),
                    "ps" to pageSize.toString(),
                    "order" to "pubdate"
                )
            )
        )
        val vlist = root.obj("data")?.obj("list").arr("vlist") ?: return emptyList()
        return vlist.mapNotNull { el -> parseVideoCardFromObj(el.asObj()) }
    }

    suspend fun getFollowings(vmid: Long, page: Int = 1, pageSize: Int = 30): List<SearchUser> {
        ensureFingerprint()
        val root = checkCode(
            getJson("$API_BASE/x/relation/followings?vmid=$vmid&pn=$page&ps=$pageSize&order=desc")
        )
        val list = root.obj("data").arr("list") ?: return emptyList()
        return list.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            SearchUser(
                mid = obj.long("mid"),
                uname = obj.str("uname"),
                face = FormatUtils.fixUrl(obj.str("face")),
                sign = obj.str("sign")
            )
        }
    }

    suspend fun modifyRelation(targetMid: Long, follow: Boolean) {
        val csrf = cookieStore.getCsrf()
        if (csrf.isBlank()) throw BiliApiException(-101, "請先登入後再關注 UP 主")
        checkCode(
            postForm(
                "$API_BASE/x/relation/modify",
                mapOf(
                    "fid" to targetMid.toString(),
                    "act" to if (follow) "1" else "2",
                    "re_src" to "11",
                    "csrf" to csrf
                )
            )
        )
    }

    suspend fun getFavoriteFolders(upMid: Long): List<FavFolder> {
        val root = checkCode(
            getJson("$API_BASE/x/v3/fav/folder/created/list-all?up_mid=$upMid")
        )
        val list = root.obj("data").arr("list") ?: return emptyList()
        return list.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            FavFolder(
                id = obj.long("id"),
                title = obj.str("title"),
                mediaCount = obj.int("media_count"),
                intro = obj.str("intro")
            )
        }
    }

    suspend fun getFavoriteVideos(mediaId: Long, page: Int = 1): List<VideoCard> {
        val root = checkCode(
            getJson("$API_BASE/x/v3/fav/resource/list?media_id=$mediaId&pn=$page&ps=20&platform=web")
        )
        val medias = root.obj("data").arr("medias") ?: return emptyList()
        return medias.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            val bvid = obj.str("bvid")
            if (bvid.isBlank()) return@mapNotNull null
            val upper = obj.obj("upper")
            val cnt = obj.obj("cnt_info")
            VideoCard(
                bvid = bvid,
                aid = obj.long("id"),
                title = obj.str("title"),
                cover = FormatUtils.fixUrl(obj.str("cover")),
                ownerMid = upper.long("mid"),
                ownerName = upper.str("name"),
                ownerFace = FormatUtils.fixUrl(upper.str("face")),
                viewCount = cnt.long("play"),
                danmakuCount = cnt.long("danmaku"),
                durationSec = obj.int("duration"),
                pubDate = obj.long("pubtime")
            )
        }
    }

    suspend fun getWatchHistory(maxId: Long = 0L): List<HistoryItem> {
        val url = buildString {
            append("$API_BASE/x/web-interface/history/cursor?type=archive&ps=25")
            if (maxId > 0L) append("&max=$maxId")
        }
        val root = checkCode(getJson(url))
        val list = root.obj("data").arr("list") ?: return emptyList()
        return list.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            val hist = obj.obj("history")
            val bvid = hist.str("bvid")
            if (bvid.isBlank()) return@mapNotNull null
            HistoryItem(
                bvid = bvid,
                aid = hist.long("oid"),
                cid = hist.long("cid"),
                title = obj.str("title"),
                cover = FormatUtils.fixUrl(obj.str("cover")),
                ownerName = obj.str("author_name"),
                ownerMid = obj.long("author_mid"),
                progressSec = obj.int("progress"),
                durationSec = obj.int("duration"),
                viewAt = obj.long("view_at")
            )
        }
    }

    // ==================== Video Interactions ====================

    suspend fun likeVideo(aid: Long, like: Boolean) {
        val csrf = cookieStore.getCsrf()
        if (csrf.isBlank()) throw BiliApiException(-101, "請先登入後再按讚")
        checkCode(
            postForm(
                "$API_BASE/x/web-interface/archive/like",
                mapOf(
                    "aid" to aid.toString(),
                    "like" to if (like) "1" else "2",
                    "csrf" to csrf
                )
            )
        )
    }

    suspend fun coinVideo(aid: Long, multiply: Int = 1) {
        val csrf = cookieStore.getCsrf()
        if (csrf.isBlank()) throw BiliApiException(-101, "請先登入後再投幣")
        checkCode(
            postForm(
                "$API_BASE/x/web-interface/coin/add",
                mapOf(
                    "aid" to aid.toString(),
                    "multiply" to multiply.toString(),
                    "select_like" to "0",
                    "csrf" to csrf
                )
            )
        )
    }

    suspend fun favoriteVideo(aid: Long, folderId: Long, add: Boolean) {
        val csrf = cookieStore.getCsrf()
        if (csrf.isBlank()) throw BiliApiException(-101, "請先登入後再收藏")
        val fields = mutableMapOf(
            "rid" to aid.toString(),
            "type" to "2",
            "csrf" to csrf
        )
        if (add) {
            fields["add_media_ids"] = folderId.toString()
        } else {
            fields["del_media_ids"] = folderId.toString()
        }
        checkCode(postForm("$API_BASE/x/v3/fav/resource/deal", fields))
    }
}
