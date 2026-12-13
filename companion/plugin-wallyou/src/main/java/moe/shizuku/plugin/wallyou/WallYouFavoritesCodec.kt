package moe.shizuku.plugin.wallyou

import net.youapps.wallpaper_apis.Wallpaper
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * Strict, version-tolerant JSON codec for the user's saved wallpaper collection.
 *
 * Only remote HTTP(S) image URLs are imported because provider wallpapers are remote
 * resources. Invalid entries are skipped; malformed/non-array documents are rejected.
 */
internal object WallYouFavoritesCodec {
    private const val MAX_DOCUMENT_CHARS = 1_000_000
    private const val MAX_ITEMS = 1_000

    fun encode(wallpapers: List<Wallpaper>): String {
        val array = JSONArray()
        wallpapers.asSequence()
            .filter { isSafeImageUrl(it.imgSrc) }
            .distinctBy { it.imgSrc }
            .take(MAX_ITEMS)
            .forEach { wallpaper ->
                array.put(
                    JSONObject()
                        .put("imgSrc", wallpaper.imgSrc)
                        .put("title", wallpaper.title.orEmpty())
                        .put("url", wallpaper.url.orEmpty())
                        .put("author", wallpaper.author.orEmpty())
                        .put("category", wallpaper.category.orEmpty())
                        .put("resolution", wallpaper.resolution.orEmpty())
                        .put("thumb", wallpaper.thumb.orEmpty())
                        .put("description", wallpaper.description.orEmpty())
                )
            }
        return array.toString()
    }

    fun decode(json: String): List<Wallpaper> {
        require(json.length <= MAX_DOCUMENT_CHARS) { "Favorites file is too large" }
        val array = JSONArray(json)
        require(array.length() <= MAX_ITEMS) { "Favorites file contains too many entries" }

        val results = LinkedHashMap<String, Wallpaper>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val imageUrl = item.optString("imgSrc").trim()
            if (!isSafeImageUrl(imageUrl) || imageUrl in results) continue

            results[imageUrl] = Wallpaper(
                imgSrc = imageUrl,
                title = item.optionalString("title"),
                url = item.optionalString("url"),
                author = item.optionalString("author"),
                category = item.optionalString("category"),
                resolution = item.optionalString("resolution"),
                thumb = item.optionalString("thumb"),
                description = item.optionalString("description")
            )
        }
        return results.values.toList()
    }

    private fun JSONObject.optionalString(key: String): String? =
        optString(key).takeIf { it.isNotBlank() && it != "null" }

    private fun isSafeImageUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        (uri.scheme.equals("https", ignoreCase = true) ||
            uri.scheme.equals("http", ignoreCase = true)) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null
    }.getOrDefault(false)
}
