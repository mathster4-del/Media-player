package com.universal.player

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.universal.player.data.LocalMediaScanner
import com.universal.player.data.MediaItemEntry
import com.universal.player.data.MountedFolderEntry
import com.universal.player.data.RecentMediaRepository
import com.universal.player.data.RemovableVolumeInfo
import com.universal.player.data.UsbDeviceInfo
import com.universal.player.data.UsbStorageHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeTab { LIBRARY, USB_FOLDERS, STREAMS }

enum class LibraryFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio")
}

data class HomeUiState(
    val storagePermissionGranted: Boolean = false,
    val videos: List<MediaItemEntry> = emptyList(),
    val audioTracks: List<MediaItemEntry> = emptyList(),
    val recentItems: List<MediaItemEntry> = emptyList(),
    val usbDevices: List<UsbDeviceInfo> = emptyList(),
    val removableVolumes: List<RemovableVolumeInfo> = emptyList(),
    val mountedFolders: List<MountedFolderEntry> = emptyList(),
    val isScanning: Boolean = false,
    val selectedTab: HomeTab = HomeTab.LIBRARY,
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val statusMessage: String? = null
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RecentMediaRepository(application)
    private val scanner = LocalMediaScanner(application)
    val usbHelper = UsbStorageHelper(application)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeRecents()
        observeMountedFolders()
        refreshAll()
    }

    private fun observeRecents() {
        viewModelScope.launch {
            repository.recentItemsFlow.collectLatest { items ->
                _uiState.update { it.copy(recentItems = items) }
            }
        }
    }

    private fun observeMountedFolders() {
        viewModelScope.launch {
            repository.mountedFolderUrisFlow.collectLatest { uris ->
                val scanned = uris.mapNotNull { scanner.scanDocumentTree(it) }
                _uiState.update { it.copy(mountedFolders = scanned) }
            }
        }
    }

    fun checkStoragePermission(): Boolean {
        val ctx = getApplication<Application>()
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
        _uiState.update { it.copy(storagePermissionGranted = granted) }
        return granted
    }

    fun requiredStoragePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun refreshAll() {
        val hasStorage = checkStoragePermission()
        refreshUsbDevices()
        if (hasStorage) {
            scanLocalMedia()
        }
    }

    fun refreshUsbDevices() {
        val devices = usbHelper.listConnectedUsbDevices()
        val volumes = usbHelper.listRemovableStorageVolumes()
        _uiState.update {
            it.copy(
                usbDevices = devices,
                removableVolumes = volumes
            )
        }
    }

    fun scanLocalMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val videos = scanner.scanVideos()
            val audio = scanner.scanAudio()
            _uiState.update {
                it.copy(
                    videos = videos,
                    audioTracks = audio,
                    isScanning = false
                )
            }
        }
    }

    fun onStoragePermissionResult(results: Map<String, Boolean>) {
        val granted = checkStoragePermission()
        if (granted) {
            scanLocalMedia()
            showStatus("Storage access granted — scanning media library.")
        } else {
            showStatus("Storage permission declined. You can still pick files or USB drives anytime.")
        }
    }

    fun onUsbPermissionResult(deviceName: String?, granted: Boolean) {
        refreshUsbDevices()
        if (granted) {
            showStatus("USB permission granted for ${deviceName ?: "external device"}.")
        } else {
            showStatus("USB permission denied. Tap Mount USB / Folder to grant SAF drive access.")
        }
    }

    fun requestUsbPermissionForDevice(deviceId: Int) {
        val alreadyGranted = usbHelper.requestUsbPermission(deviceId)
        if (alreadyGranted) {
            refreshUsbDevices()
            showStatus("USB permission already granted.")
        }
    }

    fun requestAllUsbPermissions(): Boolean {
        val pendingCount = usbHelper.requestPermissionForAllConnectedUsb()
        refreshUsbDevices()
        return if (pendingCount > 0) {
            showStatus("Requested USB access permission from Android.")
            true
        } else {
            false
        }
    }

    fun addMountedFolder(treeUri: String) {
        viewModelScope.launch {
            repository.addMountedFolder(treeUri)
            showStatus("USB / external folder mounted.")
        }
    }

    fun removeMountedFolder(treeUri: String) {
        viewModelScope.launch {
            repository.removeMountedFolder(treeUri)
        }
    }

    fun recordMediaOpened(item: MediaItemEntry) {
        viewModelScope.launch {
            repository.recordPlayback(item)
        }
    }

    fun removeRecent(uri: String) {
        viewModelScope.launch {
            repository.removeRecent(uri)
        }
    }

    fun clearRecents() {
        viewModelScope.launch {
            repository.clearRecents()
        }
    }

    fun setTab(tab: HomeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setFilter(filter: LibraryFilter) {
        _uiState.update { it.copy(libraryFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
