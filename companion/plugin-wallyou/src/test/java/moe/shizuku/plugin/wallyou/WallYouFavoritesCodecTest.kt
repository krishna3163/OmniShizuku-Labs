package moe.shizuku.plugin.wallyou

import net.youapps.wallpaper_apis.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallYouFavoritesCodecTest {
    @Test
    fun roundTripPreservesWallpaperMetadata() {
        val original = listOf(
            Wallpaper(
                imgSrc = "https://images.example.com/wall.jpg",
                title = "Night sky",
                url = "https://example.com/source",
                author = "A photographer",
                category = "Space",
                resolution = "4K",
                thumb = "https://images.example.com/thumb.jpg",
                description = "A clear night sky"
            )
        )

        val restored = WallYouFavoritesCodec.decode(WallYouFavoritesCodec.encode(original))

        assertEquals(1, restored.size)
        assertEquals(original.single().imgSrc, restored.single().imgSrc)
        assertEquals(original.single().title, restored.single().title)
        assertEquals(original.single().author, restored.single().author)
        assertEquals(original.single().category, restored.single().category)
        assertEquals(original.single().resolution, restored.single().resolution)
        assertEquals(original.single().thumb, restored.single().thumb)
        assertEquals(original.single().description, restored.single().description)
    }

    @Test
    fun importSkipsUnsafeAndDuplicateImageUrls() {
        val json = """[
            {"imgSrc":"https://images.example.com/one.jpg","title":"First"},
            {"imgSrc":"https://images.example.com/one.jpg","title":"Duplicate"},
            {"imgSrc":"file:///data/local/tmp/wall.jpg"},
            {"imgSrc":"javascript:alert(1)"},
            {"imgSrc":"https://user:pass@example.com/private.jpg"}
        ]"""

        val restored = WallYouFavoritesCodec.decode(json)

        assertEquals(1, restored.size)
        assertEquals("First", restored.single().title)
    }

    @Test
    fun malformedDocumentsAreRejected() {
        assertFalse(runCatching { WallYouFavoritesCodec.decode("{not-json}") }.isSuccess)
        assertFalse(runCatching { WallYouFavoritesCodec.decode("{}") }.isSuccess)
    }

    @Test
    fun emptyArrayIsAValidEmptyCollection() {
        assertTrue(WallYouFavoritesCodec.decode("[]").isEmpty())
    }
}
