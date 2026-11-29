package com.universal.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.OmniPlayTheme
import com.universal.player.data.LocalMediaScanner
import com.universal.player.data.MediaItemEntry
import com.universal.player.data.UsbStorageHelper

class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var mediaScanner: LocalMediaScanner
    private var initialPermissionPromptSent = false

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.onStoragePermissionResult(results)
    }

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val item = mediaScanner.resolveUriMetadata(uri)
            launchPlayer(item)
        }
    }

    private val mountTreeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val treeUri = result.data?.data ?: return@registerForActivityResult
        runCatching {
            contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        viewModel.addMountedFolder(treeUri.toString())
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            when (action) {
                UsbStorageHelper.ACTION_USB_PERMISSION -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    val label = runCatching { device?.productName ?: device?.deviceName }.getOrNull()
                    viewModel.onUsbPermissionResult(label, granted)
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    viewModel.refreshUsbDevices()
                    if (device != null) {
                        viewModel.usbHelper.requestUsbPermission(device)
                    }
                    viewModel.showStatus("USB device connected — requesting USB access permission.")
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    viewModel.refreshUsbDevices()
                    viewModel.showStatus("USB device disconnected.")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        mediaScanner = LocalMediaScanner(applicationContext)
        registerUsbReceiver()
        handleUsbLaunchIntent(intent)

        // Automatically ask for storage permission on initial launch if not yet granted
        if (!viewModel.checkStoragePermission() && !initialPermissionPromptSent) {
            initialPermissionPromptSent = true
            storagePermissionLauncher.launch(viewModel.requiredStoragePermissions())
        }

        setContent {
            OmniPlayTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                HomeScreen(
                    uiState = uiState,
                    onSelectTab = viewModel::setTab,
                    onSelectFilter = viewModel::setFilter,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onRequestStoragePermission = {
                        storagePermissionLauncher.launch(viewModel.requiredStoragePermissions())
                    },
                    onRequestUsbPermission = {
                        val requestedHardware = viewModel.requestAllUsbPermissions()
                        if (!requestedHardware) {
                            // If no raw USB OTG device is pending permission, open Android's removable USB/Folder SAF picker
                            val treeIntent = viewModel.usbHelper.createOpenVolumeTreeIntent(null)
                            mountTreeLauncher.launch(treeIntent)
                        }
                    },
                    onRequestUsbDevicePermission = { deviceId ->
                        viewModel.requestUsbPermissionForDevice(deviceId)
                    },
                    onMountUsbOrFolder = { volumeId ->
                        val treeIntent = viewModel.usbHelper.createOpenVolumeTreeIntent(volumeId)
                        mountTreeLauncher.launch(treeIntent)
                    },
                    onRemoveMountedFolder = viewModel::removeMountedFolder,
                    onPickFile = {
                        openDocumentLauncher.launch(arrayOf("*/*", "video/*", "audio/*"))
                    },
                    onOpenMedia = ::launchPlayer,
                    onOpenStreamUrl = { url, title ->
                        val item = mediaScanner.resolveUriMetadata(
                            uri = Uri.parse(url),
                            explicitTitle = title
                        )
                        launchPlayer(item)
                    },
                    onRemoveRecent = viewModel::removeRecent,
                    onClearRecents = viewModel::clearRecents,
                    onRefresh = viewModel::refreshAll,
                    onDismissStatus = viewModel::clearStatus
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleUsbLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(usbReceiver) }
        super.onDestroy()
    }

    private fun registerUsbReceiver() {
        val filter = IntentFilter().apply {
            addAction(UsbStorageHelper.ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(
            this,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun handleUsbLaunchIntent(intent: Intent?) {
        if (intent?.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            viewModel.setTab(HomeTab.USB_FOLDERS)
            viewModel.refreshUsbDevices()
            if (device != null) {
                viewModel.usbHelper.requestUsbPermission(device)
            }
        }
    }

    private fun launchPlayer(item: MediaItemEntry) {
        viewModel.recordMediaOpened(item)
        val playerIntent = PlayerActivity.createLaunchIntent(
            context = this,
            mediaUri = Uri.parse(item.uri),
            title = item.title,
            mimeType = item.mimeType,
            isAudio = item.isAudio
        )
        startActivity(playerIntent)
    }
}
