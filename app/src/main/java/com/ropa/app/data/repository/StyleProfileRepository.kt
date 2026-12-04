package com.ropa.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Style onboarding survey (feature 2) + "seen onboarding" flag.
 * Stored in DataStore - tiny, synchronous reads, no schema.
 */
data class StyleProfile(
    val onboarded: Boolean = false,
    val gender: String = "unisex",          // men | women | unisex
    val styles: Set<String> = emptySet(),   // casual, street, minimal, ...
    val budget: String = "",                // under_500 | 500_1500 | ...
    val categories: Set<String> = emptySet(),
)

interface StyleProfileRepository {

    val profile: Flow<StyleProfile>

    suspend fun save(profile: StyleProfile)

    suspend fun markOnboarded()
}

@Singleton
class StyleProfileRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : StyleProfileRepository {

    private object Keys {
        val ONBOARDED = booleanPreferencesKey("style_onboarded")
        val GENDER = stringPreferencesKey("style_gender")
        val STYLES = stringSetPreferencesKey("style_styles")
        val BUDGET = stringPreferencesKey("style_budget")
        val CATEGORIES = stringSetPreferencesKey("style_categories")
    }

    override val profile: Flow<StyleProfile> = dataStore.data.map { p ->
        StyleProfile(
            onboarded = p[Keys.ONBOARDED] ?: false,
            gender = p[Keys.GENDER] ?: "unisex",
            styles = p[Keys.STYLES] ?: emptySet(),
            budget = p[Keys.BUDGET] ?: "",
            categories = p[Keys.CATEGORIES] ?: emptySet(),
        )
    }

    override suspend fun save(profile: StyleProfile) {
        dataStore.edit { p ->
            p[Keys.ONBOARDED] = true
            p[Keys.GENDER] = profile.gender
            p[Keys.STYLES] = profile.styles
            p[Keys.BUDGET] = profile.budget
            p[Keys.CATEGORIES] = profile.categories
        }
    }

    override suspend fun markOnboarded() {
        dataStore.edit { it[Keys.ONBOARDED] = true }
    }
}
