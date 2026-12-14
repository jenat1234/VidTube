package com.vidtube.app

import com.vidtube.app.data.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Test

class VidTubeLogicTest {

    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("0:45", VideoItem.formatDuration(45_000L))
        assertEquals("12:05", VideoItem.formatDuration(725_000L))
        assertEquals("1:05:09", VideoItem.formatDuration(3909_000L))
    }

    @Test
    fun formatFileSize_handlesKbMbGb() {
        assertEquals("512 KB", VideoItem.formatFileSize(512L * 1024L))
        assertEquals("25 MB", VideoItem.formatFileSize(25L * 1024L * 1024L))
        assertEquals("1.5 GB", VideoItem.formatFileSize((1.5 * 1024.0 * 1024.0 * 1024.0).toLong()))
    }
}
