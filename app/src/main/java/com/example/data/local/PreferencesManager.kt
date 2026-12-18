package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SortOrder
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by
  preferencesDataStore(name = "listing_radar_prefs")

class PreferencesManager(private val context: Context) {

  private object Keys {
    val DISABLED_SOURCES = stringSetPreferencesKey("disabled_sources")
    val BACKGROUND_MONITORING = booleanPreferencesKey("background_monitoring")
    val PRE_LISTING_ALERTS = booleanPreferencesKey("pre_listing_alerts")
    val PUMP_ALERTS = booleanPreferencesKey("pump_alerts")
    val TIER1_ONLY_ALERTS = booleanPreferencesKey("tier1_only_alerts")
    val MIN_PUMP_SCORE = intPreferencesKey("min_pump_score")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val COMPACT_MODE = booleanPreferencesKey("compact_mode")
    val SORT_ORDER = stringPreferencesKey("sort_order")
    val SHOW_ONBOARDING_TIP = booleanPreferencesKey("show_onboarding_tip")
    val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      val modeName = prefs[Keys.THEME_MODE]
      val mode =
        runCatching { if (modeName != null) ThemeMode.valueOf(modeName) else ThemeMode.SYSTEM }
          .getOrDefault(ThemeMode.SYSTEM)

      val sortName = prefs[Keys.SORT_ORDER]
      val sortOrder =
        runCatching { if (sortName != null) SortOrder.valueOf(sortName) else SortOrder.LATEST }
          .getOrDefault(SortOrder.LATEST)

      UserPreferences(
        disabledSourceIds = prefs[Keys.DISABLED_SOURCES] ?: emptySet(),
        backgroundMonitoringEnabled = prefs[Keys.BACKGROUND_MONITORING] ?: true,
        preListingAlertsEnabled = prefs[Keys.PRE_LISTING_ALERTS] ?: true,
        pumpAlertsEnabled = prefs[Keys.PUMP_ALERTS] ?: true,
        tier1OnlyAlerts = prefs[Keys.TIER1_ONLY_ALERTS] ?: false,
        minPumpAlertScore = prefs[Keys.MIN_PUMP_SCORE] ?: 60,
        themeMode = mode,
        compactMode = prefs[Keys.COMPACT_MODE] ?: false,
        sortOrder = sortOrder,
        showOnboardingTip = prefs[Keys.SHOW_ONBOARDING_TIP] ?: true,
        lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
      )
    }

  suspend fun toggleSource(sourceId: String, enabled: Boolean) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.DISABLED_SOURCES]?.toMutableSet() ?: mutableSetOf()
      if (enabled) current.remove(sourceId) else current.add(sourceId)
      prefs[Keys.DISABLED_SOURCES] = current
    }
  }

  suspend fun setBackgroundMonitoring(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BACKGROUND_MONITORING] = enabled }
  }

  suspend fun setPreListingAlerts(enabled: Boolean) {
    context.dataStore.edit { it[Keys.PRE_LISTING_ALERTS] = enabled }
  }

  suspend fun setPumpAlerts(enabled: Boolean) {
    context.dataStore.edit { it[Keys.PUMP_ALERTS] = enabled }
  }

  suspend fun setTier1OnlyAlerts(enabled: Boolean) {
    context.dataStore.edit { it[Keys.TIER1_ONLY_ALERTS] = enabled }
  }

  suspend fun setMinPumpAlertScore(score: Int) {
    context.dataStore.edit { it[Keys.MIN_PUMP_SCORE] = score.coerceIn(40, 90) }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setCompactMode(compact: Boolean) {
    context.dataStore.edit { it[Keys.COMPACT_MODE] = compact }
  }

  suspend fun setSortOrder(order: SortOrder) {
    context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
  }

  suspend fun dismissOnboardingTip() {
    context.dataStore.edit { it[Keys.SHOW_ONBOARDING_TIP] = false }
  }

  suspend fun updateLastSync(timestampMillis: Long) {
    context.dataStore.edit { it[Keys.LAST_SYNC_MILLIS] = timestampMillis }
  }
}
