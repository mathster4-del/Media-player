package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.universal.player.data.formatDuration
import com.universal.player.data.formatFileSize
import com.universal.player.data.inferFormatBadge
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("OmniPlay", appName)
    }

    @Test
    fun `infer format badges for universal containers and streams`() {
        assertEquals("MKV", inferFormatBadge("content://media/1", "movie.mkv", "video/x-matroska", false))
        assertEquals("FLAC", inferFormatBadge("content://media/2", "track.flac", "audio/flac", false))
        assertEquals("DTS", inferFormatBadge("content://media/3", "surround.dts", "audio/vnd.dts", false))
        assertEquals("HLS", inferFormatBadge("https://cdn.example.com/live/index.m3u8", "Live", "", true))
        assertEquals("DASH", inferFormatBadge("https://cdn.example.com/vod/manifest.mpd", "VOD", "", true))
        assertEquals("RTSP", inferFormatBadge("rtsp://192.168.1.5:554/stream1", "Cam", "", true))
    }

    @Test
    fun `format durations and file sizes accurately`() {
        assertEquals("00:00", formatDuration(0L))
        assertEquals("01:05", formatDuration(65_000L))
        assertEquals("1:02:03", formatDuration(3_723_000L))
        assertEquals("1.5 MB", formatFileSize((1.5 * 1024 * 1024).toLong()))
    }
}
