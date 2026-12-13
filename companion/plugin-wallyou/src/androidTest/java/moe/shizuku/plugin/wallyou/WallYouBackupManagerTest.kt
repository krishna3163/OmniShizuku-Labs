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
class WallYouBackupManagerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf("wallyou_favorites", "wallyou_collections", "wallyou_changer_prefs", "wallyou_filter_presets").forEach {
            context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @After
    fun tearDown() {
        listOf("wallyou_favorites", "wallyou_collections", "wallyou_changer_prefs", "wallyou_filter_presets").forEach {
            context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
        WallYouAutoChanger.cancel(context)
    }

    @Test
    fun backupRoundTripRestoresFavoritesCollectionsAndRotationPreferences() {
        val favorite = Wallpaper(
            imgSrc = "https://images.example.com/backup.jpg",
            title = "Backup image",
            author = "WallYou"
        )
        WallYouFavoritesManager.toggleFavorite(context, favorite)
        val collection = WallYouCollectionsManager.create(context, "Travel")!!
        WallYouCollectionsManager.addWallpaper(context, collection.id, favorite)
        WallYouChangerPrefs.setIntervalMinutes(context, 720L)
        WallYouChangerPrefs.setShuffle(context, false)
        WallYouChangerPrefs.setEnabledOnlineSources(context, setOf("NASA", "Bing"))
        WallYouFilterPresetManager.save(context, "Cinematic", 8f, true, 0.8f)

        val backup = WallYouBackupManager.export(context)
        WallYouFavoritesManager.importFavoritesJson(context, "[]")
        WallYouCollectionsManager.delete(context, collection.id)
        WallYouChangerPrefs.setIntervalMinutes(context, 60L)
        context.getSharedPreferences("wallyou_filter_presets", Context.MODE_PRIVATE).edit().clear().commit()

        assertTrue(WallYouBackupManager.import(context, backup))
        assertEquals(favorite.imgSrc, WallYouFavoritesManager.getFavorites(context).single().imgSrc)
        assertEquals("Travel", WallYouCollectionsManager.getCollections(context).single().name)
        assertEquals(720L, WallYouChangerPrefs.getIntervalMinutes(context))
        assertFalse(WallYouChangerPrefs.isShuffle(context))
        assertEquals(setOf("NASA", "Bing"), WallYouChangerPrefs.getEnabledOnlineSources(context))
        assertEquals("Cinematic", WallYouFilterPresetManager.getPresets(context).single().name)
    }

    @Test
    fun invalidBackupDoesNotOverwriteExistingFavorites() {
        val favorite = Wallpaper(imgSrc = "https://images.example.com/keep.jpg")
        WallYouFavoritesManager.toggleFavorite(context, favorite)

        assertFalse(WallYouBackupManager.import(context, """{"schemaVersion":99}"""))
        assertEquals(favorite.imgSrc, WallYouFavoritesManager.getFavorites(context).single().imgSrc)
    }

    @Test
    fun backupRestoreDoesNotCarryNonPortableFolderGrant() {
        WallYouChangerPrefs.setFolderUri(context, "content://com.example.documents/tree/root")
        WallYouChangerPrefs.setSourceType(context, WallpaperSourceType.GALLERY_FOLDER)
        val backup = WallYouBackupManager.export(context)

        assertTrue(WallYouBackupManager.import(context, backup))
        assertEquals(null, WallYouChangerPrefs.getFolderUri(context))
        assertEquals(WallpaperSourceType.DOWNLOADED_WALLPAPERS, WallYouChangerPrefs.getSourceType(context))
    }
}
