package com.mindera.instaproducts.core.history.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mindera.instaproducts.core.history.domain.HistoryEntry
import com.mindera.instaproducts.core.history.domain.HistoryProduct
import com.mindera.instaproducts.core.history.domain.HistoryRepository
import com.mindera.instaproducts.core.history.domain.MAX_HISTORY_ENTRIES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

/**
 * [HistoryRepository] backed by Jetpack DataStore Preferences - the whole list is (de)serialized
 * as one JSON array under a single string key, the same trick `feature:share`'s
 * `ResolvedProductsJson.kt` uses to fit a `List<...>` into a primitive-only storage API. The
 * [DataStore] file lives under the app's regular files directory (see `HistoryModule`'s
 * `preferencesDataStoreFile` call), so a shared video's history entry is covered by the app's
 * default Auto Backup, same as `core:settings`'s API key.
 */
class DataStoreHistoryRepository(
    private val dataStore: DataStore<Preferences>,
) : HistoryRepository {
    override fun observeEntries(): Flow<List<HistoryEntry>> =
        dataStore.data
            // Same defensive treatment as DataStoreAppSettingsRepository: a corrupted/unreadable
            // file is treated as "no history yet" rather than crashing the collector.
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { preferences -> preferences[HISTORY_ENTRIES_JSON]?.toHistoryEntries().orEmpty() }

    override suspend fun recordEntry(
        url: String,
        products: List<HistoryProduct>,
    ) {
        val entry =
            HistoryEntry(
                id = UUID.randomUUID().toString(),
                url = url,
                timestamp = System.currentTimeMillis(),
                products = products,
            )
        dataStore.edit { preferences ->
            val existing = preferences[HISTORY_ENTRIES_JSON]?.toHistoryEntries().orEmpty()
            preferences[HISTORY_ENTRIES_JSON] = (listOf(entry) + existing).take(MAX_HISTORY_ENTRIES).toJson()
        }
    }

    private companion object {
        val HISTORY_ENTRIES_JSON: Preferences.Key<String> = stringPreferencesKey("history_entries_json")
    }
}

private fun List<HistoryEntry>.toJson(): String {
    val array = JSONArray()
    forEach { entry ->
        array.put(
            JSONObject().apply {
                put("id", entry.id)
                put("url", entry.url)
                put("timestamp", entry.timestamp)
                put(
                    "products",
                    JSONArray().apply {
                        entry.products.forEach { product ->
                            put(
                                JSONObject().apply {
                                    put("name", product.name)
                                    put("retailer", product.retailer)
                                    put("url", product.url)
                                },
                            )
                        }
                    },
                )
            },
        )
    }
    return array.toString()
}

/** Malformed/corrupted JSON is treated the same as "no history yet" rather than crashing. */
private fun String.toHistoryEntries(): List<HistoryEntry> =
    try {
        val array = JSONArray(this)
        (0 until array.length()).map { index -> array.getJSONObject(index).toHistoryEntry() }
    } catch (_: JSONException) {
        emptyList()
    }

private fun JSONObject.toHistoryEntry(): HistoryEntry {
    val productsArray = optJSONArray("products") ?: JSONArray()
    return HistoryEntry(
        id = getString("id"),
        url = getString("url"),
        timestamp = getLong("timestamp"),
        products =
            (0 until productsArray.length()).map { index ->
                val item = productsArray.getJSONObject(index)
                HistoryProduct(
                    name = item.getString("name"),
                    retailer = item.getString("retailer"),
                    url = item.getString("url"),
                )
            },
    )
}
