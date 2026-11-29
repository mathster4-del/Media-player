package com.universal.player.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-dependency SharedPreferences + StateFlow repository for recent playback history,
 * resume timestamps, and mounted USB/SAF folder URIs (saves ~600KB vs DataStore/Protobuf).
 */
class RecentMediaRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val recentItemsFlow: Flow<List<MediaItemEntry>> = sharedRecentFlow.asStateFlow()
    val mountedFolderUrisFlow: Flow<Set<String>> = sharedMountedFoldersFlow.asStateFlow()

    init {
        if (!initialized) {
            synchronized(lock) {
                if (!initialized) {
                    sharedRecentFlow.value = parseRecentItems(prefs.getString(KEY_RECENTS, null))
                    sharedMountedFoldersFlow.value =
                        prefs.getStringSet(KEY_MOUNTED_FOLDERS, emptySet())?.toSet() ?: emptySet()
                    initialized = true
                }
            }
        }
    }

    suspend fun recordPlayback(
        item: MediaItemEntry,
        positionMs: Long = item.lastPositionMs,
        durationMs: Long = item.durationMs
    ) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = sharedRecentFlow.value.toMutableList()
            val existing = current.firstOrNull { it.uri == item.uri }
            current.removeAll { it.uri == item.uri }

            val merged = item.copy(
                durationMs = if (durationMs > 0L) durationMs else (existing?.durationMs ?: item.durationMs),
                lastPositionMs = positionMs.coerceAtLeast(0L),
                lastPlayedEpochMs = System.currentTimeMillis()
            )
            current.add(0, merged)
            val trimmed = current.take(MAX_RECENT_ITEMS)
            sharedRecentFlow.value = trimmed
            prefs.edit().putString(KEY_RECENTS, serializeRecentItems(trimmed)).apply()
        }
    }

    suspend fun updatePosition(uri: String, positionMs: Long, durationMs: Long) =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                val current = sharedRecentFlow.value.toMutableList()
                val index = current.indexOfFirst { it.uri == uri }
                if (index >= 0) {
                    val old = current[index]
                    val effectiveDuration = if (durationMs > 0L) durationMs else old.durationMs
                    val savedPos =
                        if (effectiveDuration > 10_000L && positionMs >= (effectiveDuration * 0.97f).toLong()) {
                            0L
                        } else {
                            positionMs.coerceAtLeast(0L)
                        }
                    current[index] = old.copy(
                        durationMs = effectiveDuration,
                        lastPositionMs = savedPos,
                        lastPlayedEpochMs = System.currentTimeMillis()
                    )
                    sharedRecentFlow.value = current
                    prefs.edit().putString(KEY_RECENTS, serializeRecentItems(current)).apply()
                }
            }
        }

    suspend fun getSavedPosition(uri: String): Long = withContext(Dispatchers.IO) {
        sharedRecentFlow.value.firstOrNull { it.uri == uri }?.lastPositionMs ?: 0L
    }

    suspend fun removeRecent(uri: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val updated = sharedRecentFlow.value.filterNot { it.uri == uri }
            sharedRecentFlow.value = updated
            prefs.edit().putString(KEY_RECENTS, serializeRecentItems(updated)).apply()
        }
    }

    suspend fun clearRecents() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            sharedRecentFlow.value = emptyList()
            prefs.edit().remove(KEY_RECENTS).apply()
        }
    }

    suspend fun addMountedFolder(treeUri: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val updated = sharedMountedFoldersFlow.value + treeUri
            sharedMountedFoldersFlow.value = updated
            prefs.edit().putStringSet(KEY_MOUNTED_FOLDERS, updated).apply()
        }
    }

    suspend fun removeMountedFolder(treeUri: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val updated = sharedMountedFoldersFlow.value - treeUri
            sharedMountedFoldersFlow.value = updated
            prefs.edit().putStringSet(KEY_MOUNTED_FOLDERS, updated).apply()
        }
    }

    private fun parseRecentItems(raw: String?): List<MediaItemEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val uri = obj.optString("uri")
                    if (uri.isNotBlank()) {
                        val title = obj.optString("title", uri)
                        val mimeType = obj.optString("mimeType", "")
                        val isStream = obj.optBoolean("isStream", false)
                        add(
                            MediaItemEntry(
                                uri = uri,
                                title = title,
                                mimeType = mimeType,
                                durationMs = obj.optLong("durationMs", 0L),
                                sizeBytes = obj.optLong("sizeBytes", 0L),
                                folderName = obj.optString("folderName", ""),
                                isAudio = obj.optBoolean("isAudio", false),
                                isStream = isStream,
                                lastPositionMs = obj.optLong("lastPositionMs", 0L),
                                lastPlayedEpochMs = obj.optLong("lastPlayedEpochMs", 0L),
                                formatBadge = obj.optString(
                                    "formatBadge",
                                    inferFormatBadge(uri, title, mimeType, isStream)
                                )
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeRecentItems(items: List<MediaItemEntry>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("uri", item.uri)
                    put("title", item.title)
                    put("mimeType", item.mimeType)
                    put("durationMs", item.durationMs)
                    put("sizeBytes", item.sizeBytes)
                    put("folderName", item.folderName)
                    put("isAudio", item.isAudio)
                    put("isStream", item.isStream)
                    put("lastPositionMs", item.lastPositionMs)
                    put("lastPlayedEpochMs", item.lastPlayedEpochMs)
                    put("formatBadge", item.formatBadge)
                }
            )
        }
        return array.toString()
    }

    companion object {
        private const val PREFS_NAME = "omniplay_prefs"
        private const val KEY_RECENTS = "recent_media_json"
        private const val KEY_MOUNTED_FOLDERS = "mounted_folder_uris"
        private const val MAX_RECENT_ITEMS = 30

        private val lock = Any()
        @Volatile private var initialized = false
        private val sharedRecentFlow = MutableStateFlow<List<MediaItemEntry>>(emptyList())
        private val sharedMountedFoldersFlow = MutableStateFlow<Set<String>>(emptySet())
    }
}
