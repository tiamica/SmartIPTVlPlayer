package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelItemEntity
import com.example.data.local.MediaKind
import com.example.data.local.PlayerPreferences
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.ProviderType
import com.example.data.local.WatchHistoryEntity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.tv.tvFocusOutline
import com.example.ui.viewmodel.SyncUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    favorites: List<ChannelItemEntity>,
    history: List<WatchHistoryEntity>,
    onPlayFavorite: (ChannelItemEntity) -> Unit,
    onToggleFavorite: (ChannelItemEntity) -> Unit,
    onPlayHistory: (WatchHistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onPlayDirectUrl: (url: String, title: String, onError: (String) -> Unit) -> Unit
) {
    var quickUrl by remember { mutableStateOf("") }
    var quickError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("library_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_library),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Quick Direct Stream Launcher Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Quick Stream URL", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickUrl,
                            onValueChange = {
                                quickUrl = it
                                quickError = null
                            },
                            placeholder = { Text("https://…/stream.m3u8", maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedContainerColor = ObsidianSurface,
                                unfocusedContainerColor = ObsidianSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_stream_url_input")
                        )
                        Button(
                            onClick = {
                                onPlayDirectUrl(quickUrl, "") { err -> quickError = err }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("quick_stream_play_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.cd_play))
                        }
                    }
                    if (quickError != null) {
                        Text(
                            text = quickError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastCrimson
                        )
                    }
                }
            }
        }

        // Watch History Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.History, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Continue Watching & History",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text("Clear", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.empty_history_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(history.take(10), key = { it.itemCompositeId }) { entry ->
                val itemShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = itemShape,
                    color = ObsidianCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusOutline(shape = itemShape)
                        .clip(itemShape)
                        .clickable { onPlayHistory(entry) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (entry.logoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = entry.logoUrl,
                                        contentDescription = entry.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = when (entry.mediaKind) {
                                            MediaKind.MOVIE -> Icons.Filled.Movie
                                            MediaKind.SERIES -> Icons.Filled.Tv
                                            else -> Icons.Filled.LiveTv
                                        },
                                        contentDescription = null,
                                        tint = ElectricCyan
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.subtitle.ifBlank { entry.mediaKind },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ElectricCyan)
                        }
                        if (entry.durationMs > 0L && entry.positionMs > 0L) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val pct = (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBorder)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pct)
                                        .height(3.dp)
                                        .background(ElectricCyan)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Favorites Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Favorites (${favorites.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        if (favorites.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.empty_favorites_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(favorites, key = { it.compositeId }) { item ->
                val favShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = favShape,
                    color = ObsidianCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusOutline(shape = favShape)
                        .clip(favShape)
                        .clickable { onPlayFavorite(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = item.logoUrl,
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .padding(2.dp)
                                )
                            } else {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = ElectricCyan)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.mediaKind} • ${item.categoryName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(item) }) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = AmberGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProvidersAndSettingsScreen(
    providers: List<ProviderProfileEntity>,
    preferences: PlayerPreferences,
    syncState: SyncUiState,
    onAddProvider: () -> Unit,
    onSwitchProvider: (Long) -> Unit,
    onSyncProvider: (ProviderProfileEntity) -> Unit,
    onDeleteProvider: (Long) -> Unit,
    onLiveFormatChange: (String) -> Unit,
    onAutoFallbackChange: (Boolean) -> Unit,
    onHardwareDecoderChange: (Boolean) -> Unit,
    onDefaultUserAgentSave: (String) -> Unit
) {
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var userAgentDraft by remember(preferences.defaultUserAgent) {
        mutableStateOf(preferences.defaultUserAgent)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("providers_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_providers),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onAddProvider,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("add_provider_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_add_provider))
                }
            }
        }

        if (syncState is SyncUiState.Syncing) {
            item {
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianCard, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(syncState.message, style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                        LinearProgressIndicator(color = ElectricCyan, trackColor = ObsidianSurface, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.section_saved_providers),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (providers.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ObsidianCard, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No IPTV providers configured yet. Tap Add Provider to connect Xtream Codes or M3U credentials.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(providers, key = { it.id }) { provider ->
                ProviderCard(
                    provider = provider,
                    isSyncing = syncState is SyncUiState.Syncing,
                    onActivate = { onSwitchProvider(provider.id) },
                    onSync = { onSyncProvider(provider) },
                    onDelete = { pendingDeleteId = provider.id }
                )
            }
        }

        // Playback Preferences Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.section_playback_settings),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.setting_live_format),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("m3u8" to "HLS (.m3u8)", "ts" to "MPEG-TS (.ts)").forEach { (fmt, label) ->
                                FilterChip(
                                    selected = preferences.liveStreamFormat == fmt,
                                    onClick = { onLiveFormatChange(fmt) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                                        selectedLabelColor = ElectricCyan
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = ObsidianBorder)

                    SettingToggleRow(
                        title = stringResource(R.string.setting_auto_fallback),
                        subtitle = stringResource(R.string.setting_auto_fallback_desc),
                        checked = preferences.autoFallbackFormat,
                        onCheckedChange = onAutoFallbackChange
                    )

                    HorizontalDivider(color = ObsidianBorder)

                    SettingToggleRow(
                        title = stringResource(R.string.setting_hardware_decode),
                        subtitle = stringResource(R.string.setting_hardware_decode_desc),
                        checked = preferences.preferHardwareDecoder,
                        onCheckedChange = onHardwareDecoderChange
                    )

                    HorizontalDivider(color = ObsidianBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.setting_user_agent),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = userAgentDraft,
                                onValueChange = { userAgentDraft = it },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedContainerColor = ObsidianSurface,
                                    unfocusedContainerColor = ObsidianSurface
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onDefaultUserAgentSave(userAgentDraft) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = ObsidianSurface,
            title = { Text("Remove Provider?") },
            text = { Text("This removes the saved credentials and cached channels for this IPTV provider from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProvider(idToDelete)
                        pendingDeleteId = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = BroadcastCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProviderCard(
    provider: ProviderProfileEntity,
    isSyncing: Boolean,
    onActivate: () -> Unit,
    onSync: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = if (provider.isActive) ElectricCyan.copy(alpha = 0.7f) else ObsidianBorder
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        shape = cardShape,
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusOutline(shape = cardShape, unfocusedBorderColor = borderColor)
            .clip(cardShape)
            .clickable(onClick = onActivate)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ElectricCyan.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = provider.type,
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (provider.isActive) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Active provider",
                        tint = EmeraldOnline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = provider.serverUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelemetryPill("${provider.liveCount} Live")
                TelemetryPill("${provider.movieCount} Movies")
                TelemetryPill("${provider.seriesCount} Series")
            }

            if (provider.type == ProviderType.XTREAM) {
                val expLabel = if (provider.expDateEpochSec > 0L) {
                    "Exp: " + SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        .format(Date(provider.expDateEpochSec * 1000L))
                } else "Unlimited"
                val connLabel = if (provider.maxConnections > 0) {
                    "Connections: ${provider.activeConnections}/${provider.maxConnections}"
                } else ""
                Text(
                    text = listOf(
                        "Status: ${provider.accountStatus.ifBlank { "Active" }}",
                        expLabel,
                        connLabel
                    ).filter { it.isNotBlank() }.joinToString("  •  "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!provider.isActive) {
                    TextButton(onClick = onActivate) {
                        Text("Use Profile", color = ElectricCyan)
                    }
                }
                IconButton(
                    onClick = onSync,
                    enabled = !isSyncing
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = ElectricCyan
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_provider),
                        tint = BroadcastCrimson
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(text: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = ObsidianSurface) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = ElectricCyan,
                uncheckedTrackColor = ObsidianSurface
            )
        )
    }
}
