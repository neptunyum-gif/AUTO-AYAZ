package com.autoayaz.media.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.PrayerTimes
import com.autoayaz.media.data.model.WeatherInfo
import com.autoayaz.media.data.repository.LifestyleRepository
import com.autoayaz.media.ui.AyazDestination
import com.autoayaz.media.ui.theme.AutoAyazColors

@Composable
fun DashboardScreen(
    cityName: String,
    weather: WeatherInfo?,
    prayerTimes: PrayerTimes?,
    showWeather: Boolean,
    showPrayer: Boolean,
    favorites: List<MediaEntry>,
    recents: List<MediaEntry>,
    mirrorActive: Boolean,
    remoteUrl: String?,
    onNavigate: (AyazDestination) -> Unit,
    onPlayEntry: (MediaEntry, List<MediaEntry>) -> Unit,
    onRefreshLifestyle: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoAyazColors.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AUTO-AYAZ",
                        style = MaterialTheme.typography.displaySmall,
                        color = AutoAyazColors.Primary
                    )
                    Text(
                        text = "$cityName • Akıllı Araç Multimedya Merkezi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AutoAyazColors.TextSecondary
                    )
                }
                IconButton(
                    onClick = onRefreshLifestyle,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(AutoAyazColors.SurfaceElevated)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Yenile",
                        tint = AutoAyazColors.Primary
                    )
                }
            }
        }

        if (showWeather || showPrayer) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showWeather) {
                        WeatherSmartCard(
                            cityName = cityName,
                            weather = weather,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (showPrayer) {
                        PrayerSmartCard(
                            cityName = cityName,
                            prayerTimes = prayerTimes,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (showPrayer && prayerTimes != null) {
            item {
                PrayerStripCard(prayerTimes = prayerTimes)
            }
        }

        item {
            Text(
                text = "Hızlı Erişim",
                style = MaterialTheme.typography.titleLarge,
                color = AutoAyazColors.TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        title = "Yerel Medya",
                        subtitle = "Müzik & Video",
                        icon = Icons.Rounded.Folder,
                        accent = AutoAyazColors.Primary,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AyazDestination.LOCAL) }

                    QuickTile(
                        title = "IPTV / Portal",
                        subtitle = "M3U • Xtream • STB",
                        icon = Icons.Rounded.LiveTv,
                        accent = AutoAyazColors.LiveGreen,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AyazDestination.IPTV) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        title = "Radyo & Kitap",
                        subtitle = "TR Radyo • Podcast",
                        icon = Icons.Rounded.Radio,
                        accent = AutoAyazColors.Secondary,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AyazDestination.RADIO) }

                    QuickTile(
                        title = "YouTube & Web",
                        subtitle = "Video & Tarayıcı",
                        icon = Icons.Rounded.Public,
                        accent = Color(0xFFF43F5E),
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AyazDestination.WEB) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        title = if (mirrorActive) "Yansıtma Açık" else "Ekran Yansıtma",
                        subtitle = if (mirrorActive) "Oturum etkin" else "MediaProjection",
                        icon = Icons.Rounded.Cast,
                        accent = if (mirrorActive) AutoAyazColors.LiveGreen else Color(0xFFA78BFA),
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AyazDestination.SETTINGS) }

                    QuickTile(
                        title = "Telefon Kumanda",
                        subtitle = remoteUrl ?: "Kapalı • Ayarlar",
                        icon = Icons.Rounded.Podcasts,
                        accent = Color(0xFF2DD4BF),
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AyazDestination.SETTINGS) }
                }
            }
        }

        if (favorites.isNotEmpty()) {
            item {
                MediaHorizontalSection(
                    title = "Favoriler",
                    icon = Icons.Rounded.Favorite,
                    items = favorites,
                    onPlay = { entry -> onPlayEntry(entry, favorites) }
                )
            }
        }

        if (recents.isNotEmpty()) {
            item {
                MediaHorizontalSection(
                    title = "Kaldığın Yerden Devam Et",
                    icon = Icons.Rounded.PlayArrow,
                    items = recents,
                    onPlay = { entry -> onPlayEntry(entry, recents) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun WeatherSmartCard(
    cityName: String,
    weather: WeatherInfo?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0C4A6E), Color(0xFF111827))
                )
            )
            .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = AutoAyazColors.Primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = weather?.cityName ?: cityName,
                    style = MaterialTheme.typography.titleMedium,
                    color = AutoAyazColors.TextPrimary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = weather?.let { "${it.temperatureC.toInt()}°C" } ?: "--°C",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = weather?.descriptionTr ?: "Güncelleniyor...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFBAE6FD)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = weather?.let {
                    "Nem %${it.humidityPercent} • Rüzgar ${it.windSpeedKmh.toInt()} km/sa"
                } ?: "Open-Meteo verisi",
                style = MaterialTheme.typography.labelSmall,
                color = AutoAyazColors.TextSecondary
            )
        }
    }
}

@Composable
private fun PrayerSmartCard(
    cityName: String,
    prayerTimes: PrayerTimes?,
    modifier: Modifier = Modifier
) {
    val next = prayerTimes?.let { LifestyleRepository.calculateNextPrayer(it) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF452C00), Color(0xFF111827))
                )
            )
            .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = AutoAyazColors.Secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Sonraki Vakit",
                    style = MaterialTheme.typography.titleMedium,
                    color = AutoAyazColors.TextPrimary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = next?.name ?: "-",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = next?.let { "${it.timeText} • ${it.formattedRemaining()}" } ?: "Yükleniyor...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFDE68A)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$cityName • Diyanet",
                style = MaterialTheme.typography.labelSmall,
                color = AutoAyazColors.TextSecondary
            )
        }
    }
}

@Composable
private fun PrayerStripCard(prayerTimes: PrayerTimes) {
    val next = LifestyleRepository.calculateNextPrayer(prayerTimes)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(16.dp)),
        color = AutoAyazColors.Surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            prayerTimes.orderedEntries().forEach { (name, time) ->
                val isNext = name == next.name
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isNext) AutoAyazColors.Secondary else AutoAyazColors.TextSecondary,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isNext) AutoAyazColors.Secondary else AutoAyazColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = AutoAyazColors.Surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AutoAyazColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AutoAyazColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MediaHorizontalSection(
    title: String,
    icon: ImageVector,
    items: List<MediaEntry>,
    onPlay: (MediaEntry) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AutoAyazColors.Primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = AutoAyazColors.TextPrimary
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items.take(15), key = { it.id }) { entry ->
                Surface(
                    modifier = Modifier
                        .width(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(16.dp))
                        .clickable { onPlay(entry) },
                    color = AutoAyazColors.Surface
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = entry.sourceType.labelTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = AutoAyazColors.Primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = AutoAyazColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AutoAyazColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
