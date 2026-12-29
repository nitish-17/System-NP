package com.np.process.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    val PINNED_SCREEN_IDS = stringPreferencesKey("pinned_screen_ids")
    val NEXT_ACTIONS_SCREEN_ONE_PROMOTED = booleanPreferencesKey("next_actions_screen_one_promoted")

    const val NAV_ID_DELIMITER = "|"
}
