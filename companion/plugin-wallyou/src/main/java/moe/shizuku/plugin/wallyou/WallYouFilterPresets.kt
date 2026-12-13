package moe.shizuku.plugin.wallyou

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class WallYouFilterPreset(
    val id: String,
    val name: String,
    val blurRadius: Float,
    val grayscale: Boolean,
    val brightness: Float
)

object WallYouFilterPresetManager {
    private const val PREFS = "wallyou_filter_presets"
    private const val KEY_PRESETS = "presets_json"
    private const val MAX_PRESETS = 20

    fun getPresets(context: Context): List<WallYouFilterPreset> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PRESETS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = item.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                    add(
                        WallYouFilterPreset(
                            id = id,
                            name = name.take(32),
                            blurRadius = item.optDouble("blur", 0.0).toFloat().coerceIn(0f, 25f),
                            grayscale = item.optBoolean("grayscale", false),
                            brightness = item.optDouble("brightness", 1.0).toFloat().coerceIn(0.3f, 1.8f)
                        )
                    )
                }
            }.take(MAX_PRESETS)
        }.getOrDefault(emptyList())
    }

    fun exportJson(context: Context): String {
        val array = JSONArray()
        getPresets(context).forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("blur", it.blurRadius.toDouble())
                    .put("grayscale", it.grayscale)
                    .put("brightness", it.brightness.toDouble())
            )
        }
        return array.toString()
    }

    fun importJson(context: Context, json: String): Boolean {
        if (json.length > 64_000) return false
        val parsed = runCatching {
            val array = JSONArray(json)
            require(array.length() <= MAX_PRESETS)
            val ids = mutableSetOf<String>()
            val names = mutableSetOf<String>()
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val id = item.getString("id").trim()
                    val name = item.getString("name").trim().take(32)
                    require(id.isNotBlank() && ids.add(id))
                    require(name.isNotBlank() && names.add(name.lowercase()))
                    val blur = item.getDouble("blur").toFloat()
                    val brightness = item.getDouble("brightness").toFloat()
                    require(blur in 0f..25f && brightness in 0.3f..1.8f)
                    add(WallYouFilterPreset(id, name, blur, item.getBoolean("grayscale"), brightness))
                }
            }
        }.getOrNull() ?: return false
        persist(context, parsed)
        return true
    }

    fun save(
        context: Context,
        name: String,
        blurRadius: Float,
        grayscale: Boolean,
        brightness: Float
    ): WallYouFilterPreset? {
        val cleanName = name.trim().take(32)
        if (cleanName.isBlank()) return null
        val current = getPresets(context)
        if (current.size >= MAX_PRESETS || current.any { it.name.equals(cleanName, true) }) return null
        val preset = WallYouFilterPreset(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            blurRadius = blurRadius.coerceIn(0f, 25f),
            grayscale = grayscale,
            brightness = brightness.coerceIn(0.3f, 1.8f)
        )
        persist(context, current + preset)
        return preset
    }

    fun delete(context: Context, id: String): Boolean {
        val current = getPresets(context)
        val updated = current.filterNot { it.id == id }
        if (updated.size == current.size) return false
        persist(context, updated)
        return true
    }

    private fun persist(context: Context, presets: List<WallYouFilterPreset>) {
        val array = JSONArray()
        presets.take(MAX_PRESETS).forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("blur", it.blurRadius.toDouble())
                    .put("grayscale", it.grayscale)
                    .put("brightness", it.brightness.toDouble())
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PRESETS, array.toString()).apply()
    }
}
