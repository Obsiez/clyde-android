package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.clydePrefsDataStore by preferencesDataStore(name = "clyde_preferences")

const val DEFAULT_DASHBOARD_ORDER = "daily_pulse,insights,tag_intelligence,priority_receivables,today"

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val PALETTE = stringPreferencesKey("palette")
        val INTENSITY = floatPreferencesKey("theme_intensity")
        val FONT_PAIRING = stringPreferencesKey("font_pairing")
        val LANGUAGE = stringPreferencesKey("language")
        val NUMBER_LOCALE = stringPreferencesKey("number_locale")
        val CURRENCY = stringPreferencesKey("currency")
        val TRANSPARENT_POPUPS = booleanPreferencesKey("transparent_popups")
        val SHOW_REMINDERS = booleanPreferencesKey("show_reminders")
        val SHOW_TAG_CHART = booleanPreferencesKey("show_tag_chart")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_PROFILE = stringPreferencesKey("sound_profile")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val SWIPE_GESTURES = booleanPreferencesKey("swipe_gestures")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val CUSTOM_KEYPAD = booleanPreferencesKey("custom_keypad")
        val AUTO_MERGE = booleanPreferencesKey("auto_merge")
        val KEEP_COUNT = intPreferencesKey("keep_count")
        val DAILY_REMINDER = stringPreferencesKey("daily_reminder")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val DASHBOARD_ORDER = stringPreferencesKey("dashboard_order")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = stringPreferencesKey("weather_lat")
        val WEATHER_LON = stringPreferencesKey("weather_lon")
    }

    val preferences: Flow<AppPreferences> = context.clydePrefsDataStore.data.map { p ->
        AppPreferences(
            darkMode = p[Keys.DARK_MODE] ?: false,
            paletteKey = p[Keys.PALETTE] ?: "monolith",
            themeIntensity = p[Keys.INTENSITY] ?: 0.85f,
            fontPairing = p[Keys.FONT_PAIRING] ?: "studio",
            language = p[Keys.LANGUAGE] ?: "en",
            numberLocale = p[Keys.NUMBER_LOCALE] ?: "en-US",
            currencyCode = p[Keys.CURRENCY] ?: "USD",
            transparentPopups = p[Keys.TRANSPARENT_POPUPS] ?: false,
            showUpcomingReminders = p[Keys.SHOW_REMINDERS] ?: true,
            showTagChart = p[Keys.SHOW_TAG_CHART] ?: true,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
            soundProfile = p[Keys.SOUND_PROFILE] ?: "studio",
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            hapticIntensity = p[Keys.HAPTIC_INTENSITY] ?: 0.7f,
            swipeGestures = p[Keys.SWIPE_GESTURES] ?: true,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            customKeypad = p[Keys.CUSTOM_KEYPAD] ?: true,
            autoMergeStatements = p[Keys.AUTO_MERGE] ?: false,
            statementKeepCount = p[Keys.KEEP_COUNT] ?: 50,
            dailyReminderTime = p[Keys.DAILY_REMINDER] ?: "21:00",
            dailyReminderEnabled = p[Keys.DAILY_REMINDER_ENABLED] ?: false,
            dailyReminderHour = p[Keys.DAILY_REMINDER_HOUR] ?: 21,
            dailyReminderMinute = p[Keys.DAILY_REMINDER_MINUTE] ?: 0,
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
            dashboardOrder = p[Keys.DASHBOARD_ORDER] ?: DEFAULT_DASHBOARD_ORDER
        )
    }

    val savedLocation: Flow<Triple<String, Double, Double>> = context.clydePrefsDataStore.data.map { p ->
        Triple(
            p[Keys.WEATHER_CITY] ?: "Dhaka",
            p[Keys.WEATHER_LAT]?.toDoubleOrNull() ?: 23.8103,
            p[Keys.WEATHER_LON]?.toDoubleOrNull() ?: 90.4125
        )
    }

    suspend fun saveLocation(city: String, lat: Double, lon: Double) {
        context.clydePrefsDataStore.edit { p ->
            p[Keys.WEATHER_CITY] = city
            p[Keys.WEATHER_LAT] = lat.toString()
            p[Keys.WEATHER_LON] = lon.toString()
        }
    }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        context.clydePrefsDataStore.edit { p ->
            val current = AppPreferences(
                darkMode = p[Keys.DARK_MODE] ?: false,
                paletteKey = p[Keys.PALETTE] ?: "monolith",
                themeIntensity = p[Keys.INTENSITY] ?: 0.85f,
                fontPairing = p[Keys.FONT_PAIRING] ?: "studio",
                language = p[Keys.LANGUAGE] ?: "en",
                numberLocale = p[Keys.NUMBER_LOCALE] ?: "en-US",
                currencyCode = p[Keys.CURRENCY] ?: "USD",
                transparentPopups = p[Keys.TRANSPARENT_POPUPS] ?: false,
                showUpcomingReminders = p[Keys.SHOW_REMINDERS] ?: true,
                showTagChart = p[Keys.SHOW_TAG_CHART] ?: true,
                soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
                soundProfile = p[Keys.SOUND_PROFILE] ?: "studio",
                hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
                hapticIntensity = p[Keys.HAPTIC_INTENSITY] ?: 0.7f,
                swipeGestures = p[Keys.SWIPE_GESTURES] ?: true,
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                customKeypad = p[Keys.CUSTOM_KEYPAD] ?: true,
                autoMergeStatements = p[Keys.AUTO_MERGE] ?: false,
                statementKeepCount = p[Keys.KEEP_COUNT] ?: 50,
                dailyReminderTime = p[Keys.DAILY_REMINDER] ?: "21:00",
                dailyReminderEnabled = p[Keys.DAILY_REMINDER_ENABLED] ?: false,
                dailyReminderHour = p[Keys.DAILY_REMINDER_HOUR] ?: 21,
                dailyReminderMinute = p[Keys.DAILY_REMINDER_MINUTE] ?: 0,
                biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
                dashboardOrder = p[Keys.DASHBOARD_ORDER] ?: DEFAULT_DASHBOARD_ORDER
            )
            val next = transform(current)
            p[Keys.DARK_MODE] = next.darkMode
            p[Keys.PALETTE] = next.paletteKey
            p[Keys.INTENSITY] = next.themeIntensity
            p[Keys.FONT_PAIRING] = next.fontPairing
            p[Keys.LANGUAGE] = next.language
            p[Keys.NUMBER_LOCALE] = next.numberLocale
            p[Keys.CURRENCY] = next.currencyCode
            p[Keys.TRANSPARENT_POPUPS] = next.transparentPopups
            p[Keys.SHOW_REMINDERS] = next.showUpcomingReminders
            p[Keys.SHOW_TAG_CHART] = next.showTagChart
            p[Keys.SOUND_ENABLED] = next.soundEnabled
            p[Keys.SOUND_PROFILE] = next.soundProfile
            p[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
            p[Keys.HAPTIC_INTENSITY] = next.hapticIntensity
            p[Keys.SWIPE_GESTURES] = next.swipeGestures
            p[Keys.REDUCED_MOTION] = next.reducedMotion
            p[Keys.CUSTOM_KEYPAD] = next.customKeypad
            p[Keys.AUTO_MERGE] = next.autoMergeStatements
            p[Keys.KEEP_COUNT] = next.statementKeepCount
            p[Keys.DAILY_REMINDER] = next.dailyReminderTime
            p[Keys.DAILY_REMINDER_ENABLED] = next.dailyReminderEnabled
            p[Keys.DAILY_REMINDER_HOUR] = next.dailyReminderHour
            p[Keys.DAILY_REMINDER_MINUTE] = next.dailyReminderMinute
            p[Keys.BIOMETRIC_ENABLED] = next.biometricEnabled
            p[Keys.DASHBOARD_ORDER] = next.dashboardOrder
        }
    }
}
