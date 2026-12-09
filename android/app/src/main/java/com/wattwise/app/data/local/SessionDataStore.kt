package com.wattwise.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wattWiseDataStore: DataStore<Preferences> by preferencesDataStore(name = "wattwise_session")

class SessionDataStore(private val context: Context) {
    private object Keys {
        val LOGGED_IN_OWNER_ID = longPreferencesKey("logged_in_owner_id")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val isLoggedIn: Flow<Boolean> = context.wattWiseDataStore.data.map { prefs ->
        prefs[Keys.IS_LOGGED_IN] ?: false
    }

    val loggedInOwnerId: Flow<Long?> = context.wattWiseDataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN_OWNER_ID]
    }

    val hasCompletedOnboarding: Flow<Boolean> = context.wattWiseDataStore.data.map { prefs ->
        prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
    }

    suspend fun setSession(ownerId: Long) {
        context.wattWiseDataStore.edit { prefs ->
            prefs[Keys.LOGGED_IN_OWNER_ID] = ownerId
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
        }
    }

    suspend fun clearSession() {
        context.wattWiseDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
        }
    }
}
