package com.ropa.app.feature.placeholder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.session.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Backs the temporary start screens of the three role graphs.
 * Phase 2 (user), Phase 3 (admin) and Phase 4 (super admin) replace these
 * with the real destinations from the flows board.
 */
@HiltViewModel
class PlaceholderViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val session = authRepository.session
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }
}
