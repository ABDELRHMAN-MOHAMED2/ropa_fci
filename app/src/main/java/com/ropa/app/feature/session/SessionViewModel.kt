package com.ropa.app.feature.session

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.ropa.app.R
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.session.Role
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Single router: session + backend role -> navigation graph.
 * (One graph per role, as required; the role itself comes from the backend.)
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val navigationGraph: LiveData<Int> = authRepository.session
        .map { session ->
            when {
                session == null -> R.navigation.nav_graph_auth
                session.role == Role.USER -> R.navigation.nav_graph_user
                session.role == Role.ADMIN -> R.navigation.nav_graph_admin
                else -> R.navigation.nav_graph_super_admin
            }
        }
        .asLiveData()

    val session = authRepository.session.asLiveData()

    /** First session value (used by the splash router). */
    suspend fun sessionValue(): com.ropa.app.data.session.UserSession? =
        authRepository.session.first()

    init {
        // Re-hydrate the OkHttp token provider from DataStore on app start.
        viewModelScope.launch { authRepository.warmUp() }
    }

    fun signOut(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.signOut()
            onDone()
        }
    }
}
