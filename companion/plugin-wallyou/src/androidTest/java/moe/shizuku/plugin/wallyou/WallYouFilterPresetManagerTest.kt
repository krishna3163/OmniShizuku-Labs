package moe.shizuku.plugin.wallyou

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallYouFilterPresetManagerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("wallyou_filter_presets", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("wallyou_filter_presets", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun presetsPersistAndClampFilterValues() {
        val preset = WallYouFilterPresetManager.save(
            context,
            "  Cinematic  ",
            blurRadius = 99f,
            grayscale = true,
            brightness = 4f
        )

        assertNotNull(preset)
        val restored = WallYouFilterPresetManager.getPresets(context).single()
        assertEquals("Cinematic", restored.name)
        assertEquals(25f, restored.blurRadius)
        assertEquals(1.8f, restored.brightness)
        assertTrue(restored.grayscale)
    }

    @Test
    fun blankAndDuplicateNamesAreRejected() {
        assertEquals(null, WallYouFilterPresetManager.save(context, " ", 0f, false, 1f))
        assertNotNull(WallYouFilterPresetManager.save(context, "Natural", 0f, false, 1f))
        assertEquals(null, WallYouFilterPresetManager.save(context, "natural", 1f, false, 1f))
    }

    @Test
    fun presetsCanBeDeleted() {
        val preset = WallYouFilterPresetManager.save(context, "Mono", 0f, true, 1f)!!

        assertTrue(WallYouFilterPresetManager.delete(context, preset.id))
        assertTrue(WallYouFilterPresetManager.getPresets(context).isEmpty())
        assertFalse(WallYouFilterPresetManager.delete(context, preset.id))
    }
}
