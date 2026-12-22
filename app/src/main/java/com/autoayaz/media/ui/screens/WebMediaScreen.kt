package com.autoayaz.media.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.autoayaz.media.data.model.WebBookmark
import com.autoayaz.media.ui.theme.AutoAyazColors
import java.util.UUID

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebMediaScreen(
    bookmarks: List<WebBookmark>,
    onAddBookmark: (WebBookmark) -> Unit
) {
    val context = LocalContext.current
    var currentUrl by remember { mutableStateOf(bookmarks.firstOrNull()?.url ?: "https://m.youtube.com") }
    var addressBar by remember { mutableStateOf(currentUrl) }
    var showAddBookmark by remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (!url.isNullOrBlank()) {
                        addressBar = url
                        currentUrl = url
                    }
                }
            }
            webChromeClient = WebChromeClient()
            loadUrl(currentUrl)
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoAyazColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (webView.canGoBack()) webView.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = AutoAyazColors.TextPrimary)
            }
            OutlinedTextField(
                value = addressBar,
                onValueChange = { addressBar = it },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                val target = if (addressBar.startsWith("http://") || addressBar.startsWith("https://")) {
                    addressBar
                } else {
                    "https://$addressBar"
                }
                webView.loadUrl(target)
            }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Git", tint = AutoAyazColors.Primary)
            }
            IconButton(onClick = { showAddBookmark = true }) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Yer İmi Ekle", tint = AutoAyazColors.Secondary)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(bookmarks, key = { it.id }) { bm ->
                FilterChip(
                    selected = currentUrl.startsWith(bm.url),
                    onClick = {
                        addressBar = bm.url
                        currentUrl = bm.url
                        webView.loadUrl(bm.url)
                    },
                    label = { Text(bm.title) }
                )
            }
        }

        AndroidView(
            factory = { webView },
            modifier = Modifier.weight(1f)
        )
    }

    if (showAddBookmark) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBookmark = false },
            containerColor = AutoAyazColors.Surface,
            title = { Text("Yer İmi Ekle") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Başlık") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAddBookmark(
                        WebBookmark(
                            id = UUID.randomUUID().toString(),
                            title = title.ifBlank { currentUrl.removePrefix("https://").take(18) },
                            url = currentUrl
                        )
                    )
                    showAddBookmark = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBookmark = false }) { Text("İptal") }
            }
        )
    }
}
