package com.np.process.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

private const val PREFERENCES_STORE_NAME = "process_preferences"

val Context.processPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_STORE_NAME,
)

internal object ProcessPreferenceKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PROFILE_DOB_EPOCH_DAY = longPreferencesKey("profile_dob_epoch_day")
    val PROFILE_LIFE_EXPECTANCY_YEARS = intPreferencesKey("profile_life_expectancy_years")
    val PROFILE_WEIGHT_KG = doublePreferencesKey("profile_weight_kg")
    val PINNED_SCREEN_IDS = stringPreferencesKey("pinned_screen_ids")
    val DASHBOARD_PROMOTED = booleanPreferencesKey("dashboard_screen_one_promoted")
    val NEXT_ACTIONS_PROMOTED = booleanPreferencesKey("next_actions_bottom_bar_promoted")
    val SCRATCHPAD_PROMOTED = booleanPreferencesKey("scratchpad_bottom_bar_promoted")
    val MOVEMENT_WEEKLY_RUN_TARGET = intPreferencesKey("movement_weekly_run_target")
    val MOVEMENT_WEEKLY_STRENGTH_TARGET = intPreferencesKey("movement_weekly_strength_target")
    val MOVEMENT_WEEKLY_MOBILITY_TARGET = intPreferencesKey("movement_weekly_mobility_target")
    val MOVEMENT_RUNNING_NEXT_ON_EPOCH_DAY = longPreferencesKey("movement_running_next_on_epoch_day")
    val MOVEMENT_STRENGTH_NEXT_ON_EPOCH_DAY = longPreferencesKey("movement_strength_next_on_epoch_day")
    val MOVEMENT_MOBILITY_NEXT_ON_EPOCH_DAY = longPreferencesKey("movement_mobility_next_on_epoch_day")
    val HOBBIES_SEEDED = booleanPreferencesKey("hobbies_seeded")
    val HOBBY_MUSIC_DAYS = stringPreferencesKey("hobby_schedule_music")
    val HOBBY_ART_DAYS = stringPreferencesKey("hobby_schedule_art")
    val FINANCES_CURRENCY_CODE = stringPreferencesKey("finances_currency_code")
    val FINANCES_MONTHLY_ESSENTIALS = doublePreferencesKey("finances_monthly_essentials")
    val FINANCES_FI_TARGET = doublePreferencesKey("finances_fi_target")

    const val NAV_ID_DELIMITER = "|"
    const val HOBBY_DAYS_DELIMITER = ","
}
