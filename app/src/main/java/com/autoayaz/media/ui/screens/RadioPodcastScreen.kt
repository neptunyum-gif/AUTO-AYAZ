package com.autoayaz.media.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.PodcastFeed
import com.autoayaz.media.ui.theme.AutoAyazColors
import java.util.UUID

@Composable
fun RadioPodcastScreen(
    radioStations: List<MediaEntry>,
    podcastFeeds: List<PodcastFeed>,
    podcastEpisodes: List<MediaEntry>,
    audiobooks: List<MediaEntry>,
    isLoading: Boolean,
    favoriteIds: Set<String>,
    onSearchRadio: (String) -> Unit,
    onLoadPodcastFeed: (PodcastFeed) -> Unit,
    onAddPodcastFeed: (PodcastFeed) -> Unit,
    onLoadAudiobooks: () -> Unit,
    onOpenAudiobook: (MediaEntry) -> Unit,
    onPlay: (MediaEntry, List<MediaEntry>) -> Unit,
    onToggleFavorite: (MediaEntry) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var radioQuery by remember { mutableStateOf("") }
    var showAddPodcast by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoAyazColors.Background)
    ) {
        Text(
            text = "Radyo, Podcast & Sesli Kitap",
            style = MaterialTheme.typography.headlineSmall,
            color = AutoAyazColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = AutoAyazColors.Surface,
            contentColor = AutoAyazColors.Primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Radyo") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Podcast") })
            Tab(
                selected = selectedTab == 2,
                onClick = {
                    selectedTab = 2
                    if (audiobooks.isEmpty()) onLoadAudiobooks()
                },
                text = { Text("Kitaplık") }
            )
        }

        if (isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = AutoAyazColors.Primary)
            }
        }

        when (selectedTab) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = radioQuery,
                        onValueChange = { radioQuery = it },
                        placeholder = { Text("Radyo istasyonu ara...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSearchRadio(radioQuery) }) {
                        Text("Ara")
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(radioStations, key = { it.id }) { station ->
                        MediaRowCard(
                            entry = station,
                            isFavorite = station.id in favoriteIds,
                            leadingIcon = Icons.Rounded.Radio,
                            onClick = { onPlay(station, radioStations) },
                            onToggleFavorite = { onToggleFavorite(station) }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kayıtlı Akışlar",
                        style = MaterialTheme.typography.titleMedium,
                        color = AutoAyazColors.TextSecondary
                    )
                    Button(onClick = { showAddPodcast = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text(" RSS Ekle")
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(podcastFeeds, key = { it.id }) { feed ->
                        FilterChip(
                            selected = false,
                            onClick = { onLoadPodcastFeed(feed) },
                            label = { Text(feed.title) }
                        )
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(podcastEpisodes, key = { it.id }) { ep ->
                        MediaRowCard(
                            entry = ep,
                            isFavorite = ep.id in favoriteIds,
                            leadingIcon = Icons.Rounded.Podcasts,
                            onClick = { onPlay(ep, podcastEpisodes) },
                            onToggleFavorite = { onToggleFavorite(ep) }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(audiobooks, key = { it.id }) { book ->
                        MediaRowCard(
                            entry = book,
                            isFavorite = book.id in favoriteIds,
                            leadingIcon = Icons.Rounded.MenuBook,
                            onClick = { onOpenAudiobook(book) },
                            onToggleFavorite = { onToggleFavorite(book) }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddPodcast) {
        var title by remember { mutableStateOf("") }
        var feedUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPodcast = false },
            containerColor = AutoAyazColors.Surface,
            title = { Text("Podcast RSS Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Podcast Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feedUrl,
                        onValueChange = { feedUrl = it },
                        label = { Text("RSS Feed URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (feedUrl.isNotBlank()) {
                        val feed = PodcastFeed(
                            id = UUID.randomUUID().toString(),
                            title = title.ifBlank { "Podcast" },
                            feedUrl = feedUrl.trim()
                        )
                        onAddPodcastFeed(feed)
                        onLoadPodcastFeed(feed)
                        showAddPodcast = false
                    }
                }) { Text("Ekle") }
            },
            dismissButton = {
                TextButton(onClick = { showAddPodcast = false }) { Text("İptal") }
            }
        )
    }
}
