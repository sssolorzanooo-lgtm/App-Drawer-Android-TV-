package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.drawerDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "app_drawer_prefs")

data class DrawerPreferences(
  val favoritePackages: Set<String> = emptySet(),
  val customOrder: List<String> = emptyList(),
  val hiddenPackages: Set<String> = emptySet(),
  val hdmiCustomNames: Map<String, String> = emptyMap(),
  val hiddenHdmiInputs: Set<String> = emptySet(),
  val columnCount: Int = DEFAULT_COLUMN_COUNT,
  val closeWhenLeaving: Boolean = false,
  val lastUpdateCheckMillis: Long = 0L,
) {
  companion object {
    const val MIN_COLUMN_COUNT = 3
    const val MAX_COLUMN_COUNT = 9
    const val DEFAULT_COLUMN_COUNT = 5
    const val SIDE_DRAWER_MAX_COLUMNS = 5
  }
}

class DrawerPreferencesStore(private val context: Context) {

  private object Keys {
    val FAVORITES = stringSetPreferencesKey("favorite_packages")
    val HIDDEN = stringSetPreferencesKey("hidden_packages")
    val CUSTOM_ORDER = stringPreferencesKey("custom_order_csv")
    val HDMI_CUSTOM_NAMES = stringPreferencesKey("hdmi_custom_names_json")
    val HIDDEN_HDMI = stringSetPreferencesKey("hidden_hdmi_inputs")
    val COLUMN_COUNT = intPreferencesKey("column_count")
    val CLOSE_WHEN_LEAVING = booleanPreferencesKey("close_when_leaving")
    val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
  }

  val preferencesFlow: Flow<DrawerPreferences> =
    context.drawerDataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        val rawOrder = prefs[Keys.CUSTOM_ORDER].orEmpty()
        val parsedOrder =
          if (rawOrder.isBlank()) {
            emptyList()
          } else {
            rawOrder.split(",").filter { it.isNotBlank() }
          }
        val columns =
          (prefs[Keys.COLUMN_COUNT] ?: DrawerPreferences.DEFAULT_COLUMN_COUNT).coerceIn(
            DrawerPreferences.MIN_COLUMN_COUNT,
            DrawerPreferences.MAX_COLUMN_COUNT,
          )
        DrawerPreferences(
          favoritePackages = prefs[Keys.FAVORITES] ?: emptySet(),
          customOrder = parsedOrder,
          hiddenPackages = prefs[Keys.HIDDEN] ?: emptySet(),
          hdmiCustomNames = parseNameMap(prefs[Keys.HDMI_CUSTOM_NAMES]),
          hiddenHdmiInputs = prefs[Keys.HIDDEN_HDMI] ?: emptySet(),
          columnCount = columns,
          closeWhenLeaving = prefs[Keys.CLOSE_WHEN_LEAVING] ?: false,
          lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MILLIS] ?: 0L,
        )
      }

  suspend fun setColumnCount(count: Int) {
    val clamped =
      count.coerceIn(DrawerPreferences.MIN_COLUMN_COUNT, DrawerPreferences.MAX_COLUMN_COUNT)
    context.drawerDataStore.edit { prefs -> prefs[Keys.COLUMN_COUNT] = clamped }
  }

  suspend fun toggleCloseWhenLeaving() {
    context.drawerDataStore.edit { prefs ->
      val current = prefs[Keys.CLOSE_WHEN_LEAVING] ?: false
      prefs[Keys.CLOSE_WHEN_LEAVING] = !current
    }
  }

  suspend fun setLastUpdateCheckMillis(millis: Long) {
    context.drawerDataStore.edit { prefs ->
      prefs[Keys.LAST_UPDATE_CHECK_MILLIS] = millis
    }
  }

  suspend fun toggleFavorite(packageName: String) {
    context.drawerDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITES]?.toMutableSet() ?: mutableSetOf()
      if (!current.add(packageName)) {
        current.remove(packageName)
      }
      prefs[Keys.FAVORITES] = current
    }
  }

  suspend fun hidePackage(packageName: String) {
    context.drawerDataStore.edit { prefs ->
      val hidden = prefs[Keys.HIDDEN]?.toMutableSet() ?: mutableSetOf()
      hidden.add(packageName)
      prefs[Keys.HIDDEN] = hidden
    }
  }

  suspend fun unhidePackage(packageName: String) {
    context.drawerDataStore.edit { prefs ->
      val hidden = prefs[Keys.HIDDEN]?.toMutableSet() ?: mutableSetOf()
      hidden.remove(packageName)
      prefs[Keys.HIDDEN] = hidden
    }
  }

  suspend fun saveCustomOrder(orderedPackages: List<String>) {
    context.drawerDataStore.edit { prefs ->
      prefs[Keys.CUSTOM_ORDER] = orderedPackages.distinct().joinToString(",")
    }
  }

  suspend fun resetCustomOrder() {
    context.drawerDataStore.edit { prefs -> prefs.remove(Keys.CUSTOM_ORDER) }
  }

  suspend fun renameHdmiInput(inputId: String, newName: String) {
    val trimmed = newName.trim()
    context.drawerDataStore.edit { prefs ->
      val current = parseNameMap(prefs[Keys.HDMI_CUSTOM_NAMES]).toMutableMap()
      if (trimmed.isEmpty()) {
        current.remove(inputId)
      } else {
        current[inputId] = trimmed
      }
      prefs[Keys.HDMI_CUSTOM_NAMES] = serializeNameMap(current)
    }
  }

  suspend fun resetHdmiInputName(inputId: String) {
    context.drawerDataStore.edit { prefs ->
      val current = parseNameMap(prefs[Keys.HDMI_CUSTOM_NAMES]).toMutableMap()
      current.remove(inputId)
      prefs[Keys.HDMI_CUSTOM_NAMES] = serializeNameMap(current)
    }
  }

  suspend fun hideHdmiInput(inputId: String) {
    context.drawerDataStore.edit { prefs ->
      val hidden = prefs[Keys.HIDDEN_HDMI]?.toMutableSet() ?: mutableSetOf()
      hidden.add(inputId)
      prefs[Keys.HIDDEN_HDMI] = hidden
    }
  }

  suspend fun unhideHdmiInput(inputId: String) {
    context.drawerDataStore.edit { prefs ->
      val hidden = prefs[Keys.HIDDEN_HDMI]?.toMutableSet() ?: mutableSetOf()
      hidden.remove(inputId)
      prefs[Keys.HIDDEN_HDMI] = hidden
    }
  }

  private fun parseNameMap(rawJson: String?): Map<String, String> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return runCatching {
        val json = JSONObject(rawJson)
        val result = linkedMapOf<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
          val key = keys.next()
          val value = json.optString(key, "").trim()
          if (key.isNotBlank() && value.isNotEmpty()) {
            result[key] = value
          }
        }
        result
      }
      .getOrDefault(emptyMap())
  }

  private fun serializeNameMap(map: Map<String, String>): String {
    val json = JSONObject()
    map.forEach { (key, value) -> json.put(key, value) }
    return json.toString()
  }
}
