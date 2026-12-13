package moe.shizuku.plugin.wallyou

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallYouDownloadQueueTest {
    @Test
    fun acceptsOnlyHttpImageUrlShapeAndBoundedTitle() {
        assertTrue(WallYouDownloadQueue.isValidRequest("https://example.com/wall.jpg", "Nature"))
        assertFalse(WallYouDownloadQueue.isValidRequest("file:///sdcard/wall.jpg", "Nature"))
        assertFalse(WallYouDownloadQueue.isValidRequest("content://media/external/1", "Nature"))
        assertFalse(WallYouDownloadQueue.isValidRequest("javascript:alert(1)", "Nature"))
        assertFalse(WallYouDownloadQueue.isValidRequest("https://example.com/wall.jpg", "x".repeat(201)))
    }

    @Test
    fun uniqueWorkNameIsStableAndDoesNotExposeTheUrl() {
        val first = WallYouDownloadQueue.workName("https://example.com/a.jpg")
        val second = WallYouDownloadQueue.workName("https://example.com/a.jpg")
        val other = WallYouDownloadQueue.workName("https://example.com/b.jpg")
        assertTrue(first == second)
        assertFalse(first == other)
        assertFalse(first.contains("example.com"))
    }
}
