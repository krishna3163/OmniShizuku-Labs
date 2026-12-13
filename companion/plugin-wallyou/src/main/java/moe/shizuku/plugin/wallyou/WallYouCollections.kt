package moe.shizuku.plugin.wallyou

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import net.youapps.wallpaper_apis.Wallpaper
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class WallYouCollection(
    val id: String,
    val name: String,
    val wallpapers: List<Wallpaper>,
    val createdAt: Long
)

object WallYouCollectionsManager {
    private const val PREFS = "wallyou_collections"
    private const val KEY_COLLECTIONS = "collections_json"
    private const val MAX_COLLECTIONS = 50
    private const val MAX_WALLPAPERS_PER_COLLECTION = 500

    fun getCollections(context: Context): List<WallYouCollection> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_COLLECTIONS, null) ?: return emptyList()
        return runCatching {
            val root = JSONArray(raw)
            buildList {
                for (i in 0 until root.length()) {
                    val item = root.optJSONObject(i) ?: continue
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: continue
                    val name = item.optString("name").trim().takeIf(String::isNotBlank) ?: continue
                    val encoded = item.optString("wallpapers", "[]")
                    val wallpapers = runCatching { WallYouFavoritesCodec.decode(encoded) }
                        .getOrDefault(emptyList())
                    add(WallYouCollection(id, name, wallpapers.take(MAX_WALLPAPERS_PER_COLLECTION), item.optLong("createdAt")))
                }
            }.take(MAX_COLLECTIONS)
        }.getOrDefault(emptyList())
    }

    fun exportJson(context: Context): String {
        val json = JSONArray()
        getCollections(context).forEach { collection ->
            json.put(
                JSONObject()
                    .put("id", collection.id)
                    .put("name", collection.name)
                    .put("createdAt", collection.createdAt)
                    .put("wallpapers", JSONArray(WallYouFavoritesCodec.encode(collection.wallpapers)))
            )
        }
        return json.toString()
    }

    fun create(context: Context, name: String): WallYouCollection? {
        val cleanName = name.trim().replace(Regex("\\s+"), " ").take(48)
        if (cleanName.isBlank()) return null
        val current = getCollections(context)
        if (current.size >= MAX_COLLECTIONS ||
            current.any { it.name.equals(cleanName, ignoreCase = true) }
        ) return null
        val collection = WallYouCollection(UUID.randomUUID().toString(), cleanName, emptyList(), System.currentTimeMillis())
        persist(context, current + collection)
        return collection
    }

    fun delete(context: Context, id: String): Boolean {
        val current = getCollections(context)
        val updated = current.filterNot { it.id == id }
        if (updated.size == current.size) return false
        persist(context, updated)
        return true
    }

    fun addWallpaper(context: Context, collectionId: String, wallpaper: Wallpaper): Boolean {
        if (!WallpaperManagerHelper.isSafeRemoteImageUrl(wallpaper.imgSrc)) return false
        val current = getCollections(context)
        val target = current.firstOrNull { it.id == collectionId } ?: return false
        if (target.wallpapers.any { it.imgSrc == wallpaper.imgSrc } ||
            target.wallpapers.size >= MAX_WALLPAPERS_PER_COLLECTION
        ) return false
        persist(context, current.map {
            if (it.id == collectionId) it.copy(wallpapers = listOf(wallpaper) + it.wallpapers) else it
        })
        return true
    }

    fun removeWallpaper(context: Context, collectionId: String, imageUrl: String): Boolean {
        val current = getCollections(context)
        val target = current.firstOrNull { it.id == collectionId } ?: return false
        val updated = target.wallpapers.filterNot { it.imgSrc == imageUrl }
        if (updated.size == target.wallpapers.size) return false
        persist(context, current.map { if (it.id == collectionId) it.copy(wallpapers = updated) else it })
        return true
    }

    private fun persist(context: Context, collections: List<WallYouCollection>) {
        val json = JSONArray()
        collections.take(MAX_COLLECTIONS).forEach { collection ->
            json.put(
                JSONObject()
                    .put("id", collection.id)
                    .put("name", collection.name)
                    .put("createdAt", collection.createdAt)
                    .put("wallpapers", WallYouFavoritesCodec.encode(collection.wallpapers))
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_COLLECTIONS, json.toString()).apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallYouCollectionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var collections by remember { mutableStateOf(WallYouCollectionsManager.getCollections(context)) }
    var favorites by remember { mutableStateOf(WallYouFavoritesManager.getFavorites(context)) }
    var newName by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var selectedCollection by remember { mutableStateOf<WallYouCollection?>(null) }
    var showAddTo by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Collections") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showCreate = true }) {
                        Icon(Icons.Outlined.LibraryAdd, contentDescription = "Create collection")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Organize wallpapers into your own themed collections.", style = MaterialTheme.typography.bodyMedium)
            if (collections.isEmpty()) {
                Text("No collections yet. Create one to group wallpapers.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(collections, key = { it.id }) { collection ->
                    Card(onClick = { selectedCollection = collection }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(collection.name, fontWeight = FontWeight.SemiBold)
                                Text("${collection.wallpapers.size} wallpapers", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = {
                                WallYouCollectionsManager.delete(context, collection.id)
                                collections = WallYouCollectionsManager.getCollections(context)
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete collection")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(onClick = { favorites = WallYouFavoritesManager.getFavorites(context); showAddTo = true }, enabled = favorites.isNotEmpty() && collections.isNotEmpty()) {
                Icon(Icons.Outlined.Favorite, contentDescription = null)
                Text("Add favorites to a collection")
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New collection") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it.take(48) }, label = { Text("Collection name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (WallYouCollectionsManager.create(context, newName) != null) {
                        collections = WallYouCollectionsManager.getCollections(context)
                        newName = ""
                        showCreate = false
                    }
                }, enabled = newName.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    selectedCollection?.let { collection ->
        AlertDialog(
            onDismissRequest = { selectedCollection = null },
            title = { Text(collection.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${collection.wallpapers.size} saved wallpapers")
                    collection.wallpapers.take(8).forEach { wallpaper ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(wallpaper.title?.takeIf(String::isNotBlank) ?: wallpaper.imgSrc, modifier = Modifier.weight(1f), maxLines = 1)
                            IconButton(onClick = {
                                WallYouCollectionsManager.removeWallpaper(context, collection.id, wallpaper.imgSrc)
                                collections = WallYouCollectionsManager.getCollections(context)
                                selectedCollection = collections.firstOrNull { it.id == collection.id }
                            }) { Icon(Icons.Outlined.Delete, contentDescription = "Remove wallpaper") }
                        }
                    }
                    if (collection.wallpapers.size > 8) Text("Showing first 8 items. All items remain saved.")
                }
            },
            confirmButton = { TextButton(onClick = { selectedCollection = null }) { Text("Done") } }
        )
    }

    if (showAddTo) {
        AlertDialog(
            onDismissRequest = { showAddTo = false },
            title = { Text("Add favorites to collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Add all ${favorites.size} saved favorites to:")
                    collections.forEach { collection ->
                        TextButton(onClick = {
                            favorites.forEach { wallpaper ->
                                WallYouCollectionsManager.addWallpaper(context, collection.id, wallpaper)
                            }
                            collections = WallYouCollectionsManager.getCollections(context)
                            showAddTo = false
                        }) { Text(collection.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddTo = false }) { Text("Close") } }
        )
    }
}
