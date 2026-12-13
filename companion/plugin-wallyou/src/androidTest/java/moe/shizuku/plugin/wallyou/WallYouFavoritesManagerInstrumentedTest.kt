package moe.shizuku.plugin.wallyou

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.youapps.wallpaper_apis.Wallpaper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallYouFavoritesManagerInstrumentedTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        favoritesPrefs().edit().clear().commit()
    }

    @After
    fun tearDown() {
        favoritesPrefs().edit().clear().commit()
    }

    @Test
    fun favoritesExportAndImportUseTheSamePersistentStore() {
        val wallpaper = Wallpaper(
            imgSrc = "https://images.example.com/persisted.jpg",
            title = "Persisted wallpaper",
            author = "WallYou test",
            category = "Nature"
        )
        WallYouFavoritesManager.toggleFavorite(context, wallpaper)

        val exported = WallYouChangerPrefs.exportFavoritesJson(context)
        favoritesPrefs().edit().clear().commit()

        assertTrue(WallYouChangerPrefs.importFavoritesJson(context, exported))
        val restored = WallYouFavoritesManager.getFavorites(context)

        assertEquals(1, restored.size)
        assertEquals(wallpaper.imgSrc, restored.single().imgSrc)
        assertEquals(wallpaper.title, restored.single().title)
        assertTrue(WallYouFavoritesManager.isFavorite(context, wallpaper.imgSrc))
    }

    @Test
    fun invalidImportDoesNotOverwriteExistingFavorites() {
        val existing = Wallpaper(
            imgSrc = "https://images.example.com/keep.jpg",
            title = "Keep me"
        )
        WallYouFavoritesManager.toggleFavorite(context, existing)

        assertFalse(WallYouChangerPrefs.importFavoritesJson(context, "{invalid-json}"))

        val favorites = WallYouFavoritesManager.getFavorites(context)
        assertEquals(1, favorites.size)
        assertEquals(existing.imgSrc, favorites.single().imgSrc)
    }

    private fun favoritesPrefs() =
        context.getSharedPreferences("wallyou_favorites", Context.MODE_PRIVATE)
}
