package com.bilipulse.app.data.repository

import com.bilipulse.app.data.model.CommentItem
import com.bilipulse.app.data.model.CommentPage
import com.bilipulse.app.data.model.DanmakuItem
import com.bilipulse.app.data.model.DynamicItem
import com.bilipulse.app.data.model.DynamicPage
import com.bilipulse.app.data.model.DynamicType
import com.bilipulse.app.data.model.DynamicVideo
import com.bilipulse.app.data.model.FavFolder
import com.bilipulse.app.data.model.HistoryItem
import com.bilipulse.app.data.model.SearchUser
import com.bilipulse.app.data.model.UserProfile
import com.bilipulse.app.data.model.VideoCard
import com.bilipulse.app.data.model.VideoDetail
import com.bilipulse.app.data.model.VideoPage

/**
 * Rich Traditional Chinese demo dataset used when the user enables Demo Mode,
 * browses without logging in on auth-gated endpoints, or encounters network/412 issues.
 */
object DemoDataProvider {

    val popularUps = listOf(
        SearchUser(
            mid = 946974L,
            uname = "影視颶風",
            face = "",
            sign = "無限進步！探索影像、科技與創作的極致邊界。",
            fans = 9820000,
            videos = 412,
            level = 6
        ),
        SearchUser(
            mid = 517327498L,
            uname = "老師好我叫何同學",
            face = "",
            sign = "數碼科技與奇思妙想的實驗室。",
            fans = 11450000,
            videos = 84,
            level = 6
        ),
        SearchUser(
            mid = 1234567L,
            uname = "極客灣Geekerwan",
            face = "",
            sign = "硬核晶片評測、架構剖析與極客科普。",
            fans = 4280000,
            videos = 265,
            level = 6
        ),
        SearchUser(
            mid = 2345678L,
            uname = "秋芝攝影誌",
            face = "",
            sign = "紀錄東京與台北的街角光影，分享色調與運鏡技巧。",
            fans = 682000,
            videos = 138,
            level = 5
        )
    )

    val videos: List<VideoCard> = listOf(
        VideoCard(
            bvid = "BV1demo0001",
            aid = 10001L,
            cid = 20001L,
            title = "【4K HDR】花三個月打造極簡 Android 第三方嗶哩客戶端，完整保留評論與動態流！",
            cover = "",
            ownerMid = 946974L,
            ownerName = "影視颶風",
            viewCount = 1284500,
            danmakuCount = 8420,
            durationSec = 764,
            pubDate = System.currentTimeMillis() / 1000L - 3600 * 5,
            desc = "這次帶大家深入體驗 Kotlin + Jetpack Compose 打造流暢的 Bilibili 第三方客戶端，包含真實 WBI 簽名、樓中樓評論區與關注動態瀑布流。",
            rcmdReason = "12萬按讚"
        ),
        VideoCard(
            bvid = "BV1demo0002",
            aid = 10002L,
            cid = 20002L,
            title = "京都雨夜漫步 4K 雙聲道：鴨川、祇園與靜謐巷弄的環境音紀錄",
            cover = "",
            ownerMid = 2345678L,
            ownerName = "秋芝攝影誌",
            viewCount = 542100,
            danmakuCount = 2130,
            durationSec = 1420,
            pubDate = System.currentTimeMillis() / 1000L - 3600 * 14,
            desc = "雨滴落在石板路上的聲音特別療癒，推薦戴上耳機在深夜慢慢看。",
            rcmdReason = "編輯推薦"
        ),
        VideoCard(
            bvid = "BV1demo0003",
            aid = 10003L,
            cid = 20003L,
            title = "2026 手機旗艦晶片大橫評：能效曲線與 AI 推論速度全面實測！",
            cover = "",
            ownerMid = 1234567L,
            ownerName = "極客灣Geekerwan",
            viewCount = 2940000,
            danmakuCount = 19800,
            durationSec = 1152,
            pubDate = System.currentTimeMillis() / 1000L - 86400 * 2,
            desc = "這次我們不只看跑分，更完整測量了長時間遊戲負載與螢幕亮度功耗表現。",
            rcmdReason = "熱門榜 #3"
        ),
        VideoCard(
            bvid = "BV1demo0004",
            aid = 10004L,
            cid = 20004L,
            title = "我做了一個會在桌面上陪我寫程式的實體番茄鐘機械臂",
            cover = "",
            ownerMid = 517327498L,
            ownerName = "老師好我叫何同學",
            viewCount = 3810000,
            danmakuCount = 27400,
            durationSec = 685,
            pubDate = System.currentTimeMillis() / 1000L - 86400 * 3,
            desc = "只要我開始滑手機超過兩分鐘，它就會輕輕敲一下我的螢幕提醒我。",
            rcmdReason = "高分佳作"
        ),
        VideoCard(
            bvid = "BV1demo0005",
            aid = 10005L,
            cid = 20005L,
            title = "從零理解 ExoPlayer 與彈幕渲染管線：如何讓 60fps 彈幕完全不掉幀？",
            cover = "",
            ownerMid = 1234567L,
            ownerName = "極客灣Geekerwan",
            viewCount = 328000,
            danmakuCount = 1560,
            durationSec = 890,
            pubDate = System.currentTimeMillis() / 1000L - 86400 * 4,
            desc = "拆解 Compose Canvas 軌道避讓演算法與播放時鐘同步機制。",
            rcmdReason = "科技精選"
        ),
        VideoCard(
            bvid = "BV1demo0006",
            aid = 10006L,
            cid = 20006L,
            title = "一個人去北海道看冬日流冰：網走、知床五天四夜獨旅紀錄",
            cover = "",
            ownerMid = 2345678L,
            ownerName = "秋芝攝影誌",
            viewCount = 789400,
            danmakuCount = 4320,
            durationSec = 1024,
            pubDate = System.currentTimeMillis() / 1000L - 86400 * 5,
            desc = "零下 12 度的清晨，整片鄂霍次克海都結成了白色的畫布。",
            rcmdReason = "旅遊熱播"
        )
    )

    val dynamics: List<DynamicItem> = listOf(
        DynamicItem(
            id = "990001001",
            type = DynamicType.VIDEO,
            authorMid = 946974L,
            authorName = "影視颶風",
            authorAvatar = "",
            authorVerify = "bilibili 2025 百大UP主",
            pubTimeDesc = "2 小時前",
            pubTimestamp = System.currentTimeMillis() / 1000L - 7200,
            text = "新片上架！這次我們挑戰用極簡設計重新想像第三方 B 站客戶端，重點把「評論區樓中樓」與「關注動態」做得乾淨又好讀。歡迎大家在評論區留言你最常用哪個功能！",
            video = DynamicVideo(
                bvid = "BV1demo0001",
                aid = 10001L,
                title = "【4K HDR】花三個月打造極簡 Android 第三方嗶哩客戶端，完整保留評論與動態流！",
                cover = "",
                desc = "Kotlin + Jetpack Compose 實戰紀錄",
                durationText = "12:44",
                viewText = "128.4萬",
                danmakuText = "8420"
            ),
            commentType = 1,
            commentOid = 10001L,
            likeCount = 42800,
            commentCount = 3124,
            forwardCount = 1580
        ),
        DynamicItem(
            id = "990001002",
            type = DynamicType.DRAW,
            authorMid = 2345678L,
            authorName = "秋芝攝影誌",
            authorAvatar = "",
            authorVerify = "知名攝影 UP 主",
            pubTimeDesc = "5 小時前",
            pubTimestamp = System.currentTimeMillis() / 1000L - 18000,
            text = "昨晚在京都鴨川旁遇見今年第一場細雨，光暈打在老木屋的暖簾上真的太像電影畫面了。\n順便分享這組夜景直出的色溫參數：色溫 4600K、陰影 +18、高光 -35。",
            images = listOf("demo_img_kyoto_1", "demo_img_kyoto_2", "demo_img_kyoto_3"),
            commentType = 11,
            commentOid = 990001002L,
            likeCount = 18650,
            commentCount = 892,
            forwardCount = 421
        ),
        DynamicItem(
            id = "990001003",
            type = DynamicType.WORD,
            authorMid = 1234567L,
            authorName = "極客灣Geekerwan",
            authorAvatar = "",
            authorVerify = "知名科技 UP 主",
            pubTimeDesc = "昨天",
            pubTimestamp = System.currentTimeMillis() / 1000L - 86400,
            text = "今天在實驗室整理了一整排測試機的電池健康度資料，意外發現去年兩台主打快充的機型衰退控制得比預期好很多。大家比較在意「5分鐘回血 50%」還是「用三年健康度維持 90%」？評論區聊聊看法～",
            commentType = 17,
            commentOid = 990001003L,
            likeCount = 12400,
            commentCount = 2418,
            forwardCount = 310
        ),
        DynamicItem(
            id = "990001004",
            type = DynamicType.FORWARD,
            authorMid = 517327498L,
            authorName = "老師好我叫何同學",
            authorAvatar = "",
            authorVerify = "bilibili 2025 百大UP主",
            pubTimeDesc = "2 天前",
            pubTimestamp = System.currentTimeMillis() / 1000L - 172800,
            text = "這個評論區排版看了好舒服！尤其是動態裡直接點開樓中樓回覆完全不用跳轉好多層，這才是大家想要的高效率閱讀體驗。",
            forwardOrig = DynamicItem(
                id = "990001001",
                type = DynamicType.VIDEO,
                authorMid = 946974L,
                authorName = "影視颶風",
                authorAvatar = "",
                pubTimeDesc = "2 天前",
                text = "分享一下我們這週新測試的行動端介面設計草圖與互動細節：",
                video = DynamicVideo(
                    bvid = "BV1demo0004",
                    aid = 10004L,
                    title = "我做了一個會在桌面上陪我寫程式的實體番茄鐘機械臂",
                    cover = "",
                    durationText = "11:25",
                    viewText = "381萬",
                    danmakuText = "2.7萬"
                ),
                commentType = 1,
                commentOid = 10004L
            ),
            commentType = 17,
            commentOid = 990001004L,
            likeCount = 35200,
            commentCount = 1940,
            forwardCount = 870
        ),
        DynamicItem(
            id = "990001005",
            type = DynamicType.ARTICLE,
            authorMid = 1234567L,
            authorName = "極客灣Geekerwan",
            authorAvatar = "",
            authorVerify = "知名科技 UP 主",
            pubTimeDesc = "3 天前",
            pubTimestamp = System.currentTimeMillis() / 1000L - 259200,
            text = "整理成文字專欄了，方便想慢慢對照數據的朋友收藏：",
            articleTitle = "2026 旗艦 SoC 架構深潛與能效實測完整圖表",
            articleSummary = "從制程節點、快取層級到 GPU 光追管線，一篇文章看懂今年旗艦處理器的所有關鍵進步與取捨。",
            commentType = 12,
            commentOid = 990001005L,
            likeCount = 9310,
            commentCount = 540,
            forwardCount = 612
        )
    )

    fun getVideoDetail(bvid: String): VideoDetail {
        val card = videos.find { it.bvid == bvid } ?: videos.first()
        return VideoDetail(
            bvid = card.bvid,
            aid = card.aid,
            cid = card.cid,
            title = card.title,
            cover = card.cover,
            desc = card.desc.ifBlank { "這是一支示範影片。切換至「即時 API 模式」或使用 QR Code 登入後即可載入真實嗶哩嗶哩影片、彈幕、評論區與個人關注動態。" },
            ownerMid = card.ownerMid,
            ownerName = card.ownerName,
            ownerFace = card.ownerFace,
            viewCount = card.viewCount,
            danmakuCount = card.danmakuCount,
            likeCount = (card.viewCount * 0.08).toLong().coerceAtLeast(120L),
            coinCount = (card.viewCount * 0.03).toLong().coerceAtLeast(45L),
            favCount = (card.viewCount * 0.04).toLong().coerceAtLeast(60L),
            replyCount = 48L,
            shareCount = (card.viewCount * 0.01).toLong().coerceAtLeast(18L),
            pubDate = card.pubDate,
            pages = listOf(
                VideoPage(card.cid, 1, "正片完整版", card.durationSec),
                VideoPage(card.cid + 1, 2, "幕後花絮與技術解析", 285)
            )
        )
    }

    fun getComments(oid: Long, type: Int, sortMode: Int): CommentPage {
        val now = System.currentTimeMillis() / 1000L
        val base = listOf(
            CommentItem(
                rpid = 5001L + oid,
                oid = oid,
                type = type,
                mid = 946974L,
                userName = "影視颶風",
                userAvatar = "",
                level = 6,
                vipActive = true,
                content = "【置頂】感謝大家的支持！這個第三方客戶端示範模式完整保留了主評論、樓中樓展開、動態流與彈幕同步功能。如果有任何想保留的細節歡迎在樓下回覆～",
                timeDesc = "3 小時前",
                ctime = now - 10800,
                ipLocation = "浙江",
                likeCount = 4820,
                replyCount = 3,
                isPinned = true,
                isUpLiked = true,
                subReplies = listOf(
                    CommentItem(
                        rpid = 50011L + oid,
                        oid = oid,
                        type = type,
                        rootId = 5001L + oid,
                        parentId = 5001L + oid,
                        mid = 70001L,
                        userName = "深夜咖啡貓",
                        userAvatar = "",
                        level = 5,
                        content = "終於不用在首頁一直滑到不相關的廣告了，只看動態跟評論區真的超爽！",
                        timeDesc = "2 小時前",
                        ctime = now - 7200,
                        ipLocation = "台灣",
                        likeCount = 612
                    ),
                    CommentItem(
                        rpid = 50012L + oid,
                        oid = oid,
                        type = type,
                        rootId = 5001L + oid,
                        parentId = 50011L + oid,
                        mid = 70002L,
                        userName = "青禾架構師",
                        userAvatar = "",
                        level = 6,
                        vipActive = true,
                        content = "回覆 @深夜咖啡貓 ：深色模式和字距排得也很舒服，睡前滑動態不刺眼。",
                        timeDesc = "1 小時前",
                        ctime = now - 3600,
                        ipLocation = "香港",
                        likeCount = 248
                    )
                )
            ),
            CommentItem(
                rpid = 5002L + oid,
                oid = oid,
                type = type,
                mid = 70003L,
                userName = "星夜旅人K",
                userAvatar = "",
                level = 5,
                content = "評論區的層級真的很清楚，IP 屬地、等級徽章、樓中樓預覽和點讚狀態都有保留，而且切換「按熱度 / 按時間」非常順滑！",
                timeDesc = "50 分鐘前",
                ctime = now - 3000,
                ipLocation = "日本",
                likeCount = 1930,
                replyCount = 2,
                isUpLiked = true,
                subReplies = listOf(
                    CommentItem(
                        rpid = 50021L + oid,
                        oid = oid,
                        type = type,
                        rootId = 5002L + oid,
                        parentId = 5002L + oid,
                        mid = 70004L,
                        userName = "羽風聽雨",
                        userAvatar = "",
                        level = 4,
                        content = "對！而且點開動態裡的影片就能直接進播放器看彈幕，動線超自然。",
                        timeDesc = "32 分鐘前",
                        ctime = now - 1920,
                        ipLocation = "台北",
                        likeCount = 89
                    )
                )
            ),
            CommentItem(
                rpid = 5003L + oid,
                oid = oid,
                type = type,
                mid = 70005L,
                userName = "抹茶冰沙不加糖",
                userAvatar = "",
                level = 4,
                vipActive = true,
                content = "想敲碗未來加上評論區長按複製文字和更進階的彈幕過濾關鍵字功能～已經先點讚收藏了！",
                timeDesc = "18 分鐘前",
                ctime = now - 1080,
                ipLocation = "廣東",
                likeCount = 415,
                replyCount = 0
            ),
            CommentItem(
                rpid = 5004L + oid,
                oid = oid,
                type = type,
                mid = 70006L,
                userName = "阿明愛寫Kotlin",
                userAvatar = "",
                level = 5,
                content = "WBI 簽名加上 OkHttp CookieJar 持久化的架構寫得很乾淨，QR Code 掃碼登入成功後直接就能拉取關注動態流了。",
                timeDesc = "5 分鐘前",
                ctime = now - 300,
                ipLocation = "上海",
                likeCount = 128,
                replyCount = 1,
                subReplies = listOf(
                    CommentItem(
                        rpid = 50041L + oid,
                        oid = oid,
                        type = type,
                        rootId = 5004L + oid,
                        parentId = 5004L + oid,
                        mid = 70007L,
                        userName = "Compose小白",
                        userAvatar = "",
                        level = 3,
                        content = "請問未登入也能看公開影片評論跟 UP 主動態嗎？",
                        timeDesc = "2 分鐘前",
                        ctime = now - 120,
                        ipLocation = "台中",
                        likeCount = 21
                    )
                )
            )
        )
        val sorted = if (sortMode == 2) {
            base.sortedByDescending { it.ctime }
        } else {
            base.sortedWith(compareByDescending<CommentItem> { it.isPinned }.thenByDescending { it.likeCount })
        }
        return CommentPage(items = sorted, totalCount = sorted.size, isEnd = true, sortMode = sortMode)
    }

    fun getDanmaku(): List<DanmakuItem> = listOf(
        DanmakuItem("d1", 0.5f, 1, 25, 0xFFFFFFFF.toInt(), "前排佔座！終於等到更新了"),
        DanmakuItem("d2", 1.8f, 5, 25, 0xFFFB7299.toInt(), "這 UI 質感太舒服了吧"),
        DanmakuItem("d3", 2.9f, 1, 25, 0xFF00AEEC.toInt(), "保留評論和動態才是核心靈魂！"),
        DanmakuItem("d4", 4.2f, 1, 25, 0xFFFFFFFF.toInt(), "樓中樓展開超順滑"),
        DanmakuItem("d5", 5.6f, 4, 25, 0xFFFFD166.toInt(), "深夜刷動態福音"),
        DanmakuItem("d6", 7.1f, 1, 25, 0xFFFFFFFF.toInt(), "彈幕軌道避讓做得很乾淨"),
        DanmakuItem("d7", 8.8f, 1, 25, 0xFF80ED99.toInt(), "2026 了終於有純淨版客戶端"),
        DanmakuItem("d8", 10.5f, 5, 25, 0xFFFFFFFF.toInt(), "按讚投幣收藏三連支持！"),
        DanmakuItem("d9", 12.2f, 1, 25, 0xFFFB7299.toInt(), "支援掃碼登入好評"),
        DanmakuItem("d10", 14.0f, 1, 25, 0xFFFFFFFF.toInt(), "這深色模式太適合睡前看了"),
        DanmakuItem("d11", 16.5f, 1, 25, 0xFF00AEEC.toInt(), "Kotlin + Compose 讚讚"),
        DanmakuItem("d12", 19.0f, 4, 25, 0xFFFFFFFF.toInt(), "截圖留念！")
    )

    fun getUserProfile(mid: Long): UserProfile {
        val up = popularUps.find { it.mid == mid } ?: popularUps.first()
        return UserProfile(
            mid = up.mid,
            name = up.uname,
            face = up.face,
            sign = up.sign,
            level = up.level,
            isVip = true,
            followingCount = 128,
            followerCount = up.fans,
            likeCount = up.fans.toLong() * 8L,
            isFollowed = true
        )
    }

    fun getFavFolders(): List<FavFolder> = listOf(
        FavFolder(101L, "預設收藏夾", mediaCount = 3, intro = "平常喜歡的影片與技術分享"),
        FavFolder(102L, "深夜療癒風景", mediaCount = 2, intro = "適合戴耳機放空看的 4K 紀錄片"),
        FavFolder(103L, "開發與架構筆記", mediaCount = 2, intro = "Android / Kotlin / 彈幕渲染")
    )

    fun getHistory(): List<HistoryItem> = videos.take(3).mapIndexed { idx, v ->
        HistoryItem(
            bvid = v.bvid,
            aid = v.aid,
            cid = v.cid,
            title = v.title,
            cover = v.cover,
            ownerName = v.ownerName,
            ownerMid = v.ownerMid,
            progressSec = 120 + idx * 95,
            durationSec = v.durationSec,
            viewAt = System.currentTimeMillis() / 1000L - (idx + 1) * 3600L
        )
    }

    val hotSearchKeywords = listOf(
        "Kotlin Compose 教學",
        "影視颶風",
        "4K 京都雨夜",
        "旗艦晶片評測",
        "極客灣",
        "何同學",
        "北海道冬日流冰",
        "ExoPlayer 彈幕",
        "獨立開發者",
        "桌搭改造"
    )
}
