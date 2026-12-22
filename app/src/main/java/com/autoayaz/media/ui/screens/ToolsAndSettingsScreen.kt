package com.autoayaz.media.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.autoayaz.media.data.model.AudioSettings
import com.autoayaz.media.data.model.NavRailSide
import com.autoayaz.media.data.model.TurkishCities
import com.autoayaz.media.ui.theme.AutoAyazColors

@Composable
fun ToolsAndSettingsScreen(
    selectedCity: String,
    navRailSide: NavRailSide,
    showWeather: Boolean,
    showPrayer: Boolean,
    autoResume: Boolean,
    audioSettings: AudioSettings,
    audioDelayMs: Int,
    mirrorActive: Boolean,
    remoteRunning: Boolean,
    remoteUrl: String?,
    onSelectCity: (String) -> Unit,
    onNavRailSideChange: (NavRailSide) -> Unit,
    onDashboardFlagsChange: (Boolean, Boolean, Boolean) -> Unit,
    onAudioSettingsChange: (AudioSettings) -> Unit,
    onAudioDelayChange: (Int) -> Unit,
    onToggleMirror: () -> Unit,
    onToggleRemote: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoAyazColors.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Araçlar & Ayarlar",
                style = MaterialTheme.typography.headlineSmall,
                color = AutoAyazColors.TextPrimary
            )
        }

        // Ekran Yansıtma & Telefon Kumandası
        item {
            SettingsCard(title = "Ekran Yansıtma & Uzaktan Kumanda") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ekran Yansıtma (MediaProjection)",
                            style = MaterialTheme.typography.titleMedium,
                            color = AutoAyazColors.TextPrimary
                        )
                        Text(
                            text = if (mirrorActive) "Oturum etkin" else "Android sistem onayı ile başlatılır",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AutoAyazColors.TextSecondary
                        )
                    }
                    if (mirrorActive) {
                        OutlinedButton(onClick = onToggleMirror) { Text("Durdur") }
                    } else {
                        Button(onClick = onToggleMirror) { Text("Başlat") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Telefon Kumanda Sunucusu",
                            style = MaterialTheme.typography.titleMedium,
                            color = AutoAyazColors.TextPrimary
                        )
                        Text(
                            text = remoteUrl ?: "Kapalı • Aynı ağdan tarayıcı kontrolü",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (remoteRunning) AutoAyazColors.LiveGreen else AutoAyazColors.TextSecondary
                        )
                    }
                    if (remoteRunning) {
                        OutlinedButton(onClick = onToggleRemote) { Text("Durdur") }
                    } else {
                        Button(onClick = onToggleRemote) { Text("Başlat") }
                    }
                }
            }
        }

        // Şehir Seçimi (Hava Durumu ve Namaz Vakitleri)
        item {
            SettingsCard(title = "Şehir (Hava Durumu & Diyanet Namaz Vakitleri)") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TurkishCities.all, key = { it.name }) { city ->
                        FilterChip(
                            selected = selectedCity == city.name,
                            onClick = { onSelectCity(city.name) },
                            label = { Text(city.name) }
                        )
                    }
                }
            }
        }

        // Panel & Arayüz Ayarları
        item {
            SettingsCard(title = "Kokpit Panel Ayarları") {
                ToggleRow(
                    label = "Panelde Hava Durumunu Göster",
                    checked = showWeather,
                    onCheckedChange = { onDashboardFlagsChange(it, showPrayer, autoResume) }
                )
                ToggleRow(
                    label = "Panelde Namaz Vakitlerini Göster",
                    checked = showPrayer,
                    onCheckedChange = { onDashboardFlagsChange(showWeather, it, autoResume) }
                )
                ToggleRow(
                    label = "Kaldığı Yerden Devam Et",
                    checked = autoResume,
                    onCheckedChange = { onDashboardFlagsChange(showWeather, showPrayer, it) }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Yatay Mod Menü Çubuğu Konumu",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AutoAyazColors.TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavRailSide.entries.forEach { side ->
                        FilterChip(
                            selected = navRailSide == side,
                            onClick = { onNavRailSideChange(side) },
                            label = { Text(side.labelTr) }
                        )
                    }
                }
            }
        }

        // Ses Motoru & Android Auto Gecikme Ayarları
        item {
            SettingsCard(title = "Ses Efektleri & Android Auto Senkron") {
                Text(
                    text = "Oynatma Hızı: ${"%.2f".format(audioSettings.playbackSpeed)}x",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AutoAyazColors.TextPrimary
                )
                Slider(
                    value = audioSettings.playbackSpeed,
                    onValueChange = { onAudioSettingsChange(audioSettings.copy(playbackSpeed = it)) },
                    valueRange = 0.5f..2.0f
                )

                Text(
                    text = "Bas Güçlendirme: %${audioSettings.bassBoostStrength / 10}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AutoAyazColors.TextPrimary
                )
                Slider(
                    value = audioSettings.bassBoostStrength.toFloat(),
                    onValueChange = {
                        onAudioSettingsChange(audioSettings.copy(bassBoostStrength = it.toInt()))
                    },
                    valueRange = 0f..1000f
                )

                Text(
                    text = "Sanallaştırıcı (Virtualizer): %${audioSettings.virtualizerStrength / 10}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AutoAyazColors.TextPrimary
                )
                Slider(
                    value = audioSettings.virtualizerStrength.toFloat(),
                    onValueChange = {
                        onAudioSettingsChange(audioSettings.copy(virtualizerStrength = it.toInt()))
                    },
                    valueRange = 0f..1000f
                )

                Text(
                    text = "Kablosuz AA Ses Gecikme Telafisi: $audioDelayMs ms",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AutoAyazColors.TextPrimary
                )
                Slider(
                    value = audioDelayMs.toFloat(),
                    onValueChange = { onAudioDelayChange(it.toInt()) },
                    valueRange = 0f..1200f
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, AutoAyazColors.SurfaceBorder, RoundedCornerShape(18.dp)),
        color = AutoAyazColors.Surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = AutoAyazColors.Primary
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = AutoAyazColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
