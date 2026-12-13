package moe.shizuku.plugin.wallyou

import android.content.Context
import org.json.JSONArray

/**
 * Private, on-device search history. Queries are normalized, deduplicated and bounded.
 * No query is uploaded or shared with wallpaper providers by this store.
 */
internal object WallYouSearchHistory {
    private const val PREFS = "wallyou_search_history"
    private const val KEY = "queries"
    private const val MAX_ITEMS = 20
    private const val MAX_QUERY_LENGTH = 100

    fun get(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length().coerceAtMost(MAX_ITEMS)) {
                    val value = array.optString(index, "").trim()
                    if (value.isNotEmpty() && value.length <= MAX_QUERY_LENGTH &&
                        none { existing: String -> existing.equals(value, ignoreCase = true) }
                    ) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun record(context: Context, query: String): List<String> {
        val normalized = query.trim().replace(Regex("\\s+"), " ")
            .take(MAX_QUERY_LENGTH)
        if (normalized.isBlank()) return get(context)
        val updated = (listOf(normalized) + get(context).filterNot {
            it.equals(normalized, ignoreCase = true)
        }).take(MAX_ITEMS)
        val encoded = JSONArray().apply { updated.forEach { put(it) } }.toString()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, encoded).apply()
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}
