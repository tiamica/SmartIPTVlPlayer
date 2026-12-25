package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.SyncUiState

@Composable
fun PortalLoginScreen(
    syncState: SyncUiState,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onConnectXtream: (profileName: String, serverUrl: String, username: String, password: String, userAgent: String) -> Unit,
    onConnectM3u: (profileName: String, playlistUrl: String, epgUrl: String, username: String, password: String, userAgent: String) -> Unit,
    onPlayDirectStream: (url: String, title: String, userAgent: String, onError: (String) -> Unit) -> Unit
) {
    var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Xtream, 1 = M3U, 2 = Direct
    var profileName by rememberSaveable { mutableStateOf("") }
    var serverUrl by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var m3uUrl by rememberSaveable { mutableStateOf("") }
    var epgUrl by rememberSaveable { mutableStateOf("") }
    var directStreamUrl by rememberSaveable { mutableStateOf("") }
    var directStreamTitle by rememberSaveable { mutableStateOf("") }
    var customUserAgent by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isSyncing = syncState is SyncUiState.Syncing
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_portal_hero_1798219715145)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cinematic Hero Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_portal_hero_1798219715145,
                    contentDescription = stringResource(R.string.cd_portal_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianVoid.copy(alpha = 0.35f),
                                    ObsidianVoid.copy(alpha = 0.65f),
                                    ObsidianVoid
                                )
                            )
                        )
                )
                if (canNavigateBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(8.dp)
                            .align(Alignment.TopStart)
                            .testTag("portal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ElectricCyan.copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LiveTv,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.portal_welcome_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.portal_welcome_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Responsive Form Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val modes = listOf(
                    stringResource(R.string.tab_xtream_codes),
                    stringResource(R.string.tab_m3u_playlist),
                    stringResource(R.string.tab_direct_stream)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedMode == idx,
                            onClick = {
                                selectedMode = idx
                                localError = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = ElectricCyan.copy(alpha = 0.16f),
                                activeContentColor = ElectricCyan,
                                activeBorderColor = ElectricCyan.copy(alpha = 0.6f),
                                inactiveContainerColor = ObsidianSurface,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                inactiveBorderColor = ObsidianBorder
                            ),
                            modifier = Modifier.testTag("portal_mode_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Credentials Panel
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (selectedMode) {
                            0 -> {
                                // Xtream Codes Credentials
                                PortalTextField(
                                    value = profileName,
                                    onValueChange = { profileName = it },
                                    label = stringResource(R.string.label_profile_name),
                                    placeholder = stringResource(R.string.placeholder_profile_name),
                                    leadingIcon = { Icon(Icons.Filled.LiveTv, contentDescription = null) },
                                    modifier = Modifier.testTag("xtream_profile_name_input")
                                )
                                PortalTextField(
                                    value = serverUrl,
                                    onValueChange = {
                                        serverUrl = it
                                        localError = null
                                    },
                                    label = stringResource(R.string.label_server_url),
                                    placeholder = stringResource(R.string.placeholder_server_url),
                                    leadingIcon = { Icon(Icons.Filled.CloudQueue, contentDescription = null) },
                                    keyboardType = KeyboardType.Uri,
                                    modifier = Modifier.testTag("xtream_server_url_input")
                                )
                                PortalTextField(
                                    value = username,
                                    onValueChange = {
                                        username = it
                                        localError = null
                                    },
                                    label = stringResource(R.string.label_username),
                                    placeholder = "Enter provider username",
                                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                    modifier = Modifier.testTag("xtream_username_input")
                                )
                                PortalTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        localError = null
                                    },
                                    label = stringResource(R.string.label_password),
                                    placeholder = "Enter provider password",
                                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                imageVector = if (passwordVisible) {
                                                    Icons.Filled.VisibilityOff
                                                } else {
                                                    Icons.Filled.Visibility
                                                },
                                                contentDescription = stringResource(R.string.cd_toggle_password)
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    modifier = Modifier.testTag("xtream_password_input")
                                )
                            }

                            1 -> {
                                // M3U Playlist URL + Optional XMLTV EPG + Optional HTTP Basic Auth
                                PortalTextField(
                                    value = profileName,
                                    onValueChange = { profileName = it },
                                    label = stringResource(R.string.label_profile_name),
                                    placeholder = stringResource(R.string.placeholder_profile_name),
                                    leadingIcon = { Icon(Icons.Filled.PlaylistPlay, contentDescription = null) },
                                    modifier = Modifier.testTag("m3u_profile_name_input")
                                )
                                PortalTextField(
                                    value = m3uUrl,
                                    onValueChange = {
                                        m3uUrl = it
                                        localError = null
                                    },
                                    label = stringResource(R.string.label_m3u_url),
                                    placeholder = stringResource(R.string.placeholder_m3u_url),
                                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                    keyboardType = KeyboardType.Uri,
                                    modifier = Modifier.testTag("m3u_url_input")
                                )
                                PortalTextField(
                                    value = epgUrl,
                                    onValueChange = { epgUrl = it },
                                    label = stringResource(R.string.label_epg_url),
                                    placeholder = stringResource(R.string.placeholder_epg_url),
                                    leadingIcon = { Icon(Icons.Filled.CloudQueue, contentDescription = null) },
                                    keyboardType = KeyboardType.Uri,
                                    modifier = Modifier.testTag("m3u_epg_url_input")
                                )
                            }

                            else -> {
                                // Direct Stream URL Quick-Play
                                PortalTextField(
                                    value = directStreamUrl,
                                    onValueChange = {
                                        directStreamUrl = it
                                        localError = null
                                    },
                                    label = stringResource(R.string.label_stream_url),
                                    placeholder = stringResource(R.string.placeholder_stream_url),
                                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                    keyboardType = KeyboardType.Uri,
                                    modifier = Modifier.testTag("direct_stream_url_input")
                                )
                                PortalTextField(
                                    value = directStreamTitle,
                                    onValueChange = { directStreamTitle = it },
                                    label = stringResource(R.string.label_stream_title),
                                    placeholder = "e.g. News HD Live",
                                    leadingIcon = { Icon(Icons.Filled.LiveTv, contentDescription = null) },
                                    imeAction = ImeAction.Done,
                                    modifier = Modifier.testTag("direct_stream_title_input")
                                )
                            }
                        }

                        // Optional Advanced Headers / Basic Auth
                        TextButton(
                            onClick = { showAdvanced = !showAdvanced },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Icon(
                                imageVector = if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Advanced Headers & Auth",
                                color = ElectricCyan
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (selectedMode == 1) {
                                    PortalTextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        label = "HTTP Basic Username (Optional)",
                                        placeholder = "Optional",
                                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) }
                                    )
                                    PortalTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = "HTTP Basic Password (Optional)",
                                        placeholder = "Optional",
                                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardType = KeyboardType.Password
                                    )
                                }
                                PortalTextField(
                                    value = customUserAgent,
                                    onValueChange = { customUserAgent = it },
                                    label = stringResource(R.string.label_user_agent),
                                    placeholder = "Leave blank for default IPTV User-Agent",
                                    imeAction = ImeAction.Done
                                )
                            }
                        }

                        // Sync Status or Validation Error
                        val displayedError = localError ?: (syncState as? SyncUiState.Error)?.message
                        if (displayedError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BroadcastCrimson.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BroadcastCrimson.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            ) {
                                Text(
                                    text = displayedError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (syncState is SyncUiState.Syncing) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElectricCyan.copy(alpha = 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = ElectricCyan,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = syncState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ElectricCyan
                                    )
                                }
                            }
                        }

                        // Primary Action Button
                        Button(
                            onClick = {
                                localError = null
                                when (selectedMode) {
                                    0 -> onConnectXtream(profileName, serverUrl, username, password, customUserAgent)
                                    1 -> onConnectM3u(profileName, m3uUrl, epgUrl, username, password, customUserAgent)
                                    else -> onPlayDirectStream(directStreamUrl, directStreamTitle, customUserAgent) { err ->
                                        localError = err
                                    }
                                }
                            },
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianVoid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("portal_submit_button")
                        ) {
                            Icon(
                                imageVector = if (selectedMode == 2) Icons.Filled.PlayArrow else Icons.Filled.CloudQueue,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedMode == 2) {
                                    stringResource(R.string.action_play_direct)
                                } else {
                                    stringResource(R.string.action_connect_sync)
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                // Protocol Support Footer
                Text(
                    text = "Credentials are stored strictly on-device. Supports Xtream Codes v2 API, M3U/M3U8, XMLTV EPG, HLS, MPEG-DASH, and MPEG-TS streams.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PortalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = ObsidianBorder,
            focusedLabelColor = ElectricCyan,
            cursorColor = ElectricCyan,
            focusedContainerColor = ObsidianSurface,
            unfocusedContainerColor = ObsidianSurface
        ),
        modifier = modifier.fillMaxWidth()
    )
}
