package com.ropa.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Invited admins (flow 47:2308). Small, device-local list in DataStore. */
data class AdminInvite(
    val email: String,
    val role: String, // admin | super_admin
    val invitedAt: Long,
)

interface PlatformAdminRepository {
    fun observeInvites(): Flow<List<AdminInvite>>
    suspend fun invite(email: String, role: String)
    suspend fun revoke(email: String)
}

@Singleton
class PlatformAdminRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PlatformAdminRepository {

    override fun observeInvites(): Flow<List<AdminInvite>> =
        dataStore.data.map { prefs ->
            prefs[KEY_INVITES].orEmpty().mapNotNull(::decode).sortedByDescending { it.invitedAt }
        }

    override suspend fun invite(email: String, role: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_INVITES].orEmpty().toMutableSet()
            current.removeAll { it.startsWith("$email|") }
            current.add(encode(AdminInvite(email, role, System.currentTimeMillis())))
            prefs[KEY_INVITES] = current
        }
    }

    override suspend fun revoke(email: String) {
        dataStore.edit { prefs ->
            prefs[KEY_INVITES] = prefs[KEY_INVITES].orEmpty()
                .filterNot { it.startsWith("$email|") }.toSet()
        }
    }

    private fun encode(invite: AdminInvite) =
        "${invite.email}|${invite.role}|${invite.invitedAt}"

    private fun decode(value: String): AdminInvite? {
        val parts = value.split("|")
        return if (parts.size == 3) {
            AdminInvite(parts[0], parts[1], parts[2].toLongOrNull() ?: 0L)
        } else null
    }

    private companion object {
        val KEY_INVITES = stringSetPreferencesKey("platform_admin_invites")
    }
}
