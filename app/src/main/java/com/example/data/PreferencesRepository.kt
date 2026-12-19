package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.CityOption
import com.example.model.NotificationPreferences
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.yaqeenDataStore: DataStore<Preferences> by preferencesDataStore(name = "yaqeen_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CITY_ID = stringPreferencesKey("city_id")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_HOURS = doublePreferencesKey("timezone_hours")

        // 6 Notification Types
        val NOTIF_PERSISTENT = booleanPreferencesKey("notif_persistent")
        val NOTIF_PRE_PRAYER_VOICE = booleanPreferencesKey("notif_pre_prayer_voice")
        val NOTIF_PRE_PRAYER_MINUTES = intPreferencesKey("notif_pre_prayer_minutes")
        val NOTIF_ADHAN = booleanPreferencesKey("notif_adhan")
        val NOTIF_FAJR_PHRASE = booleanPreferencesKey("notif_fajr_phrase")
        val NOTIF_SALAWAT = booleanPreferencesKey("notif_salawat")
        val NOTIF_SALAWAT_INTERVAL = intPreferencesKey("notif_salawat_interval")
        val NOTIF_IQAMAH = booleanPreferencesKey("notif_iqamah")
        val NOTIF_IQAMAH_DELAY = intPreferencesKey("notif_iqamah_delay")
        val NOTIF_ADHKAR_ME = booleanPreferencesKey("notif_adhkar_morning_evening")
        val NOTIF_ADHKAR_POST_PRAYER = booleanPreferencesKey("notif_adhkar_post_prayer")

        // Local guest dhikr progress serialized safely via simple key-value string entries
        val GUEST_COUNTS = stringPreferencesKey("guest_dhikr_counts")
    }

    val languageFlow: Flow<AppLanguage> = context.yaqeenDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val themeModeFlow: Flow<ThemeMode> = context.yaqeenDataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val selectedCityFlow: Flow<CityOption> = context.yaqeenDataStore.data.map { prefs ->
        val defaultCity = DefaultIslamicContent.cities.first()
        CityOption(
            id = prefs[Keys.CITY_ID] ?: defaultCity.id,
            nameAr = prefs[Keys.CITY_NAME] ?: defaultCity.nameAr,
            nameEn = prefs[Keys.CITY_NAME] ?: defaultCity.nameEn,
            countryAr = "",
            countryEn = "",
            latitude = prefs[Keys.LATITUDE] ?: defaultCity.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: defaultCity.longitude,
            timezoneHours = prefs[Keys.TIMEZONE_HOURS] ?: defaultCity.timezoneHours
        )
    }

    val notificationPrefsFlow: Flow<NotificationPreferences> = context.yaqeenDataStore.data.map { prefs ->
        NotificationPreferences(
            persistentEnabled = prefs[Keys.NOTIF_PERSISTENT] ?: false,
            prePrayerVoiceEnabled = prefs[Keys.NOTIF_PRE_PRAYER_VOICE] ?: false,
            prePrayerMinutes = prefs[Keys.NOTIF_PRE_PRAYER_MINUTES] ?: 10,
            adhanEnabled = prefs[Keys.NOTIF_ADHAN] ?: false,
            fajrSpecialPhraseEnabled = prefs[Keys.NOTIF_FAJR_PHRASE] ?: true,
            salawatEnabled = prefs[Keys.NOTIF_SALAWAT] ?: false,
            salawatIntervalMinutes = prefs[Keys.NOTIF_SALAWAT_INTERVAL] ?: 60,
            iqamahEnabled = prefs[Keys.NOTIF_IQAMAH] ?: false,
            iqamahDelayMinutes = prefs[Keys.NOTIF_IQAMAH_DELAY] ?: 15,
            adhkarMorningEveningEnabled = prefs[Keys.NOTIF_ADHKAR_ME] ?: false,
            adhkarPostPrayerEnabled = prefs[Keys.NOTIF_ADHKAR_POST_PRAYER] ?: false
        )
    }

    val guestDhikrCountsFlow: Flow<Map<String, Int>> = context.yaqeenDataStore.data.map { prefs ->
        val raw = prefs[Keys.GUEST_COUNTS] ?: ""
        if (raw.isBlank()) emptyMap()
        else raw.split(";").mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
        }.toMap()
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.yaqeenDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.yaqeenDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setLocation(
        id: String,
        displayName: String,
        latitude: Double,
        longitude: Double,
        timezoneHours: Double
    ) {
        context.yaqeenDataStore.edit {
            it[Keys.CITY_ID] = id
            it[Keys.CITY_NAME] = displayName
            it[Keys.LATITUDE] = latitude
            it[Keys.LONGITUDE] = longitude
            it[Keys.TIMEZONE_HOURS] = timezoneHours
        }
    }

    suspend fun updateNotificationPrefs(transform: (NotificationPreferences) -> NotificationPreferences) {
        context.yaqeenDataStore.edit { prefs ->
            val current = NotificationPreferences(
                persistentEnabled = prefs[Keys.NOTIF_PERSISTENT] ?: false,
                prePrayerVoiceEnabled = prefs[Keys.NOTIF_PRE_PRAYER_VOICE] ?: false,
                prePrayerMinutes = prefs[Keys.NOTIF_PRE_PRAYER_MINUTES] ?: 10,
                adhanEnabled = prefs[Keys.NOTIF_ADHAN] ?: false,
                fajrSpecialPhraseEnabled = prefs[Keys.NOTIF_FAJR_PHRASE] ?: true,
                salawatEnabled = prefs[Keys.NOTIF_SALAWAT] ?: false,
                salawatIntervalMinutes = prefs[Keys.NOTIF_SALAWAT_INTERVAL] ?: 60,
                iqamahEnabled = prefs[Keys.NOTIF_IQAMAH] ?: false,
                iqamahDelayMinutes = prefs[Keys.NOTIF_IQAMAH_DELAY] ?: 15,
                adhkarMorningEveningEnabled = prefs[Keys.NOTIF_ADHKAR_ME] ?: false,
                adhkarPostPrayerEnabled = prefs[Keys.NOTIF_ADHKAR_POST_PRAYER] ?: false
            )
            val updated = transform(current)
            prefs[Keys.NOTIF_PERSISTENT] = updated.persistentEnabled
            prefs[Keys.NOTIF_PRE_PRAYER_VOICE] = updated.prePrayerVoiceEnabled
            prefs[Keys.NOTIF_PRE_PRAYER_MINUTES] = updated.prePrayerMinutes
            prefs[Keys.NOTIF_ADHAN] = updated.adhanEnabled
            prefs[Keys.NOTIF_FAJR_PHRASE] = updated.fajrSpecialPhraseEnabled
            prefs[Keys.NOTIF_SALAWAT] = updated.salawatEnabled
            prefs[Keys.NOTIF_SALAWAT_INTERVAL] = updated.salawatIntervalMinutes
            prefs[Keys.NOTIF_IQAMAH] = updated.iqamahEnabled
            prefs[Keys.NOTIF_IQAMAH_DELAY] = updated.iqamahDelayMinutes
            prefs[Keys.NOTIF_ADHKAR_ME] = updated.adhkarMorningEveningEnabled
            prefs[Keys.NOTIF_ADHKAR_POST_PRAYER] = updated.adhkarPostPrayerEnabled
        }
    }

    suspend fun setGuestDhikrCount(dhikrId: String, count: Int) {
        context.yaqeenDataStore.edit { prefs ->
            val current = (prefs[Keys.GUEST_COUNTS] ?: "")
                .split(";")
                .mapNotNull {
                    val p = it.split("=")
                    if (p.size == 2) p[0] to (p[1].toIntOrNull() ?: 0) else null
                }
                .toMap()
                .toMutableMap()
            current[dhikrId] = count
            prefs[Keys.GUEST_COUNTS] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
        }
    }
}
