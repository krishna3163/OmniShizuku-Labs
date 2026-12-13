package moe.shizuku.plugin.wallyou

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BitmapFiltersInstrumentedTest {
    @Test
    fun filtersReturnOwnedOutputWithoutRecyclingCallerBitmap() {
        val source = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }

        val filtered = BitmapFilters.applyFilters(
            src = source,
            blurRadius = 2,
            grayscale = true,
            brightness = 0.8f
        )

        assertNotSame(source, filtered)
        assertFalse(source.isRecycled)
        assertFalse(filtered.isRecycled)

        filtered.recycle()
        source.recycle()
    }

    @Test
    fun noOpFiltersReturnTheOriginalBitmap() {
        val source = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)

        val result = BitmapFilters.applyFilters(source)

        assertSame(source, result)
        assertTrue(result === source)
        source.recycle()
    }
}
