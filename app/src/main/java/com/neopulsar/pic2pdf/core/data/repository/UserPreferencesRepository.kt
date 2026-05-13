package com.neopulsar.pic2pdf.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.neopulsar.pic2pdf.core.model.Theme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Create a DataStore instance, tied to the application's lifecycle
private val Context.dataStore: DataStore<Preferences> by
        preferencesDataStore(name = "user_preferences")

class UserPreferencesRepository(private val context: Context) {
    // Define a key for storing the theme preference as a String
    private object PreferencesKeys {
        val THEME = stringPreferencesKey("theme_preference")
        val LANGUAGE = stringPreferencesKey("language_preference")
    }

    /**
     * A Flow that emits the user's currently selected theme. It reads the string from DataStore and
     * maps it to our Theme enum. If no preference is set, it defaults to Theme.SYSTEM.
     */
    val userTheme: Flow<Theme> =
            context.dataStore.data.map { preferences ->
                Theme.valueOf(preferences[PreferencesKeys.THEME] ?: Theme.SYSTEM.name)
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
}
