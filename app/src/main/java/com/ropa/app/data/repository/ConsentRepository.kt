package com.ropa.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Privacy choice for analytics (Phase 5). `null` means the user has not
 * answered yet; nothing is collected until they explicitly opt in.
 */
interface ConsentRepository {
    /** True only after an explicit opt-in. */
    val analyticsGranted: Flow<Boolean>

    /** True once the user has accepted or declined. */
    val hasAnswered: Flow<Boolean>

    suspend fun setAnalyticsConsent(granted: Boolean)
}

@Singleton
class ConsentRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : ConsentRepository {

    override val analyticsGranted: Flow<Boolean> =
        dataStore.data.map { it[KEY_GRANTED] ?: false }

    override val hasAnswered: Flow<Boolean> =
        dataStore.data.map { it[KEY_ASKED] ?: false }

    override suspend fun setAnalyticsConsent(granted: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_GRANTED] = granted
            prefs[KEY_ASKED] = true
        }
    }

    private companion object {
        val KEY_GRANTED = booleanPreferencesKey("consent_analytics_granted")
        val KEY_ASKED = booleanPreferencesKey("consent_analytics_asked")
    }
}
