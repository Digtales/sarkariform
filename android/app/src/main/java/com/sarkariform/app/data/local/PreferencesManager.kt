package com.sarkariform.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sarkariform.app.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val STATE = stringPreferencesKey("selected_state")
        val QUALIFICATION = stringPreferencesKey("selected_qualification")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val userProfile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            state = prefs[Keys.STATE] ?: "All-India",
            qualification = prefs[Keys.QUALIFICATION] ?: "12th",
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en"
        )
    }

    suspend fun saveOnboarding(state: String, qualification: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STATE] = state
            prefs[Keys.QUALIFICATION] = qualification
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
        }
    }
}
