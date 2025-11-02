package com.neopulsar.pic2pdf.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    }

    /**
     * A flow that emits the user's current credit balance.
     * Defaults to the standard daily amount if not yet set.
     */
    val creditBalance: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.CREDITS] ?: DEFAULT_DAILY_CREDITS
    }

    /**
     * Adds a specified amount of credits to the user's balance.
     */
    suspend fun addCredits(amount: Int) {
        dataStore.edit { preferences ->
            val currentCredits = preferences[PreferencesKeys.CREDITS] ?: DEFAULT_DAILY_CREDITS
            preferences[PreferencesKeys.CREDITS] = currentCredits + amount
        }
    }

    /**
     * Decrements the user's credit balance by one.
     */
    suspend fun useCredit() {
        dataStore.edit { preferences ->
            val currentCredits = preferences[PreferencesKeys.CREDITS] ?: DEFAULT_DAILY_CREDITS
            if (currentCredits > 0) {
                preferences[PreferencesKeys.CREDITS] = currentCredits - 1
            }
        }
    }
}