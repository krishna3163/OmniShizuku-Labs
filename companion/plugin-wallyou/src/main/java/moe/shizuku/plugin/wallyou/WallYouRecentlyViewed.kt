package moe.shizuku.plugin.wallyou

import android.content.Context
import net.youapps.wallpaper_apis.Wallpaper

/** Private on-device recently viewed list, newest first and capped at 50 entries. */
internal object WallYouRecentlyViewedManager {
    private const val PREFS = "wallyou_recently_viewed"
    private const val KEY = "wallpapers"
    private const val MAX_ITEMS = 50

    fun get(context: Context): List<Wallpaper> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching { WallYouFavoritesCodec.decode(raw).take(MAX_ITEMS) }
            .getOrDefault(emptyList())
    }

    fun record(context: Context, wallpaper: Wallpaper): List<Wallpaper> {
        val updated = (listOf(wallpaper) + get(context).filterNot {
            it.imgSrc == wallpaper.imgSrc
        }).take(MAX_ITEMS)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, WallYouFavoritesCodec.encode(updated)).apply()
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}
