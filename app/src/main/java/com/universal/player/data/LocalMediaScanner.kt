package com.universal.player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class LocalMediaScanner(private val context: Context) {

    companion object {
        val VIDEO_EXTENSIONS = setOf(
            "mkv", "mp4", "m4v", "avi", "webm", "flv", "mov", "ts", "m2ts",
            "mts", "wmv", "3gp", "3g2", "ogv", "mpg", "mpeg", "vob", "rmvb"
        )
        val AUDIO_EXTENSIONS = setOf(
            "mp3", "flac", "aac", "ogg", "oga", "wav", "opus", "ac3", "eac3",
            "dts", "m4a", "wma", "alac", "amr", "aiff", "mka", "thd"
        )
    }

    suspend fun scanVideos(): List<MediaItemEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItemEntry>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(nameCol) ?: "Video $id"
                    val duration = cursor.getLong(durationCol)
                    val size = cursor.getLong(sizeCol)
                    val mime = cursor.getString(mimeCol) ?: "video/*"
                    val folder = if (bucketCol >= 0) cursor.getString(bucketCol) ?: "Videos" else "Videos"
                    val contentUri = ContentUris.withAppendedId(collection, id).toString()

                    result.add(
                        MediaItemEntry(
                            uri = contentUri,
                            title = title,
                            mimeType = mime,
                            durationMs = duration,
                            sizeBytes = size,
                            folderName = folder,
                            isAudio = false,
                            isStream = false
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun scanAudio(): List<MediaItemEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItemEntry>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.ARTIST
        )

        val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(nameCol) ?: "Audio $id"
                    val duration = cursor.getLong(durationCol)
                    val size = cursor.getLong(sizeCol)
                    val mime = cursor.getString(mimeCol) ?: "audio/*"
                    val artist = if (artistCol >= 0) {
                        cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Audio"
                    } else {
                        "Audio"
                    }
                    val contentUri = ContentUris.withAppendedId(collection, id).toString()

                    result.add(
                        MediaItemEntry(
                            uri = contentUri,
                            title = title,
                            mimeType = mime,
                            durationMs = duration,
                            sizeBytes = size,
                            folderName = artist,
                            isAudio = true,
                            isStream = false
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun scanDocumentTree(treeUriString: String): MountedFolderEntry? = withContext(Dispatchers.IO) {
        val treeUri = Uri.parse(treeUriString)
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext null
        if (!root.exists() || !root.canRead()) return@withContext null

        val folderTitle = root.name?.takeIf { it.isNotBlank() } ?: "External Folder"
        val items = mutableListOf<MediaItemEntry>()

        fun walk(dir: DocumentFile, depth: Int) {
            if (depth > 3 || items.size >= 250) return
            val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
            for (child in children) {
                if (items.size >= 250) break
                if (child.isDirectory) {
                    walk(child, depth + 1)
                } else if (child.isFile) {
                    val name = child.name ?: continue
                    val mime = child.type ?: ""
                    val ext = extractExtension(name).lowercase(Locale.US)
                    val isVideo = mime.startsWith("video/") || ext in VIDEO_EXTENSIONS
                    val isAudio = !isVideo && (mime.startsWith("audio/") || ext in AUDIO_EXTENSIONS)
                    if (isVideo || isAudio) {
                        items.add(
                            MediaItemEntry(
                                uri = child.uri.toString(),
                                title = name,
                                mimeType = mime.ifBlank { if (isAudio) "audio/*" else "video/*" },
                                sizeBytes = child.length(),
                                folderName = dir.name ?: folderTitle,
                                isAudio = isAudio,
                                isStream = false
                            )
                        )
                    }
                }
            }
        }

        walk(root, 0)
        MountedFolderEntry(
            treeUri = treeUriString,
            displayName = folderTitle,
            mediaItems = items.sortedBy { it.title.lowercase(Locale.US) }
        )
    }

    fun resolveUriMetadata(uri: Uri, explicitTitle: String? = null, explicitMime: String? = null): MediaItemEntry {
        val uriString = uri.toString()
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        val isStream = scheme in setOf("http", "https", "rtsp", "rtsps")

        var displayName = explicitTitle?.takeIf { it.isNotBlank() }
        var fileSize = 0L
        val resolvedMime = explicitMime?.takeIf { it.isNotBlank() }
            ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
            ?: ""

        if (!isStream && scheme == "content") {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (displayName.isNullOrBlank() && nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx)
                        }
                        if (sizeIdx >= 0) {
                            fileSize = cursor.getLong(sizeIdx)
                        }
                    }
                }
            }
        }

        val finalTitle = displayName
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: uriString

        val ext = extractExtension(finalTitle).lowercase(Locale.US)
        val isAudio = !isStream && (resolvedMime.startsWith("audio/") || ext in AUDIO_EXTENSIONS)

        return MediaItemEntry(
            uri = uriString,
            title = finalTitle,
            mimeType = resolvedMime,
            sizeBytes = fileSize,
            folderName = if (isStream) "Network Stream" else "Storage",
            isAudio = isAudio,
            isStream = isStream
        )
    }
}
