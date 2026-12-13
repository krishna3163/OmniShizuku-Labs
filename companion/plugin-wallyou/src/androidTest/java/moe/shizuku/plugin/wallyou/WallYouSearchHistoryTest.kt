package moe.shizuku.plugin.wallyou

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallYouSearchHistoryTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WallYouSearchHistory.clear(context)
    }

    @Test
    fun recordsNewestFirstAndDeduplicatesCaseInsensitively() {
        WallYouSearchHistory.record(context, "  Dark   AMOLED ")
        WallYouSearchHistory.record(context, "nature")
        WallYouSearchHistory.record(context, "dark amoled")
        assertEquals(listOf("dark amoled", "nature"), WallYouSearchHistory.get(context))
    }

    @Test
    fun capsHistoryAndQueryLength() {
        repeat(25) { WallYouSearchHistory.record(context, "query-$it") }
        assertEquals(20, WallYouSearchHistory.get(context).size)
        WallYouSearchHistory.record(context, "x".repeat(140))
        assertEquals(100, WallYouSearchHistory.get(context).first().length)
    }

    @Test
    fun ignoresBlankAndClearsHistory() {
        WallYouSearchHistory.record(context, "   ")
        assertEquals(emptyList<String>(), WallYouSearchHistory.get(context))
        WallYouSearchHistory.record(context, "space")
        WallYouSearchHistory.clear(context)
        assertEquals(emptyList<String>(), WallYouSearchHistory.get(context))
    }
}
