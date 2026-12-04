package com.ropa.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.data.repository.StyleProfile
import com.ropa.app.data.repository.StyleProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Style survey logic (screen 05, node 115:411): two steps of preferences
 * that personalise the Home feed (feature 2). Saving marks onboarding as
 * complete and closes the onboarding stack.
 */
@HiltViewModel
class StyleSurveyViewModel @Inject constructor(
    private val styleProfileRepository: StyleProfileRepository,
) : ViewModel() {

    data class State(
        val step: Int = 1,
        val totalSteps: Int = 2,
        val gender: String = GENDER_UNISEX,
        val styles: Set<String> = emptySet(),
        val budget: String = "",
        val categories: Set<String> = emptySet(),
        val saving: Boolean = false,
    )

    sealed interface Event {
        data object Finish : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    fun setGender(value: String) = _state.update { it.copy(gender = value) }

    fun toggleStyle(tag: String, checked: Boolean) = _state.update { s ->
        s.copy(styles = if (checked) s.styles + tag else s.styles - tag)
    }

    fun setBudget(tag: String) = _state.update { it.copy(budget = tag) }

    fun toggleCategory(tag: String, checked: Boolean) = _state.update { s ->
        s.copy(categories = if (checked) s.categories + tag else s.categories - tag)
    }

    fun nextStep() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(it.totalSteps)) }

    fun finish() {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val s = _state.value
            styleProfileRepository.save(
                StyleProfile(
                    onboarded = true,
                    gender = s.gender,
                    styles = s.styles,
                    budget = s.budget,
                    categories = s.categories,
                ),
            )
            _events.tryEmit(Event.Finish)
        }
    }

    private companion object {
        const val GENDER_UNISEX = "unisex"
    }
}
