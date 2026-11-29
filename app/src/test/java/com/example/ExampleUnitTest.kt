package com.example

import com.universal.player.data.AspectRatioMode
import com.universal.player.data.MediaItemEntry
import com.universal.player.data.formatDuration
import com.universal.player.data.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatDuration_handlesSecondsMinutesHours() {
        assertEquals("00:00", formatDuration(0L))
        assertEquals("00:45", formatDuration(45_000L))
        assertEquals("05:12", formatDuration(312_000L))
        assertEquals("1:02:03", formatDuration(3_723_000L))
    }

    @Test
    fun formatFileSize_formatsKilobytesMegabytesGigabytes() {
        assertEquals("", formatFileSize(0L))
        assertEquals("512 KB", formatFileSize(512L * 1024L))
        assertEquals("12.5 MB", formatFileSize((12.5 * 1024 * 1024).toLong()))
        assertEquals("2.00 GB", formatFileSize(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun aspectRatioMode_cyclesThroughAllFiveModes() {
        assertEquals(AspectRatioMode.FILL, AspectRatioMode.FIT.next())
        assertEquals(AspectRatioMode.ZOOM, AspectRatioMode.FILL.next())
        assertEquals(AspectRatioMode.RATIO_16_9, AspectRatioMode.ZOOM.next())
        assertEquals(AspectRatioMode.RATIO_4_3, AspectRatioMode.RATIO_16_9.next())
        assertEquals(AspectRatioMode.FIT, AspectRatioMode.RATIO_4_3.next())
    }

    @Test
    fun mediaItemEntry_calculatesProgressFraction() {
        val entry = MediaItemEntry(
            uri = "content://media/1",
            title = "demo.mkv",
            durationMs = 100_000L,
            lastPositionMs = 25_000L,
            formatBadge = "MKV"
        )
        assertEquals(0.25f, entry.progressFraction, 0.001f)
    }
}
