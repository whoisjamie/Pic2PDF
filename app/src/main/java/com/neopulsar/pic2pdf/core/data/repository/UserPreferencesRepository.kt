package com.neopulsar.pic2pdf.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.neopulsar.pic2pdf.core.model.Theme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Create a DataStore instance, tied to the application's lifecycle
private val Context.dataStore: DataStore<Preferences> by
        preferencesDataStore(name = "user_preferences")

interface SortOrderPreferences {
    val sortOrder: Flow<String>
    suspend fun setSortOrder(sortOrder: String)
}

class UserPreferencesRepository(private val context: Context) : SortOrderPreferences {
    private object PreferencesKeys {
        val THEME = stringPreferencesKey("theme_preference")
        val LANGUAGE = stringPreferencesKey("language_preference")
        val SORT_ORDER = stringPreferencesKey("sort_order_preference")
        val TRIAL_START_TIME = longPreferencesKey("trial_start_time")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    private val trialDurationMs = 7L * 24 * 60 * 60 * 1000L

    /** Emits true while the 7-day trial is active. */
    val isInTrial: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val startTime = prefs[PreferencesKeys.TRIAL_START_TIME] ?: return@map false
        System.currentTimeMillis() - startTime < trialDurationMs
    }

    /** Emits true if the trial has never been started. */
    val isTrialAvailable: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[PreferencesKeys.TRIAL_START_TIME] == null
    }

    /** Starts the free trial (idempotent — only records the first call). */
    suspend fun startTrial() {
        context.dataStore.edit { prefs ->
            if (prefs[PreferencesKeys.TRIAL_START_TIME] == null) {
                prefs[PreferencesKeys.TRIAL_START_TIME] = System.currentTimeMillis()
            }
        }
    }

    /**
     * A Flow that emits the user's currently selected theme. It reads the string from DataStore and
     * maps it to our Theme enum. If no preference is set, it defaults to Theme.SYSTEM.
     */
    val userTheme: Flow<Theme> =
            context.dataStore.data.map { preferences ->
                runCatching {
                    Theme.valueOf(preferences[PreferencesKeys.THEME] ?: Theme.SYSTEM.name)
                }.getOrDefault(Theme.SYSTEM)
            }

    /** Saves the user's selected theme preference to DataStore. */
    suspend fun setTheme(theme: Theme) {
        context.dataStore.edit { preferences -> preferences[PreferencesKeys.THEME] = theme.name }
    }

    /**
     * A Flow that emits the user's currently selected language. Defaults to an empty string (system
     * default).
     */
    val userLanguage: Flow<String> =
            context.dataStore.data.map { preferences ->
                preferences[PreferencesKeys.LANGUAGE] ?: ""
            }

    /** Saves the user's selected language preference to DataStore. */
    suspend fun setLanguage(language: String) {
        context.dataStore.edit { preferences -> preferences[PreferencesKeys.LANGUAGE] = language }
    }

    override val sortOrder: Flow<String> =
            context.dataStore.data.map { preferences ->
                preferences[PreferencesKeys.SORT_ORDER] ?: "DATE_DESC"
            }

    override suspend fun setSortOrder(sortOrder: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SORT_ORDER] = sortOrder
        }
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[PreferencesKeys.ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted() {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.ONBOARDING_COMPLETED] = true
        }
    }
}
