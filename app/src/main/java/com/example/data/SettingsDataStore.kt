package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.DefaultTextPrimaryHex
import com.example.ui.theme.normalizeHexColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alarmPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "alarm_settings"
)

data class AlarmSettings(
    val use24HourFormat: Boolean = true,
    val weekStartsOnMonday: Boolean = false,
    val defaultSnoozeMinutes: Int = 5,
    val defaultFadeInSeconds: Int = 0,
    val defaultVibrationPattern: VibrationPattern = VibrationPattern.NONE,
    val volumeButtonAction: VolumeButtonAction = VolumeButtonAction.SNOOZE,
    val showUpcomingNotification: Boolean = true,
    val swipeThresholdPercent: Int = 70,
    val primaryTextColorHex: String = DefaultTextPrimaryHex,
    val customTextColorHex: String = "",
    val defaultRingtoneUri: String = "",
    val defaultRingtoneTitle: String = "預設鬧鐘鈴聲",
    val defaultRingtoneSource: RingtoneSource = RingtoneSource.SYSTEM,
    val lightModeDurationMinutes: Int = 10,
    val themeTransitionDurationMs: Int = 1000,
    val flipToDismissEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val USE_24H = booleanPreferencesKey("use_24h_format")
        val WEEK_STARTS_MONDAY = booleanPreferencesKey("week_starts_monday")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_minutes")
        val DEFAULT_FADE_IN_SEC = intPreferencesKey("default_fade_in_seconds")
        val DEFAULT_VIB_PATTERN = stringPreferencesKey("default_vibration_pattern")
        val VOLUME_BTN_ACTION = stringPreferencesKey("volume_button_action")
        val SHOW_UPCOMING_NOTIF = booleanPreferencesKey("show_upcoming_notification")
        val SWIPE_THRESHOLD_PERCENT = intPreferencesKey("swipe_threshold_percent")
        val PRIMARY_TEXT_COLOR_HEX = stringPreferencesKey("primary_text_color_hex")
        val CUSTOM_TEXT_COLOR_HEX = stringPreferencesKey("custom_text_color_hex")
        val DEFAULT_RINGTONE_URI = stringPreferencesKey("default_ringtone_uri")
        val DEFAULT_RINGTONE_TITLE = stringPreferencesKey("default_ringtone_title")
        val DEFAULT_RINGTONE_SOURCE = stringPreferencesKey("default_ringtone_source")
        val LIGHT_MODE_DURATION_MIN = intPreferencesKey("light_mode_duration_minutes")
        val THEME_TRANSITION_DURATION_MS = intPreferencesKey("theme_transition_duration_ms")
        val FLIP_TO_DISMISS_ENABLED = booleanPreferencesKey("flip_to_dismiss_enabled")
    }

    val settingsFlow: Flow<AlarmSettings> = context.alarmPrefsDataStore.data.map { prefs ->
        AlarmSettings(
            use24HourFormat = prefs[Keys.USE_24H] ?: true,
            weekStartsOnMonday = prefs[Keys.WEEK_STARTS_MONDAY] ?: false,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MIN] ?: 5,
            defaultFadeInSeconds = prefs[Keys.DEFAULT_FADE_IN_SEC] ?: 0,
            defaultVibrationPattern = prefs[Keys.DEFAULT_VIB_PATTERN]?.let {
                VibrationPattern.fromKey(it)
            } ?: VibrationPattern.NONE,
            volumeButtonAction = VolumeButtonAction.fromKey(prefs[Keys.VOLUME_BTN_ACTION]),
            showUpcomingNotification = prefs[Keys.SHOW_UPCOMING_NOTIF] ?: true,
            swipeThresholdPercent = (prefs[Keys.SWIPE_THRESHOLD_PERCENT] ?: 70).coerceIn(30, 95),
            primaryTextColorHex = prefs[Keys.PRIMARY_TEXT_COLOR_HEX]
                ?.let { normalizeHexColor(it) }
                ?: DefaultTextPrimaryHex,
            customTextColorHex = prefs[Keys.CUSTOM_TEXT_COLOR_HEX]
                ?.let { normalizeHexColor(it) }
                .orEmpty(),
            defaultRingtoneUri = prefs[Keys.DEFAULT_RINGTONE_URI].orEmpty(),
            defaultRingtoneTitle = prefs[Keys.DEFAULT_RINGTONE_TITLE]
                ?.takeIf { it.isNotBlank() }
                ?: "預設鬧鐘鈴聲",
            defaultRingtoneSource = runCatching {
                RingtoneSource.valueOf(prefs[Keys.DEFAULT_RINGTONE_SOURCE] ?: RingtoneSource.SYSTEM.name)
            }.getOrDefault(RingtoneSource.SYSTEM),
            lightModeDurationMinutes = (prefs[Keys.LIGHT_MODE_DURATION_MIN] ?: 10).coerceIn(1, 60),
            themeTransitionDurationMs = (prefs[Keys.THEME_TRANSITION_DURATION_MS] ?: 1000).coerceIn(0, 3000),
            flipToDismissEnabled = prefs[Keys.FLIP_TO_DISMISS_ENABLED] ?: true
        )
    }

    suspend fun setUse24HourFormat(value: Boolean) {
        context.alarmPrefsDataStore.edit { it[Keys.USE_24H] = value }
    }

    suspend fun setWeekStartsOnMonday(value: Boolean) {
        context.alarmPrefsDataStore.edit { it[Keys.WEEK_STARTS_MONDAY] = value }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.alarmPrefsDataStore.edit { it[Keys.DEFAULT_SNOOZE_MIN] = minutes }
    }

    suspend fun setDefaultFadeInSeconds(seconds: Int) {
        context.alarmPrefsDataStore.edit { it[Keys.DEFAULT_FADE_IN_SEC] = seconds }
    }

    suspend fun setDefaultVibrationPattern(pattern: VibrationPattern) {
        context.alarmPrefsDataStore.edit { it[Keys.DEFAULT_VIB_PATTERN] = pattern.name }
    }

    suspend fun setVolumeButtonAction(action: VolumeButtonAction) {
        context.alarmPrefsDataStore.edit { it[Keys.VOLUME_BTN_ACTION] = action.name }
    }

    suspend fun setShowUpcomingNotification(value: Boolean) {
        context.alarmPrefsDataStore.edit { it[Keys.SHOW_UPCOMING_NOTIF] = value }
    }

    suspend fun setSwipeThresholdPercent(percent: Int) {
        context.alarmPrefsDataStore.edit { it[Keys.SWIPE_THRESHOLD_PERCENT] = percent.coerceIn(30, 95) }
    }

    suspend fun setPrimaryTextColorHex(hex: String) {
        val normalized = normalizeHexColor(hex) ?: DefaultTextPrimaryHex
        context.alarmPrefsDataStore.edit { it[Keys.PRIMARY_TEXT_COLOR_HEX] = normalized }
    }

    suspend fun setCustomTextColorHex(hex: String) {
        val normalized = normalizeHexColor(hex) ?: return
        context.alarmPrefsDataStore.edit {
            it[Keys.CUSTOM_TEXT_COLOR_HEX] = normalized
            it[Keys.PRIMARY_TEXT_COLOR_HEX] = normalized
        }
    }

    suspend fun setDefaultRingtone(uri: String, title: String, source: RingtoneSource) {
        context.alarmPrefsDataStore.edit {
            it[Keys.DEFAULT_RINGTONE_URI] = uri
            it[Keys.DEFAULT_RINGTONE_TITLE] = title.ifBlank { "預設鬧鐘鈴聲" }
            it[Keys.DEFAULT_RINGTONE_SOURCE] = source.name
        }
    }

    suspend fun setLightModeDurationMinutes(minutes: Int) {
        context.alarmPrefsDataStore.edit {
            it[Keys.LIGHT_MODE_DURATION_MIN] = minutes.coerceIn(1, 60)
        }
    }

    suspend fun setThemeTransitionDurationMs(durationMs: Int) {
        context.alarmPrefsDataStore.edit {
            it[Keys.THEME_TRANSITION_DURATION_MS] = durationMs.coerceIn(0, 3000)
        }
    }

    suspend fun setFlipToDismissEnabled(value: Boolean) {
        context.alarmPrefsDataStore.edit {
            it[Keys.FLIP_TO_DISMISS_ENABLED] = value
        }
    }
}
