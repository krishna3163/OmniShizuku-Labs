package moe.shizuku.plugin.wallyou

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.youapps.wallpaper_apis.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallYouRecentlyViewedManagerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WallYouRecentlyViewedManager.clear(context)
    }

    private fun wallpaper(id: Int) = Wallpaper(
        imgSrc = "https://images.example/$id.jpg",
        title = "Wallpaper $id",
        author = "Test"
    )

    @Test
    fun recordsNewestFirstAndMovesDuplicatesToFront() {
        WallYouRecentlyViewedManager.record(context, wallpaper(1))
        WallYouRecentlyViewedManager.record(context, wallpaper(2))
        WallYouRecentlyViewedManager.record(context, wallpaper(1))
        assertEquals(
            listOf("https://images.example/1.jpg", "https://images.example/2.jpg"),
            WallYouRecentlyViewedManager.get(context).map { it.imgSrc }
        )
    }

    @Test
    fun capsHistoryAtFiftyAndCanClear() {
        repeat(55) { WallYouRecentlyViewedManager.record(context, wallpaper(it)) }
        assertEquals(50, WallYouRecentlyViewedManager.get(context).size)
        WallYouRecentlyViewedManager.clear(context)
        assertEquals(emptyList<Wallpaper>(), WallYouRecentlyViewedManager.get(context))
    }
}
