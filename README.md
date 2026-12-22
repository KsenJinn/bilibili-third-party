# BiliPulse — 第三方嗶哩嗶哩 Android 客戶端（Kotlin + Jetpack Compose）

以 **評論查看** 與 **動態查看** 為核心體驗打造的原生 Android 第三方 Bilibili 客戶端，採用 Material 3（Sakura Pink `#FB7299` / Bili Blue `#00AEEC`）與深色/淺色雙主題設計。

## 主要功能

- **動態查看 (`DynamicsScreen` / `DynamicDetailScreen`)**
  - 支援個人關注動態流（登入後）與公開 UP 主動態 / 示範模式（未登入）
  - 完整支援動態類型：**文字**、**圖文九宮格（點擊放大預覽）**、**投稿影片（點擊直接播放）**、**轉發動態（巢狀原動態卡片）**、**專欄**
  - 篩選標籤：`全部`、`影片`、`圖文`、`轉發`
  - 動態詳情頁內建完整評論區、排序切換、樓中樓展開與發表回覆
- **評論系統 (`CommentComponents`)**
  - 主評論與樓中樓預覽箱（點擊「共 X 條回覆」展開 `ModalBottomSheet` 查看完整子評論）
  - 支援 `按熱度` / `按時間` 排序切換
  - 保留等級徽章 (`LV0`–`LV6`)、置頂標記、UP 主按讚標記、IP 屬地、評論附圖放大預覽
  - 支援發表新評論、回覆指定用戶與評論按讚（登入後透過真實 API 送出；示範/訪客模式支援即時本地預覽）
- **影片播放與彈幕 (`VideoDetailScreen` / `DanmakuOverlay`)**
  - 使用 **Media3 ExoPlayer** + `OkHttpDataSource` 夾帶 `Referer: https://www.bilibili.com/` 與 `User-Agent`
  - 優先請求 MP4 Progressive (`fnval=1`)，自動回退至 DASH 影音分離合併播放 (`MergingMediaSource`)
  - 自訂 Compose `Canvas` 彈幕渲染層，支援從 `https://comment.bilibili.com/{cid}.xml` 解析並同步顯示滾動 / 頂部 / 底部彈幕
  - 支援分 P 選集、全螢幕橫向切換、進度條拖曳、按讚 / 投幣 / 收藏 / 分享
- **首頁探索與搜尋 (`HomeScreen` / `SearchScreen`)**
  - 推薦（雙欄瀑布流）與熱門排行列表
  - 支援熱搜關鍵字、本地搜尋紀錄、影片 / UP 主雙分類結果，以及輸入 **BV 號直接跳轉影片**
- **UP 主主頁與收藏/關注 (`UserSpaceScreen` / `CollectionsScreen`)**
  - 查看 UP 主個人簡介、粉絲/關注/獲讚數據、關注/取消關注
  - UP 主 `動態` 與 `影片` 雙分頁
  - 收藏夾、觀看紀錄與關注列表管理
- **帳號登入 (`QrLoginDialog`)**
  - 支援 **真實 Bilibili Passport QR Code 掃碼登入**（ZXing 繪製二維碼 + 每 2 秒輪詢狀態）
  - 支援 **手動貼上 Cookie (`SESSDATA` / `bili_jct` / `DedeUserID`)**
  - 使用 `BiliCookieStore`（持久化 OkHttp CookieJar）並自動獲取 `buvid3`/`buvid4` 與 **WBI 簽名金鑰**
  - 內建一鍵切換 **示範模式**，且當即時 API 連線受限或遇風控時自動平滑回退

## 專案結構

```text
BiliPulse/
├── app/src/main/java/com/bilipulse/app/
│   ├── BiliPulseApp.kt                 # Application 單例初始化
│   ├── MainActivity.kt                 # Compose Navigation 與底部導覽列
│   ├── data/
│   │   ├── model/                      # 資料模型與格式化工具 (BiliModels, FormatUtils)
│   │   ├── network/                    # BiliApiClient, WbiSigner, BiliCookieStore, DanmakuParser
│   │   └── repository/                 # BiliRepository, AppPreferences, DemoDataProvider
│   └── ui/
│       ├── theme/                      # Material 3 淺色/深色主題
│       ├── components/                 # 共用元件、DynamicCard、CommentSection、DanmakuOverlay
│       └── screens/                    # Home, Dynamics, Collections, Search, Profile, VideoDetail, DynamicDetail, UserSpace, QrLoginDialog
└── app/src/test/java/com/bilipulse/app/ # 單元測試 (WbiSignerTest, FormatUtilsTest)
```

## 建置與測試指令

```bash
cd BiliPulse
gradle testDebugUnitTest
gradle assembleDebug
```

Debug APK 輸出位置：`app/build/outputs/apk/debug/app-debug.apk`

> **免責聲明**：本專案為非官方第三方學習與開發示範專案，與嗶哩嗶哩（bilibili）官方無關，請遵守相關平台服務條款。
