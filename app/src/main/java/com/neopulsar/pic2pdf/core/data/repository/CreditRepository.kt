package com.neopulsar.pic2pdf.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import java.util.Calendar
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.creditDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_credits")

const val DEFAULT_DAILY_CREDITS = 10

@Singleton
class CreditRepository @Inject constructor(
    context: Context
) {
    private val dataStore = context.creditDataStore

    private object PreferencesKeys {
        val CREDITS = intPreferencesKey("credits_balance")
        val TOTAL_PDFS_GENERATED = intPreferencesKey("total_pdfs_generated")
        val LAST_RESET_DAY = intPreferencesKey("last_reset_day_of_year")
        val LAST_RESET_YEAR = intPreferencesKey("last_reset_year")
    }

    val creditBalance: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.CREDITS] ?: DEFAULT_DAILY_CREDITS
    }

    suspend fun addCredits(amount: Int) {
        dataStore.edit { preferences ->
            val currentCredits = preferences[PreferencesKeys.CREDITS] ?: DEFAULT_DAILY_CREDITS
            preferences[PreferencesKeys.CREDITS] = currentCredits + amount
        }
    }

    suspend fun useCredit() {
        dataStore.edit { preferences ->
            val currentCredits = preferences[PreferencesKeys.CREDITS] ?: DEFAULT_DAILY_CREDITS
            if (currentCredits > 0) {
                preferences[PreferencesKeys.CREDITS] = currentCredits - 1
            }
        }
    }

    suspend fun resetToDefault() {
        val cal = Calendar.getInstance()
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.CREDITS] = DEFAULT_DAILY_CREDITS
            preferences[PreferencesKeys.LAST_RESET_DAY] = cal.get(Calendar.DAY_OF_YEAR)
            preferences[PreferencesKeys.LAST_RESET_YEAR] = cal.get(Calendar.YEAR)
        }
    }

    suspend fun resetIfNewDay() {
        val prefs = dataStore.data.first()
        val today = Calendar.getInstance()
        val lastDay = prefs[PreferencesKeys.LAST_RESET_DAY] ?: -1
        val lastYear = prefs[PreferencesKeys.LAST_RESET_YEAR] ?: -1
        if (today.get(Calendar.DAY_OF_YEAR) != lastDay || today.get(Calendar.YEAR) != lastYear) {
            resetToDefault()
        }
    }

    suspend fun incrementPdfCount(): Int {
        var newCount = 0
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.TOTAL_PDFS_GENERATED] ?: 0
            newCount = current + 1
            preferences[PreferencesKeys.TOTAL_PDFS_GENERATED] = newCount
        }
        return newCount
    }
}
