package com.autoayaz.media.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.ui.theme.AutoAyazColors

@Composable
fun LocalMediaScreen(
    audioItems: List<MediaEntry>,
    videoItems: List<MediaEntry>,
    favoriteIds: Set<String>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlay: (MediaEntry, List<MediaEntry>) -> Unit,
    onToggleFavorite: (MediaEntry) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedFolder by remember { mutableStateOf("Tümü") }

    val activeItems = if (selectedTab == 0) audioItems else videoItems
    val folders = remember(activeItems) {
        listOf("Tümü") + activeItems.map { it.group }.distinct().sorted()
    }
    val filtered = remember(activeItems, selectedFolder) {
        if (selectedFolder == "Tümü") activeItems
        else activeItems.filter { it.group == selectedFolder }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoAyazColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Yerel Medya",
                style = MaterialTheme.typography.headlineSmall,
                color = AutoAyazColors.TextPrimary
            )
            IconButton(onClick = onRescan) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Yeniden Tara",
                    tint = AutoAyazColors.Primary
                )
            }
        }

        if (!hasPermission) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Cihazdaki müzik ve video klasörlerini göstermek için medya okuma izni gerekiyor.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AutoAyazColors.TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = onRequestPermission) {
                    Text("İzin Ver ve Tara")
                }
            }
        } else {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = AutoAyazColors.Surface,
                contentColor = AutoAyazColors.Primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; selectedFolder = "Tümü" },
                    text = { Text("Müzik (${audioItems.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; selectedFolder = "Tümü" },
                    text = { Text("Video (${videoItems.size})") }
                )
            }

            if (folders.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(folders) { folder ->
                        FilterChip(
                            selected = selectedFolder == folder,
                            onClick = { selectedFolder = folder },
                            label = { Text(folder) }
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "Bu klasörde medya bulunamadı.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AutoAyazColors.TextSecondary,
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    }
                }
                items(filtered, key = { it.id }) { entry ->
                    MediaRowCard(
                        entry = entry,
                        isFavorite = entry.id in favoriteIds,
                        leadingIcon = if (entry.isVideo) Icons.Rounded.VideoFile else Icons.Rounded.AudioFile,
                        onClick = { onPlay(entry, filtered) },
                        onToggleFavorite = { onToggleFavorite(entry) }
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
fun MediaRowCard(
    entry: MediaEntry,
    isFavorite: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    extraTag: String? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = AutoAyazColors.Surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = AutoAyazColors.Primary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AutoAyazColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(entry.subtitle.ifBlank { null }, extraTag).joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AutoAyazColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) AutoAyazColors.Secondary else AutoAyazColors.TextMuted
                )
            }
        }
    }
}
