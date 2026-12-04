package com.ropa.app.feature.superadmin.brands

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Add brand (flows 34:5776 / 35:6427): demo credentials, then KYC review. */
@HiltViewModel
class SaAddBrandViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    data class State(
        val name: String = "",
        val city: String = "",
        val email: String = "",
        val bio: String = "",
        val nameError: UiMessage? = null,
        val emailError: UiMessage? = null,
        val generatedEmail: String = "",
        val generatedPassword: String = "",
        val saving: Boolean = false,
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data object Saved : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        val password = UUID.randomUUID().toString().take(8)
        _state.update {
            it.copy(
                generatedEmail = "brand-${password.lowercase()}@ropa.com",
                generatedPassword = password,
            )
        }
    }

    fun onName(value: String) = _state.update { it.copy(name = value, nameError = null) }
    fun onCity(value: String) = _state.update { it.copy(city = value) }
    fun onEmail(value: String) = _state.update { it.copy(email = value, emailError = null) }
    fun onBio(value: String) = _state.update { it.copy(bio = value) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val nameError = if (s.name.isBlank()) {
            UiMessage.res(com.ropa.app.R.string.error_name_required)
        } else null
        val emailError = com.ropa.app.core.util.Validators.email(s.email)
        if (nameError != null || emailError != null) {
            _state.update { it.copy(nameError = nameError, emailError = emailError) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            catalogRepository.saveBrand(
                BrandEntity(
                    id = UUID.randomUUID().toString(),
                    name = s.name.trim(),
                    nameEn = s.name.trim(),
                    bio = s.bio.takeIf { it.isNotBlank() },
                    city = s.city.takeIf { it.isNotBlank() },
                    email = s.email.trim(),
                    isApproved = false,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            _state.update { it.copy(saving = false) }
            _events.tryEmit(
                Event.Message(UiMessage.res(com.ropa.app.R.string.sa_brand_created_pending)),
            )
            _events.tryEmit(Event.Saved)
        }
    }
}
