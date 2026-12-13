package moe.shizuku.plugin.wallyou

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.youapps.wallpaper_apis.Wallpaper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class WallpaperTargetMode(val title: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Both Screens")
}

object WallpaperManagerHelper {
    private const val TAG = "WallYou:Helper"

    fun isSafeRemoteImageUrl(value: String): Boolean = runCatching {
        val uri = Uri.parse(value)
        uri.scheme in setOf("https", "http") &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null
    }.getOrDefault(false)

    /**
     * Downloads an image from the network and decodes it as an uncompressed Software Bitmap.
     */
    suspend fun fetchBitmap(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val parsed = Uri.parse(url)
            if (!isSafeRemoteImageUrl(url)) {
                Log.w(TAG, "Rejected non-HTTP wallpaper URL")
                return@withContext null
            }
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(parsed)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                val drawable = result.drawable
                val bitmap = Bitmap.createBitmap(
                    drawable.intrinsicWidth.coerceAtLeast(1),
                    drawable.intrinsicHeight.coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
                val canvas = android.graphics.Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                return@withContext bitmap
            }
        } catch (e: Exception) {
            Log.w(TAG, "Coil could not decode wallpaper image", e)
        }

        null
    }

    /**
     * Applies the bitmap as wallpaper using Android's WallpaperManager.
     */
    suspend fun applyWallpaper(
        context: Context,
        bitmap: Bitmap,
        target: WallpaperTargetMode
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                when (target) {
                    WallpaperTargetMode.HOME -> {
                        wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                    }
                    WallpaperTargetMode.LOCK -> {
                        wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                    }
                    WallpaperTargetMode.BOTH -> {
                        wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                    }
                }
            } else {
                wm.setBitmap(bitmap)
            }
            Unit
        }
    }

    /**
     * Saves the wallpaper image into device's standard Pictures/Wallpapers directory.
     */
    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        suggestedName: String? = null
    ): Result<Uri?> = withContext(Dispatchers.IO) {
        var pendingUri: Uri? = null
        runCatching {
            require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
                "Wallpaper image is not available"
            }
            val title = suggestedName?.replace(Regex("[^a-zA-Z0-9_]"), "_")?.take(40)
                ?.takeIf { it.isNotBlank() }
                ?: "WallYou_${System.currentTimeMillis()}"
            val fileName = "$title.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/WallYou"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: throw IllegalStateException("Failed to create MediaStore entry")
                pendingUri = uri

                val compressed = context.contentResolver.openOutputStream(uri)?.use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                } ?: false
                check(compressed) { "Could not write wallpaper image" }

                val publish = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                check(context.contentResolver.update(uri, publish, null, null) > 0) {
                    "Could not publish saved wallpaper"
                }
                pendingUri = null
                uri
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "WallYou"
                )
                check(dir.exists() || dir.mkdirs()) { "Could not create Pictures/WallYou" }
                val file = File(dir, fileName)
                FileOutputStream(file).use { output ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        "Could not write wallpaper image"
                    }
                }
                Uri.fromFile(file)
            }
        }.onFailure {
            pendingUri?.let { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
        }
    }
}

/**
 * Lightweight Persistent Favorites Manager for WallYou
 */
object WallYouFavoritesManager {
    private const val PREFS_NAME = "wallyou_favorites"
    private const val KEY_FAVORITES = "fav_wallpapers_json"

    fun getFavorites(context: Context): List<Wallpaper> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching { WallYouFavoritesCodec.decode(raw) }.getOrDefault(emptyList())
    }

    fun exportFavoritesJson(context: Context): String =
        WallYouFavoritesCodec.encode(getFavorites(context))

    fun importFavoritesJson(context: Context, json: String): Boolean {
        val imported = runCatching { WallYouFavoritesCodec.decode(json) }.getOrNull() ?: return false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAVORITES, WallYouFavoritesCodec.encode(imported))
            .apply()
        return true
    }

    fun isFavorite(context: Context, imgSrc: String): Boolean =
        getFavorites(context).any { it.imgSrc == imgSrc }

    fun toggleFavorite(context: Context, wallpaper: Wallpaper): Boolean {
        val current = getFavorites(context).toMutableList()
        val exists = current.any { it.imgSrc == wallpaper.imgSrc }
        if (exists) {
            current.removeAll { it.imgSrc == wallpaper.imgSrc }
        } else {
            current.add(0, wallpaper)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAVORITES, WallYouFavoritesCodec.encode(current))
            .apply()
        return !exists
    }
}
