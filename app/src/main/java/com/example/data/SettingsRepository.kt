package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ActivityType
import com.example.model.IslandSettings
import com.example.model.IslandStyleMode
import com.example.model.SplitBubbleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(name = "notchaura_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val STYLE_MODE = stringPreferencesKey("style_mode")
        val SPLIT_BUBBLE_MODE = stringPreferencesKey("split_bubble_mode")
        val WIDTH_SCALE = floatPreferencesKey("width_scale")
        val HEIGHT_DP = floatPreferencesKey("height_dp")
        val OFFSET_X_DP = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y_DP = floatPreferencesKey("offset_y_dp")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val AUTO_EXPAND_ENABLED = booleanPreferencesKey("auto_expand_enabled")
        val AUTO_COLLAPSE_SECONDS = intPreferencesKey("auto_collapse_seconds")
        val ALARM_LEAD_MINUTES = intPreferencesKey("alarm_lead_minutes")
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val SCREENSHOT_FOLDER_URI = stringPreferencesKey("screenshot_folder_uri")

        fun activityKey(type: ActivityType) = booleanPreferencesKey("act_${type.name}")
        fun autoCollapseKey(type: ActivityType) = booleanPreferencesKey("auto_collapse_${type.name}")
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        val styleMode = prefs[Keys.STYLE_MODE]?.let { runCatching { IslandStyleMode.valueOf(it) }.getOrNull() }
            ?: IslandStyleMode.DYNAMIC_ISLAND
        val splitMode = prefs[Keys.SPLIT_BUBBLE_MODE]?.let { runCatching { SplitBubbleMode.valueOf(it) }.getOrNull() }
            ?: SplitBubbleMode.TRIPLE

        val activityMap = ActivityType.entries.associateWith { type ->
            prefs[Keys.activityKey(type)] ?: true
        }
        val autoCollapseMap = ActivityType.entries.associateWith { type ->
            prefs[Keys.autoCollapseKey(type)] ?: true
        }

        IslandSettings(
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: true,
            styleMode = styleMode,
            splitBubbleMode = splitMode,
            widthScale = (prefs[Keys.WIDTH_SCALE] ?: 1.0f).coerceIn(0.75f, 1.45f),
            heightDp = (prefs[Keys.HEIGHT_DP] ?: 34f).coerceIn(26f, 50f),
            offsetXdp = (prefs[Keys.OFFSET_X_DP] ?: 0f).coerceIn(-80f, 80f),
            offsetYdp = (prefs[Keys.OFFSET_Y_DP] ?: 8f).coerceIn(-12f, 60f),
            cornerRadiusDp = (prefs[Keys.CORNER_RADIUS_DP] ?: 24f).coerceIn(12f, 34f),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            autoExpandEnabled = prefs[Keys.AUTO_EXPAND_ENABLED] ?: true,
            autoCollapseSeconds = (prefs[Keys.AUTO_COLLAPSE_SECONDS] ?: 4).coerceIn(2, 15),
            alarmLeadMinutes = (prefs[Keys.ALARM_LEAD_MINUTES] ?: 30).coerceIn(1, 120),
            lowBatteryThreshold = (prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 15).coerceIn(5, 20),
            screenshotFolderUri = prefs[Keys.SCREENSHOT_FOLDER_URI],
            enabledActivities = activityMap,
            autoCollapseActivities = autoCollapseMap
        )
    }

    suspend fun setIslandEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.ISLAND_ENABLED] = enabled }
    }

    suspend fun setStyleMode(mode: IslandStyleMode) {
        context.islandDataStore.edit {
            it[Keys.STYLE_MODE] = mode.name
            if (mode == IslandStyleMode.IPHONE_13_NOTCH) {
                it[Keys.OFFSET_Y_DP] = 0f
            } else if ((it[Keys.OFFSET_Y_DP] ?: 0f) == 0f) {
                it[Keys.OFFSET_Y_DP] = 8f
            }
        }
    }

    suspend fun setSplitBubbleMode(mode: SplitBubbleMode) {
        context.islandDataStore.edit { it[Keys.SPLIT_BUBBLE_MODE] = mode.name }
    }

    suspend fun updateGeometry(
        widthScale: Float? = null,
        heightDp: Float? = null,
        offsetXdp: Float? = null,
        offsetYdp: Float? = null,
        cornerRadiusDp: Float? = null
    ) {
        context.islandDataStore.edit { prefs ->
            widthScale?.let { prefs[Keys.WIDTH_SCALE] = it.coerceIn(0.75f, 1.45f) }
            heightDp?.let { prefs[Keys.HEIGHT_DP] = it.coerceIn(26f, 50f) }
            offsetXdp?.let { prefs[Keys.OFFSET_X_DP] = it.coerceIn(-80f, 80f) }
            offsetYdp?.let { prefs[Keys.OFFSET_Y_DP] = it.coerceIn(-12f, 60f) }
            cornerRadiusDp?.let { prefs[Keys.CORNER_RADIUS_DP] = it.coerceIn(12f, 34f) }
        }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setAutoExpandEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.AUTO_EXPAND_ENABLED] = enabled }
    }

    suspend fun setAutoCollapseSeconds(seconds: Int) {
        context.islandDataStore.edit { it[Keys.AUTO_COLLAPSE_SECONDS] = seconds.coerceIn(2, 15) }
    }

    suspend fun setAlarmLeadMinutes(minutes: Int) {
        context.islandDataStore.edit { it[Keys.ALARM_LEAD_MINUTES] = minutes.coerceIn(1, 120) }
    }

    suspend fun setLowBatteryThreshold(percent: Int) {
        context.islandDataStore.edit { it[Keys.LOW_BATTERY_THRESHOLD] = percent.coerceIn(5, 20) }
    }

    suspend fun setScreenshotFolderUri(uri: String?) {
        context.islandDataStore.edit {
            if (uri == null) it.remove(Keys.SCREENSHOT_FOLDER_URI)
            else it[Keys.SCREENSHOT_FOLDER_URI] = uri
        }
    }

    suspend fun setActivityEnabled(type: ActivityType, enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.activityKey(type)] = enabled }
    }

    suspend fun setAllActivitiesEnabled(enabled: Boolean) {
        context.islandDataStore.edit { prefs ->
            ActivityType.entries.forEach { prefs[Keys.activityKey(it)] = enabled }
        }
    }

    suspend fun setActivityAutoCollapse(type: ActivityType, enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.autoCollapseKey(type)] = enabled }
    }

    suspend fun setAllActivitiesAutoCollapse(enabled: Boolean) {
        context.islandDataStore.edit { prefs ->
            ActivityType.entries.forEach { prefs[Keys.autoCollapseKey(it)] = enabled }
        }
    }
}
