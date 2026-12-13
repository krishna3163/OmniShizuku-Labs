package moe.shizuku.plugin.wallyou

import net.youapps.wallpaper_apis.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallYouWallpaperFiltersTest {
    private fun wallpaper(url: String, resolution: String?) = Wallpaper(
        imgSrc = url,
        title = "Test",
        author = "Test",
        resolution = resolution
    )

    @Test
    fun parsesAndBoundsResolutionMetadata() {
        assertEquals(1080, WallYouWallpaperFilters.parseResolution("1080 x 1920")?.width)
        assertEquals(1920, WallYouWallpaperFilters.parseResolution("1920×1080")?.width)
        assertNull(WallYouWallpaperFilters.parseResolution("unknown"))
        assertNull(WallYouWallpaperFilters.parseResolution("999999x999999"))
    }

    @Test
    fun filtersOrientationAndMinimumPixelCount() {
        val portrait = wallpaper("https://example.com/p.jpg", "1080x1920")
        val landscape = wallpaper("https://example.com/l.jpg", "3840x2160")
        assertTrue(WallYouWallpaperFilters.matches(
            portrait, WallpaperOrientationFilter.PORTRAIT, WallpaperMinimumResolution.HD
        ))
        assertFalse(WallYouWallpaperFilters.matches(
            portrait, WallpaperOrientationFilter.LANDSCAPE, WallpaperMinimumResolution.ANY
        ))
        assertTrue(WallYouWallpaperFilters.matches(
            landscape, WallpaperOrientationFilter.LANDSCAPE, WallpaperMinimumResolution.UHD
        ))
        assertEquals(1, WallYouWallpaperFilters.filter(
            listOf(portrait, landscape),
            WallpaperOrientationFilter.LANDSCAPE,
            WallpaperMinimumResolution.UHD
        ).size)
    }

    @Test
    fun unknownMetadataIsIncludedOnlyWithoutMetadataConstraints() {
        val unknown = wallpaper("https://example.com/unknown.jpg", null)
        assertTrue(WallYouWallpaperFilters.matches(
            unknown, WallpaperOrientationFilter.ANY, WallpaperMinimumResolution.ANY
        ))
        assertFalse(WallYouWallpaperFilters.matches(
            unknown, WallpaperOrientationFilter.PORTRAIT, WallpaperMinimumResolution.ANY
        ))
    }
}
