package moe.shizuku.plugin.wallyou

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable, versioned backup for WallYou user data and rotation preferences.
 * SAF folder grants are intentionally not serialized: Android URI permissions are
 * device/account scoped and cannot be transferred safely to another installation.
 */
object WallYouBackupManager {
    private const val MAX_BACKUP_CHARS = 2_000_000
    private const val VERSION = 1
    private const val FAVORITES_PREFS = "wallyou_favorites"
    private const val COLLECTIONS_PREFS = "wallyou_collections"
    private const val CHANGER_PREFS = "wallyou_changer_prefs"

    fun export(context: Context): String {
        val changer = context.getSharedPreferences(CHANGER_PREFS, Context.MODE_PRIVATE)
        val settings = JSONObject()
            .put("enabled", changer.getBoolean("enabled", false))
            .put("intervalMinutes", changer.getLong("interval_minutes", 360L).coerceIn(15L, 43_200L))
            .put("targetMode", changer.getString("target_mode", WallpaperTargetMode.HOME.name))
            .put("sourceType", changer.getString("source_type", WallpaperSourceType.GALLERY_FOLDER.name))
            .put("shuffle", changer.getBoolean("shuffle", true))
            .put("networkFilter", changer.getString("network_filter", WallpaperNetworkFilter.ALL.name))
            .put("onlineSources", JSONArray(WallYouChangerPrefs.getEnabledOnlineSources(context).sorted()))
            .put("cacheLimitMb", changer.getInt("cache_limit_mb", 100).coerceIn(16, 1_024))

        val favorites = WallYouFavoritesManager.exportFavoritesJson(context)
        val collections = WallYouCollectionsManager.exportJson(context)
        return JSONObject()
            .put("schemaVersion", VERSION)
            .put("favorites", JSONArray(favorites))
            .put("collections", JSONArray(collections))
            .put("filterPresets", JSONArray(WallYouFilterPresetManager.exportJson(context)))
            .put("settings", settings)
            .toString()
    }

    fun import(context: Context, backupJson: String): Boolean {
        if (backupJson.length > MAX_BACKUP_CHARS) return false
        val parsed = runCatching {
            val root = JSONObject(backupJson)
            require(root.getInt("schemaVersion") == VERSION) { "Unsupported backup version" }

            val favorites = WallYouFavoritesCodec.decode(root.getJSONArray("favorites").toString())
            val collectionArray = root.getJSONArray("collections")
            require(collectionArray.length() <= 50) { "Too many collections" }
            val collections = mutableListOf<JSONObject>()
            val ids = mutableSetOf<String>()
            val names = mutableSetOf<String>()
            for (index in 0 until collectionArray.length()) {
                val item = collectionArray.getJSONObject(index)
                val id = item.getString("id").trim()
                val name = item.getString("name").trim()
                require(id.isNotBlank() && id.length <= 80)
                require(name.isNotBlank() && name.length <= 48)
                require(ids.add(id)) { "Duplicate collection ID" }
                require(names.add(name.lowercase())) { "Duplicate collection name" }
                val wallpapers = WallYouFavoritesCodec.decode(item.getJSONArray("wallpapers").toString())
                require(wallpapers.size <= 500) { "Too many wallpapers in collection" }
                collections += JSONObject()
                    .put("id", id)
                    .put("name", name)
                    .put("createdAt", item.optLong("createdAt", 0L))
                    .put("wallpapers", JSONArray(WallYouFavoritesCodec.encode(wallpapers)))
            }

            val presetsJson = root.getJSONArray("filterPresets").toString()
            require(presetsJson.length() <= 64_000)
            val presetArray = JSONArray(presetsJson)
            require(presetArray.length() <= 20)
            val presetIds = mutableSetOf<String>()
            val presetNames = mutableSetOf<String>()
            for (i in 0 until presetArray.length()) {
                val preset = presetArray.getJSONObject(i)
                require(preset.getString("id").isNotBlank() && presetIds.add(preset.getString("id")))
                require(preset.getString("name").isNotBlank() && presetNames.add(preset.getString("name").trim().lowercase()))
                require(preset.getDouble("blur") in 0.0..25.0)
                require(preset.getDouble("brightness") in 0.3..1.8)
                preset.getBoolean("grayscale")
            }

            val settings = root.getJSONObject("settings")
            val interval = settings.getLong("intervalMinutes")
            require(interval in 15L..43_200L)
            val target = WallpaperTargetMode.valueOf(settings.getString("targetMode"))
            val source = WallpaperSourceType.valueOf(settings.getString("sourceType"))
            val network = WallpaperNetworkFilter.valueOf(settings.getString("networkFilter"))
            val onlineSources = settings.getJSONArray("onlineSources")
            val validSources = buildSet {
                for (i in 0 until onlineSources.length()) {
                    val name = onlineSources.getString(i)
                    require(name in WallYouChangerPrefs.ALL_ONLINE_SOURCES)
                    add(name)
                }
            }
            val cacheLimit = settings.getInt("cacheLimitMb").coerceIn(16, 1_024)
            BackupPayload(
                favorites = WallYouFavoritesCodec.encode(favorites),
                collections = JSONArray(collections).toString(),
                filterPresets = presetArray.toString(),
                enabled = settings.getBoolean("enabled"),
                intervalMinutes = interval,
                targetMode = target,
                sourceType = if (source == WallpaperSourceType.GALLERY_FOLDER) {
                    // SAF grants are not portable. Choose a valid local source until a folder is reselected.
                    WallpaperSourceType.DOWNLOADED_WALLPAPERS
                } else source,
                shuffle = settings.getBoolean("shuffle"),
                networkFilter = network,
                onlineSources = validSources,
                cacheLimitMb = cacheLimit
            )
        }.getOrNull() ?: return false

        context.getSharedPreferences(FAVORITES_PREFS, Context.MODE_PRIVATE)
            .edit().putString("fav_wallpapers_json", parsed.favorites).apply()
        context.getSharedPreferences(COLLECTIONS_PREFS, Context.MODE_PRIVATE)
            .edit().putString("collections_json", parsed.collections).apply()
        context.getSharedPreferences("wallyou_filter_presets", Context.MODE_PRIVATE)
            .edit().putString("presets_json", parsed.filterPresets).apply()
        context.getSharedPreferences(CHANGER_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", parsed.enabled)
            .putLong("interval_minutes", parsed.intervalMinutes)
            .putString("target_mode", parsed.targetMode.name)
            .putString("source_type", parsed.sourceType.name)
            .putBoolean("shuffle", parsed.shuffle)
            .putString("network_filter", parsed.networkFilter.name)
            .putStringSet("enabled_online_sources", parsed.onlineSources)
            .putInt("cache_limit_mb", parsed.cacheLimitMb)
            .remove("folder_uri")
            .remove("last_uri")
            .putInt("last_index", -1)
            .putLong("last_changed", 0L)
            .remove("wallpaper_history")
            .apply()

        if (parsed.enabled) {
            WallYouAutoChanger.schedule(context, parsed.intervalMinutes)
        } else {
            WallYouAutoChanger.cancel(context)
        }
        return true
    }

    private data class BackupPayload(
        val favorites: String,
        val collections: String,
        val filterPresets: String,
        val enabled: Boolean,
        val intervalMinutes: Long,
        val targetMode: WallpaperTargetMode,
        val sourceType: WallpaperSourceType,
        val shuffle: Boolean,
        val networkFilter: WallpaperNetworkFilter,
        val onlineSources: Set<String>,
        val cacheLimitMb: Int
    )
}
