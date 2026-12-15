package com.np.process.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

private const val PREFERENCES_STORE_NAME = "process_preferences"

val Context.processPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_STORE_NAME,
)

internal object ProcessPreferenceKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PINNED_SCREEN_IDS = stringPreferencesKey("pinned_screen_ids")
    val DASHBOARD_PROMOTED = booleanPreferencesKey("dashboard_screen_one_promoted")
    val SCRATCHPAD_PROMOTED = booleanPreferencesKey("scratchpad_bottom_bar_promoted")
    val MOVEMENT_WEEKLY_RUN_TARGET = intPreferencesKey("movement_weekly_run_target")
    val HOBBIES_SEEDED = booleanPreferencesKey("hobbies_seeded")
    val HOBBY_MUSIC_DAYS = stringPreferencesKey("hobby_schedule_music")
    val HOBBY_ART_DAYS = stringPreferencesKey("hobby_schedule_art")
    val FINANCES_CURRENCY_CODE = stringPreferencesKey("finances_currency_code")
    val FINANCES_MONTHLY_ESSENTIALS = doublePreferencesKey("finances_monthly_essentials")
    val FINANCES_FI_TARGET = doublePreferencesKey("finances_fi_target")

    const val NAV_ID_DELIMITER = "|"
    const val HOBBY_DAYS_DELIMITER = ","
}
