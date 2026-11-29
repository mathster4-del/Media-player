package com.universal.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.universal.player.data.MediaItemEntry
import com.universal.player.data.MountedFolderEntry
import com.universal.player.data.RemovableVolumeInfo
import com.universal.player.data.UsbDeviceInfo
import com.universal.player.data.formatDuration
import com.universal.player.data.formatFileSize
import com.universal.player.ui.PlayerIcons
import com.universal.player.ui.rememberIsTvDevice
import com.universal.player.ui.tvFocusableSurface

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onSelectTab: (HomeTab) -> Unit,
    onSelectFilter: (LibraryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRequestStoragePermission: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onRequestUsbDevicePermission: (Int) -> Unit,
    onMountUsbOrFolder: (volumeId: String?) -> Unit,
    onRemoveMountedFolder: (String) -> Unit,
    onPickFile: () -> Unit,
    onOpenMedia: (MediaItemEntry) -> Unit,
    onOpenStreamUrl: (url: String, title: String?) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onRefresh: () -> Unit,
    onDismissStatus: () -> Unit
) {
    var showStreamDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onDismissStatus()
        }
    }

    if (showStreamDialog) {
        OpenStreamDialog(
            onDismiss = { showStreamDialog = false },
            onPlayStream = { url, title ->
                showStreamDialog = false
                onOpenStreamUrl(url, title)
            }
        )
    }

    if (showAboutDialog) {
        AboutCreditsDialog(onDismiss = { showAboutDialog = false })
    }

    val isTv = rememberIsTvDevice()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF10131C),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .then(
                if (isTv) Modifier.padding(horizontal = 24.dp, vertical = 14.dp) else Modifier
            )
    ) {
        val useNavRail = isTv || maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                OmniPlayNavigationRail(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = onSelectTab
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        OmniPlayBottomBar(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = onSelectTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isTv) 1280.dp else 840.dp)
                    ) {
                        StudioTopHeader(
                            isTv = isTv,
                            searchExpanded = searchExpanded,
                            searchQuery = uiState.searchQuery,
                            onToggleSearch = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) onSearchQueryChange("")
                            },
                            onSearchQueryChange = onSearchQueryChange,
                            onRefresh = onRefresh,
                            onShowAbout = { showAboutDialog = true }
                        )

                        when (uiState.selectedTab) {
                            HomeTab.LIBRARY -> LibraryTabContent(
                                uiState = uiState,
                                onSelectFilter = onSelectFilter,
                                onRequestStoragePermission = onRequestStoragePermission,
                                onRequestUsbPermission = onRequestUsbPermission,
                                onPickFile = onPickFile,
                                onOpenStreamDialog = { showStreamDialog = true },
                                onMountUsbFolder = { onMountUsbOrFolder(null) },
                                onOpenMedia = onOpenMedia,
                                onRemoveRecent = onRemoveRecent,
                                onClearRecents = onClearRecents,
                                onShowAbout = { showAboutDialog = true }
                            )

                            HomeTab.USB_FOLDERS -> UsbFoldersTabContent(
                                uiState = uiState,
                                onRequestStoragePermission = onRequestStoragePermission,
                                onRequestUsbPermission = onRequestUsbPermission,
                                onRequestUsbDevicePermission = onRequestUsbDevicePermission,
                                onMountUsbOrFolder = onMountUsbOrFolder,
                                onRemoveMountedFolder = onRemoveMountedFolder,
                                onOpenMedia = onOpenMedia
                            )

                            HomeTab.STREAMS -> StreamsTabContent(
                                recentStreams = uiState.recentItems.filter { it.isStream },
                                onOpenStreamUrl = onOpenStreamUrl,
                                onOpenMedia = onOpenMedia,
                                onRemoveRecent = onRemoveRecent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTopHeader(
    isTv: Boolean,
    searchExpanded: Boolean,
    searchQuery: String,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onShowAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = PlayerIcons.Play,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (isTv) {
                        FormatBadge(text = "TV", isAudio = true)
                    }
                }
                Text(
                    text = stringResource(R.string.maker_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier.testTag("toggle_search_button")
            ) {
                Icon(
                    imageVector = if (searchExpanded) PlayerIcons.Close else PlayerIcons.Search,
                    contentDescription = "Search media",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_library_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onShowAbout,
                modifier = Modifier.testTag("about_credits_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.Info,
                    contentDescription = stringResource(R.string.action_about),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }

        AnimatedVisibility(visible = searchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Filter videos, audio, MKV, FLAC...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("search_media_input")
            )
        }
    }
}

@Composable
private fun LibraryTabContent(
    uiState: HomeUiState,
    onSelectFilter: (LibraryFilter) -> Unit,
    onRequestStoragePermission: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onPickFile: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onMountUsbFolder: () -> Unit,
    onOpenMedia: (MediaItemEntry) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onShowAbout: () -> Unit
) {
    val query = uiState.searchQuery.trim()
    val combinedLibrary = remember(
        uiState.videos,
        uiState.audioTracks,
        uiState.libraryFilter,
        query
    ) {
        val base = when (uiState.libraryFilter) {
            LibraryFilter.ALL -> uiState.videos + uiState.audioTracks
            LibraryFilter.VIDEOS -> uiState.videos
            LibraryFilter.AUDIO -> uiState.audioTracks
        }
        if (query.isEmpty()) base else base.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.folderName.contains(query, ignoreCase = true) ||
                it.formatBadge.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Storage & USB Permission Access Banner
        item(key = "permissions_card") {
            PermissionsStatusCard(
                storageGranted = uiState.storagePermissionGranted,
                usbCount = uiState.usbDevices.size,
                usbGrantedCount = uiState.usbDevices.count { it.hasPermission },
                onRequestStorage = onRequestStoragePermission,
                onRequestUsb = onRequestUsbPermission
            )
        }

        // Primary Quick Actions Strip
        item(key = "quick_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(
                    title = stringResource(R.string.action_open_file),
                    subtitle = "Any format",
                    icon = PlayerIcons.Folder,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onPickFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_file_button")
                )
                QuickActionTile(
                    title = "Stream URL",
                    subtitle = "HLS • DASH • RTSP",
                    icon = PlayerIcons.Stream,
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenStreamDialog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_stream_button")
                )
                QuickActionTile(
                    title = "USB Drive",
                    subtitle = "OTG / SAF",
                    icon = PlayerIcons.Usb,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onClick = onMountUsbFolder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mount_usb_quick_button")
                )
            }
        }

        // Continue Watching / Recent Files
        if (uiState.recentItems.isNotEmpty()) {
            item(key = "recent_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.section_recent),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onClearRecents,
                        modifier = Modifier.testTag("clear_recents_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_clear_recent),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "recent_carousel") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.recentItems, key = { "recent_${it.uri}" }) { item ->
                        RecentMediaCard(
                            item = item,
                            onClick = { onOpenMedia(item) },
                            onRemove = { onRemoveRecent(item.uri) }
                        )
                    }
                }
            }
        }

        // Local Library Filter Chips
        item(key = "library_filters") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LibraryFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        LibraryFilter.ALL -> uiState.videos.size + uiState.audioTracks.size
                        LibraryFilter.VIDEOS -> uiState.videos.size
                        LibraryFilter.AUDIO -> uiState.audioTracks.size
                    }
                    FilterChip(
                        selected = uiState.libraryFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text("${filter.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (uiState.isScanning) {
            item(key = "scanning_indicator") {
                LinearProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        if (combinedLibrary.isEmpty()) {
            item(key = "empty_library") {
                EmptyLibraryCard(
                    storageGranted = uiState.storagePermissionGranted,
                    onRequestStorage = onRequestStoragePermission,
                    onPickFile = onPickFile
                )
            }
        } else {
            items(combinedLibrary, key = { "lib_${it.uri}" }) { item ->
                MediaRowCard(
                    item = item,
                    onClick = { onOpenMedia(item) }
                )
            }
        }

        // Subtle Maker Credit Footer
        item(key = "maker_footer") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onShowAbout)
                    .padding(vertical = 16.dp)
                    .testTag("maker_credit_footer")
            ) {
                Text(
                    text = "OmniPlay • Crafted by ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.maker_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PermissionsStatusCard(
    storageGranted: Boolean,
    usbCount: Int,
    usbGrantedCount: Int,
    onRequestStorage: () -> Unit,
    onRequestUsb: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (storageGranted) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                },
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = PlayerIcons.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.permission_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!storageGranted) {
                Text(
                    text = stringResource(R.string.permission_banner_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatusPill(
                    label = if (storageGranted) "Storage: Granted" else "Storage: Tap to Allow",
                    isActive = storageGranted,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = when {
                        usbCount == 0 -> "USB OTG: Ready"
                        usbGrantedCount == usbCount -> "USB: $usbCount Granted"
                        else -> "USB: $usbCount Pending"
                    },
                    isActive = usbCount > 0 && usbGrantedCount == usbCount,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!storageGranted) {
                    Button(
                        onClick = onRequestStorage,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grant_storage_permission_button")
                    ) {
                        Text(stringResource(R.string.action_grant_storage), maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onRequestUsb,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("request_usb_permission_button")
                ) {
                    Icon(
                        imageVector = PlayerIcons.Usb,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (usbCount > 0) "Allow USB" else "USB & OTG Access",
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isActive) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.tvFocusableSurface(
            shape = RoundedCornerShape(18.dp),
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            onClick = onClick
        )
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentMediaCard(
    item: MediaItemEntry,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(216.dp)
            .tvFocusableSurface(
                shape = RoundedCornerShape(18.dp),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                onClick = onClick
            )
            .testTag("recent_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.linearGradient(
                            if (item.isAudio) {
                                listOf(Color(0xFF0C2D3A), Color(0xFF172033))
                            } else {
                                listOf(Color(0xFF2B1E0B), Color(0xFF171A26))
                            }
                        )
                    )
                    .padding(12.dp)
            ) {
                FormatBadge(
                    text = item.formatBadge,
                    isAudio = item.isAudio || item.isStream,
                    modifier = Modifier.align(Alignment.TopStart)
                )

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = PlayerIcons.Close,
                        contentDescription = "Remove from recent",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = PlayerIcons.Play,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (item.lastPositionMs > 0L) {
                    Text(
                        text = formatDuration(item.lastPositionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (item.progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.folderName.ifBlank { if (item.isStream) "Network Stream" else "Local Media" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MediaRowCard(
    item: MediaItemEntry,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableSurface(
                shape = RoundedCornerShape(16.dp),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                focusedScale = 1.015f,
                onClick = onClick
            )
            .testTag("media_item_row")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (item.isAudio) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
            ) {
                Icon(
                    imageVector = if (item.isAudio) PlayerIcons.MusicNote else PlayerIcons.Film,
                    contentDescription = null,
                    tint = if (item.isAudio) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormatBadge(text = item.formatBadge, isAudio = item.isAudio)
                    val meta = buildList {
                        if (item.durationMs > 0L) add(formatDuration(item.durationMs))
                        val size = formatFileSize(item.sizeBytes)
                        if (size.isNotEmpty()) add(size)
                        if (item.folderName.isNotBlank()) add(item.folderName)
                    }.joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatBadge(
    text: String,
    isAudio: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isAudio) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    }
    val fg = if (isAudio) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    storageGranted: Boolean,
    onRequestStorage: () -> Unit,
    onPickFile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = PlayerIcons.Film,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = if (storageGranted) "No Local Media Found" else "Unlock Your Media Library",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (storageGranted) {
                    "Pick any video or audio file from internal storage, SD card, or USB OTG drive."
                } else {
                    "Allow Storage access to index local videos & audio automatically, or pick any file directly."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!storageGranted) {
                    Button(onClick = onRequestStorage) {
                        Text(stringResource(R.string.action_grant_storage))
                    }
                }
                OutlinedButton(onClick = onPickFile) {
                    Text(stringResource(R.string.action_open_file))
                }
            }
        }
    }
}

@Composable
private fun UsbFoldersTabContent(
    uiState: HomeUiState,
    onRequestStoragePermission: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onRequestUsbDevicePermission: (Int) -> Unit,
    onMountUsbOrFolder: (volumeId: String?) -> Unit,
    onRemoveMountedFolder: (String) -> Unit,
    onOpenMedia: (MediaItemEntry) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "usb_header_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = PlayerIcons.Usb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "USB OTG & External Storage",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Grant USB hardware permission or mount external drives & SD folders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onRequestUsbPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("usb_tab_request_usb_button")
                        ) {
                            Text("Request USB Permission", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onMountUsbOrFolder(null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("usb_tab_mount_folder_button")
                        ) {
                            Text("Mount Folder", maxLines = 1)
                        }
                    }

                    if (!uiState.storagePermissionGranted) {
                        OutlinedButton(
                            onClick = onRequestStoragePermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.action_grant_storage))
                        }
                    }
                }
            }
        }

        // Attached USB Hardware Devices
        item(key = "usb_devices_title") {
            Text(
                text = stringResource(R.string.section_usb_devices),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (uiState.usbDevices.isEmpty()) {
            item(key = "no_usb_devices") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No USB OTG devices detected right now. Plug in a flash drive or external SSD, and OmniPlay will automatically prompt for USB permission.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.usbDevices, key = { "usb_${it.deviceId}" }) { dev ->
                UsbDeviceRow(
                    device = dev,
                    onRequestPermission = { onRequestUsbDevicePermission(dev.deviceId) }
                )
            }
        }

        // Removable Volumes (USB / SD Card)
        if (uiState.removableVolumes.isNotEmpty()) {
            item(key = "removable_volumes_title") {
                Text(
                    text = "Removable Storage Volumes",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(uiState.removableVolumes, key = { "vol_${it.id}" }) { volume ->
                RemovableVolumeRow(
                    volume = volume,
                    onMount = { onMountUsbOrFolder(volume.id) }
                )
            }
        }

        // Mounted SAF / USB Folders
        item(key = "mounted_folders_title") {
            Text(
                text = stringResource(R.string.section_mounted_folders),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (uiState.mountedFolders.isEmpty()) {
            item(key = "no_mounted_folders") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No folders mounted yet. Tap 'Mount Folder' to grant persistent access to a USB drive or SD card directory.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            uiState.mountedFolders.forEach { folder ->
                item(key = "folder_hdr_${folder.treeUri}") {
                    MountedFolderHeader(
                        folder = folder,
                        onRemove = { onRemoveMountedFolder(folder.treeUri) }
                    )
                }
                items(folder.mediaItems, key = { "folder_item_${folder.treeUri}_${it.uri}" }) { item ->
                    MediaRowCard(item = item, onClick = { onOpenMedia(item) })
                }
            }
        }
    }
}

@Composable
private fun UsbDeviceRow(
    device: UsbDeviceInfo,
    onRequestPermission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(
                imageVector = PlayerIcons.Usb,
                contentDescription = null,
                tint = if (device.hasPermission) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        if (device.isMassStorage) append("Mass Storage • ")
                        append("VID:%04X PID:%04X".format(device.vendorId, device.productId))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (device.hasPermission) {
                FormatBadge(text = "GRANTED", isAudio = true)
            } else {
                Button(
                    onClick = onRequestPermission,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Allow")
                }
            }
        }
    }
}

@Composable
private fun RemovableVolumeRow(
    volume: RemovableVolumeInfo,
    onMount: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(
                imageVector = PlayerIcons.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = volume.description,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "State: ${volume.state}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onMount) {
                Text("Mount")
            }
        }
    }
}

@Composable
private fun MountedFolderHeader(
    folder: MountedFolderEntry,
    onRemove: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Icon(
            imageVector = PlayerIcons.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${folder.displayName} (${folder.mediaItems.size} media)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onRemove) {
            Text("Unmount", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StreamsTabContent(
    recentStreams: List<MediaItemEntry>,
    onOpenStreamUrl: (url: String, title: String?) -> Unit,
    onOpenMedia: (MediaItemEntry) -> Unit,
    onRemoveRecent: (String) -> Unit
) {
    var streamUrl by remember { mutableStateOf("") }
    var streamTitle by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "stream_composer") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = PlayerIcons.Stream,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Direct Network Stream",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HTTP/S", "HLS .m3u8", "DASH .mpd", "RTSP").forEach { proto ->
                            FormatBadge(text = proto, isAudio = true)
                        }
                    }

                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = {
                            streamUrl = it
                            errorText = null
                        },
                        label = { Text("Stream URL") },
                        placeholder = { Text("https://... or rtsp://...") },
                        singleLine = true,
                        isError = errorText != null,
                        supportingText = errorText?.let { err -> { Text(err) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("streams_tab_url_input")
                    )

                    OutlinedTextField(
                        value = streamTitle,
                        onValueChange = { streamTitle = it },
                        label = { Text("Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val trimmed = streamUrl.trim()
                            val valid = trimmed.startsWith("http://", ignoreCase = true) ||
                                trimmed.startsWith("https://", ignoreCase = true) ||
                                trimmed.startsWith("rtsp://", ignoreCase = true) ||
                                trimmed.startsWith("rtsps://", ignoreCase = true)
                            if (!valid || trimmed.length < 10) {
                                errorText = "Enter a valid http://, https://, or rtsp:// URL."
                            } else {
                                onOpenStreamUrl(trimmed, streamTitle.trim().ifBlank { null })
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("streams_tab_play_button")
                    ) {
                        Icon(
                            imageVector = PlayerIcons.Play,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_play_stream))
                    }
                }
            }
        }

        if (recentStreams.isNotEmpty()) {
            item(key = "saved_streams_hdr") {
                Text(
                    text = "Recent Network Streams",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(recentStreams, key = { "stream_${it.uri}" }) { stream ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableSurface(
                            shape = RoundedCornerShape(16.dp),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedScale = 1.015f,
                            onClick = { onOpenMedia(stream) }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        FormatBadge(text = stream.formatBadge, isAudio = true)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stream.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stream.uri,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onRemoveRecent(stream.uri) }) {
                            Icon(
                                imageVector = PlayerIcons.Close,
                                contentDescription = "Remove stream",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OmniPlayBottomBar(
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
            .navigationBarsPadding()
    ) {
        val navItems = listOf(
            Triple(HomeTab.LIBRARY, stringResource(R.string.nav_library), PlayerIcons.Film),
            Triple(HomeTab.USB_FOLDERS, stringResource(R.string.nav_usb), PlayerIcons.Usb),
            Triple(HomeTab.STREAMS, stringResource(R.string.nav_streams), PlayerIcons.Stream)
        )
        navItems.forEach { (tab, label, icon) ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun OmniPlayNavigationRail(
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Spacer(Modifier.height(16.dp))
        val navItems = listOf(
            Triple(HomeTab.LIBRARY, stringResource(R.string.nav_library), PlayerIcons.Film),
            Triple(HomeTab.USB_FOLDERS, stringResource(R.string.nav_usb), PlayerIcons.Usb),
            Triple(HomeTab.STREAMS, stringResource(R.string.nav_streams), PlayerIcons.Stream)
        )
        navItems.forEach { (tab, label, icon) ->
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
