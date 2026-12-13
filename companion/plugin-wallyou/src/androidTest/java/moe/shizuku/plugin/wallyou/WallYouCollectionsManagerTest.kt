package moe.shizuku.plugin.wallyou

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.youapps.wallpaper_apis.Wallpaper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallYouCollectionsManagerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("wallyou_collections", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("wallyou_collections", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun createRejectsBlankAndCaseInsensitiveDuplicateNames() {
        assertEquals(null, WallYouCollectionsManager.create(context, "   "))
        assertNotNull(WallYouCollectionsManager.create(context, "Nature"))
        assertEquals(null, WallYouCollectionsManager.create(context, " nature "))
        assertEquals(1, WallYouCollectionsManager.getCollections(context).size)
    }

    @Test
    fun wallpapersCanBeAddedAndRemovedWithoutDuplicates() {
        val collection = WallYouCollectionsManager.create(context, "Minimal")!!
        val wallpaper = Wallpaper(
            imgSrc = "https://images.example.com/minimal.jpg",
            title = "Minimal"
        )

        assertTrue(WallYouCollectionsManager.addWallpaper(context, collection.id, wallpaper))
        assertFalse(WallYouCollectionsManager.addWallpaper(context, collection.id, wallpaper))
        assertEquals(1, WallYouCollectionsManager.getCollections(context).single().wallpapers.size)
        assertTrue(WallYouCollectionsManager.removeWallpaper(context, collection.id, wallpaper.imgSrc))
        assertEquals(0, WallYouCollectionsManager.getCollections(context).single().wallpapers.size)
    }

    @Test
    fun unsafeUrlsAreNotAdded() {
        val collection = WallYouCollectionsManager.create(context, "Safe")!!
        val wallpaper = Wallpaper(imgSrc = "file:///data/local/wallpaper.png")

        assertFalse(WallYouCollectionsManager.addWallpaper(context, collection.id, wallpaper))
        assertTrue(WallYouCollectionsManager.getCollections(context).single().wallpapers.isEmpty())
    }

    @Test
    fun deleteRemovesCollection() {
        val collection = WallYouCollectionsManager.create(context, "Travel")!!

        assertTrue(WallYouCollectionsManager.delete(context, collection.id))
        assertTrue(WallYouCollectionsManager.getCollections(context).isEmpty())
        assertFalse(WallYouCollectionsManager.delete(context, collection.id))
    }
}
