package com.ropa.app.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for "who is signed in" (DataStore preferences).
 * The whole app observes [session] to route between the three nav graphs.
 */
@Singleton
class SessionManager @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    val session: Flow<UserSession?> = dataStore.data.map { prefs ->
        val userId = prefs[KEY_USER_ID]
        if (userId.isNullOrBlank()) {
            null
        } else {
            UserSession(
                userId = userId,
                email = prefs[KEY_EMAIL] ?: "",
                name = prefs[KEY_NAME] ?: "",
                role = Role.fromKey(prefs[KEY_ROLE]),
                accessToken = prefs[KEY_ACCESS] ?: "",
                refreshToken = prefs[KEY_REFRESH] ?: "",
                brandId = prefs[KEY_BRAND_ID],
            )
        }
    }

    val hasOnboarded: Flow<Boolean> = dataStore.data.map { it[KEY_ONBOARDED] ?: false }

    suspend fun save(session: UserSession) {
        dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = session.userId
            prefs[KEY_EMAIL] = session.email
            prefs[KEY_NAME] = session.name
            prefs[KEY_ROLE] = session.role.key
            prefs[KEY_ACCESS] = session.accessToken
            prefs[KEY_REFRESH] = session.refreshToken
            if (session.brandId != null) prefs[KEY_BRAND_ID] = session.brandId
            else prefs.remove(KEY_BRAND_ID)
        }
    }

    suspend fun markOnboarded() {
        dataStore.edit { it[KEY_ONBOARDED] = true }
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_NAME)
            prefs.remove(KEY_ROLE)
            prefs.remove(KEY_ACCESS)
            prefs.remove(KEY_REFRESH)
            prefs.remove(KEY_BRAND_ID)
        }
    }

    companion object {
        private val KEY_USER_ID = stringPreferencesKey("session_user_id")
        private val KEY_EMAIL = stringPreferencesKey("session_email")
        private val KEY_NAME = stringPreferencesKey("session_name")
        private val KEY_ROLE = stringPreferencesKey("session_role")
        private val KEY_ACCESS = stringPreferencesKey("session_access")
        private val KEY_REFRESH = stringPreferencesKey("session_refresh")
        private val KEY_BRAND_ID = stringPreferencesKey("session_brand_id")
        private val KEY_ONBOARDED = booleanPreferencesKey("session_onboarded")
    }
}
