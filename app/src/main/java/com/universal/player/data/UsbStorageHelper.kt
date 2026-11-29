package com.universal.player.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.storage.StorageManager
import android.os.storage.StorageVolume

class UsbStorageHelper(private val context: Context) {

    companion object {
        const val ACTION_USB_PERMISSION = "com.universal.player.USB_PERMISSION"
    }

    private val usbManager: UsbManager?
        get() = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private val storageManager: StorageManager?
        get() = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager

    fun listConnectedUsbDevices(): List<UsbDeviceInfo> {
        val manager = usbManager ?: return emptyList()
        val deviceMap = runCatching { manager.deviceList }.getOrNull() ?: return emptyList()
        return deviceMap.values.map { device ->
            val isMassStorage = isMassStorageDevice(device)
            val title = buildString {
                val manufacturer = runCatching { device.manufacturerName }.getOrNull().orEmpty().trim()
                val product = runCatching { device.productName }.getOrNull().orEmpty().trim()
                if (manufacturer.isNotEmpty() && product.isNotEmpty()) {
                    append("$manufacturer $product")
                } else if (product.isNotEmpty()) {
                    append(product)
                } else if (manufacturer.isNotEmpty()) {
                    append(manufacturer)
                } else {
                    append("USB Storage (${device.deviceId})")
                }
            }
            UsbDeviceInfo(
                deviceId = device.deviceId,
                deviceName = device.deviceName,
                displayTitle = title,
                vendorId = device.vendorId,
                productId = device.productId,
                isMassStorage = isMassStorage,
                hasPermission = runCatching { manager.hasPermission(device) }.getOrDefault(false)
            )
        }.sortedByDescending { it.isMassStorage }
    }

    fun requestUsbPermission(deviceId: Int): Boolean {
        val manager = usbManager ?: return false
        val device = runCatching { manager.deviceList.values.firstOrNull { it.deviceId == deviceId } }
            .getOrNull() ?: return false
        return requestUsbPermission(device)
    }

    fun requestUsbPermission(device: UsbDevice): Boolean {
        val manager = usbManager ?: return false
        if (runCatching { manager.hasPermission(device) }.getOrDefault(false)) {
            return true
        }
        val intent = Intent(ACTION_USB_PERMISSION).apply {
            setPackage(context.packageName)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getBroadcast(context, device.deviceId, intent, flags)
        runCatching {
            manager.requestPermission(device, pendingIntent)
        }
        return false
    }

    fun requestPermissionForAllConnectedUsb(): Int {
        val manager = usbManager ?: return 0
        val devices = runCatching { manager.deviceList.values.toList() }.getOrDefault(emptyList())
        val targets = devices.filter { !runCatching { manager.hasPermission(it) }.getOrDefault(false) }
        targets.firstOrNull()?.let { requestUsbPermission(it) }
        return targets.size
    }

    fun listRemovableStorageVolumes(): List<RemovableVolumeInfo> {
        val manager = storageManager ?: return emptyList()
        return runCatching {
            manager.storageVolumes
                .filter { it.isRemovable }
                .mapIndexed { idx, vol ->
                    RemovableVolumeInfo(
                        id = vol.uuid ?: "vol_$idx",
                        description = vol.getDescription(context) ?: "External USB Drive",
                        state = vol.state,
                        isRemovable = vol.isRemovable
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun createOpenVolumeTreeIntent(volumeId: String? = null): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = storageManager
            val volume: StorageVolume? = runCatching {
                val volumes = manager?.storageVolumes.orEmpty()
                if (volumeId != null) {
                    volumes.firstOrNull { it.uuid == volumeId }
                } else {
                    volumes.firstOrNull { it.isRemovable }
                }
            }.getOrNull()
            if (volume != null) {
                return volume.createOpenDocumentTreeIntent()
            }
        }
        return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
        }
    }

    private fun isMassStorageDevice(device: UsbDevice): Boolean {
        if (device.deviceClass == UsbConstants.USB_CLASS_MASS_STORAGE) return true
        for (i in 0 until device.interfaceCount) {
            if (device.getInterface(i).interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE) {
                return true
            }
        }
        return false
    }
}
