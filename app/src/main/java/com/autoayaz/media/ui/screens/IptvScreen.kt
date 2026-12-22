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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autoayaz.media.data.model.EpgProgram
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.PortalConfig
import com.autoayaz.media.data.model.PortalType
import com.autoayaz.media.data.parser.XmlTvParser
import com.autoayaz.media.ui.theme.AutoAyazColors
import java.util.UUID

@Composable
fun IptvScreen(
    portals: List<PortalConfig>,
    channels: List<MediaEntry>,
    epgPrograms: List<EpgProgram>,
    isLoading: Boolean,
    errorText: String?,
    favoriteIds: Set<String>,
    onSavePortal: (PortalConfig) -> Unit,
    onDeletePortal: (String) -> Unit,
    onLoadPortal: (PortalConfig) -> Unit,
    onPlay: (MediaEntry, List<MediaEntry>) -> Unit,
    onToggleFavorite: (MediaEntry) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("Tümü") }

    val groups = remember(channels) {
        listOf("Tümü") + channels.map { it.group }.distinct().sorted().take(20)
    }
    val filtered = remember(channels, searchQuery, selectedGroup) {
        channels.filter { entry ->
            val groupMatch = selectedGroup == "Tümü" || entry.group == selectedGroup
            val queryMatch = searchQuery.isBlank() || entry.title.contains(searchQuery, ignoreCase = true)
            groupMatch && queryMatch
        }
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
                text = "IPTV / Xtream / Stalker",
                style = MaterialTheme.typography.headlineSmall,
                color = AutoAyazColors.TextPrimary
            )
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(" Portal Ekle")
            }
        }

        if (portals.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(portals, key = { it.id }) { portal ->
                    FilterChip(
                        selected = false,
                        onClick = { onLoadPortal(portal) },
                        label = { Text("${portal.name} (${portal.type.labelTr})") },
                        trailingIcon = {
                            IconButton(onClick = { onDeletePortal(portal.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Sil")
                            }
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Kanal veya film ara...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (groups.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(groups) { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { selectedGroup = group },
                        label = { Text(group) }
                    )
                }
            }
        }

        if (isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = AutoAyazColors.Primary)
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                color = AutoAyazColors.Danger,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (portals.isEmpty() && channels.isEmpty()) {
                item {
                    Text(
                        text = "Kendi yasal M3U listenizi, Xtream Codes hesabınızı veya Stalker Portal bağlantınızı ekleyin. AUTO-AYAZ herhangi bir yayın barındırmaz.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AutoAyazColors.TextSecondary,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                }
            }
            items(filtered.take(200), key = { it.id }) { entry ->
                val epgNow = XmlTvParser.currentProgramFor(epgPrograms, entry.epgChannelId)?.title
                MediaRowCard(
                    entry = entry,
                    isFavorite = entry.id in favoriteIds,
                    leadingIcon = Icons.Rounded.LiveTv,
                    extraTag = epgNow,
                    onClick = { onPlay(entry, filtered) },
                    onToggleFavorite = { onToggleFavorite(entry) }
                )
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog) {
        AddPortalDialog(
            onDismiss = { showAddDialog = false },
            onSave = { portal ->
                showAddDialog = false
                onSavePortal(portal)
                onLoadPortal(portal)
            }
        )
    }
}

@Composable
private fun AddPortalDialog(
    onDismiss: () -> Unit,
    onSave: (PortalConfig) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(PortalType.M3U_URL) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AutoAyazColors.Surface,
        title = { Text("IPTV Kaynağı Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PortalType.entries) { candidate ->
                        FilterChip(
                            selected = type == candidate,
                            onClick = { type = candidate },
                            label = { Text(candidate.labelTr) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Kaynak Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(if (type == PortalType.M3U_URL) "M3U URL" else "Sunucu Adresi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (type == PortalType.XTREAM) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Kullanıcı Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Şifre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (type == PortalType.STALKER) {
                    OutlinedTextField(
                        value = mac,
                        onValueChange = { mac = it },
                        label = { Text("MAC Adresi (00:1A:79:...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = { Text("XMLTV EPG URL (İsteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        onSave(
                            PortalConfig(
                                id = UUID.randomUUID().toString(),
                                name = name.ifBlank { type.labelTr },
                                type = type,
                                url = url.trim(),
                                username = username.trim(),
                                password = password.trim(),
                                macAddress = mac.trim(),
                                epgUrl = epgUrl.trim()
                            )
                        )
                    }
                }
            ) { Text("Kaydet & Yükle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
