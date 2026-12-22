package com.bilipulse.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bilipulse.app.data.model.QrLoginStatus
import com.bilipulse.app.data.repository.BiliRepository
import com.bilipulse.app.ui.theme.BiliBlue
import com.bilipulse.app.ui.theme.BiliPink
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QrLoginDialog(
    repo: BiliRepository,
    onDismiss: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusText by remember { mutableStateOf("正在產生登入 QR Code…") }
    var qrcodeKey by remember { mutableStateOf("") }
    var isExpiredOrError by remember { mutableStateOf(false) }
    var manualCookie by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }

    fun loadNewQr() {
        scope.launch {
            isExpiredOrError = false
            qrBitmap = null
            statusText = "正在產生登入 QR Code…"
            runCatching {
                val session = repo.generateQrLogin()
                qrcodeKey = session.qrcodeKey
                qrBitmap = generateQrBitmap(session.url, 560)
                statusText = "請打開嗶哩嗶哩 App 掃描下方二維碼"
            }.onFailure { e ->
                isExpiredOrError = true
                statusText = "無法取得 QR Code：${e.message}\n可改用「手動 Cookie」或直接體驗示範模式"
            }
        }
    }

    LaunchedEffect(tab) {
        if (tab == 0 && qrcodeKey.isBlank()) {
            loadNewQr()
        }
    }

    // Poll QR login status every 2 seconds
    LaunchedEffect(qrcodeKey, tab) {
        if (tab != 0 || qrcodeKey.isBlank()) return@LaunchedEffect
        while (true) {
            delay(2000L)
            val result = runCatching { repo.pollQrLogin(qrcodeKey) }.getOrNull() ?: continue
            statusText = result.message
            when (result.status) {
                QrLoginStatus.SUCCESS -> {
                    repo.refreshAuthUser()
                    onLoginSuccess()
                    return@LaunchedEffect
                }
                QrLoginStatus.EXPIRED, QrLoginStatus.ERROR -> {
                    isExpiredOrError = true
                    return@LaunchedEffect
                }
                else -> {}
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "登入嗶哩嗶哩帳號",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "關閉")
                    }
                }

                TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("QR Code 掃碼") }
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("手動 Cookie") }
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (tab == 0) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = qrBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Bilibili 登入 QR Code",
                                    modifier = Modifier
                                        .size(196.dp)
                                        .padding(4.dp)
                                )
                            } else if (!isExpiredOrError) {
                                CircularProgressIndicator(color = BiliPink)
                            } else {
                                TextButton(onClick = { loadNewQr() }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = BiliPink)
                                    Spacer(Modifier.width(4.dp))
                                    Text("重新產生", color = BiliPink)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (isExpiredOrError) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { loadNewQr() }) {
                                Text("刷新 QR Code", color = BiliBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "貼上包含 SESSDATA、bili_jct 與 DedeUserID 的 Cookie 字串，將僅儲存於本機裝置。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = manualCookie,
                            onValueChange = { manualCookie = it; manualError = null },
                            placeholder = { Text("SESSDATA=...; bili_jct=...; DedeUserID=...") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        manualError?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val user = repo.applyManualCookie(manualCookie.trim())
                                        if (user.isLoggedIn) {
                                            onLoginSuccess()
                                        } else {
                                            manualError = "Cookie 無效或已過期，請重新確認"
                                        }
                                    }.onFailure { e ->
                                        manualError = "驗證失敗：${e.message}"
                                    }
                                }
                            },
                            enabled = manualCookie.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = BiliPink),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("驗證並儲存")
                        }
                    }
                }
            }
        }
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
        val offset = y * sizePx
        for (x in 0 until sizePx) {
            pixels[offset + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
        }
    }
    return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    }
}
