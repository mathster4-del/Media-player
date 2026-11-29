package com.universal.player.data

import android.net.Uri
import java.util.Locale

data class MediaItemEntry(
    val uri: String,
    val title: String,
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val folderName: String = "",
    val isAudio: Boolean = false,
    val isStream: Boolean = false,
    val lastPositionMs: Long = 0L,
    val lastPlayedEpochMs: Long = 0L,
    val formatBadge: String = inferFormatBadge(uri, title, mimeType, isStream)
) {
    val progressFraction: Float
        get() = if (durationMs > 0L && lastPositionMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class UsbDeviceInfo(
    val deviceId: Int,
    val deviceName: String,
    val displayTitle: String,
    val vendorId: Int,
    val productId: Int,
    val isMassStorage: Boolean,
    val hasPermission: Boolean
)

data class RemovableVolumeInfo(
    val id: String,
    val description: String,
    val state: String,
    val isRemovable: Boolean
)

data class MountedFolderEntry(
    val treeUri: String,
    val displayName: String,
    val mediaItems: List<MediaItemEntry> = emptyList()
)

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3");

    fun next(): AspectRatioMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val subtitle: String,
    val isSelected: Boolean
)

fun inferFormatBadge(
    uri: String,
    title: String,
    mimeType: String,
    isStream: Boolean
): String {
    val lowerUri = uri.lowercase(Locale.US)
    val lowerTitle = title.lowercase(Locale.US)
    val lowerMime = mimeType.lowercase(Locale.US)

    if (isStream || lowerUri.startsWith("http") || lowerUri.startsWith("rtsp")) {
        return when {
            lowerUri.contains(".m3u8") || lowerMime.contains("mpegurl") -> "HLS"
            lowerUri.contains(".mpd") || lowerMime.contains("dash") -> "DASH"
            lowerUri.startsWith("rtsp") -> "RTSP"
            else -> "STREAM"
        }
    }

    val ext = extractExtension(lowerTitle).ifEmpty { extractExtension(lowerUri) }
    if (ext.isNotEmpty() && ext.length <= 5) {
        return ext.uppercase(Locale.US)
    }

    return when {
        lowerMime.contains("matroska") -> "MKV"
        lowerMime.contains("mp4") -> "MP4"
        lowerMime.contains("webm") -> "WEBM"
        lowerMime.contains("flac") -> "FLAC"
        lowerMime.contains("opus") -> "OPUS"
        lowerMime.contains("mpeg") -> "MP3"
        lowerMime.contains("ogg") -> "OGG"
        lowerMime.contains("aac") -> "AAC"
        lowerMime.contains("audio") -> "AUDIO"
        else -> "VIDEO"
    }
}

fun extractExtension(pathOrName: String): String {
    val clean = Uri.decode(pathOrName).substringBefore('?').substringBefore('#')
    val dot = clean.lastIndexOf('.')
    val slash = clean.lastIndexOf('/')
    return if (dot > slash && dot in 0 until clean.lastIndex) {
        clean.substring(dot + 1)
    } else {
        ""
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
