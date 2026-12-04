package com.ropa.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
 * Onboarding pager (screen 02, node 171:1104): 3 pages of copy.
 * Only the page index lives here; "seen onboarding" is persisted by
 * [StyleProfileRepository] when the style survey finishes.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @Suppress("unused") private val styleProfileRepository: StyleProfileRepository,
) : ViewModel() {

    data class State(
        val page: Int = 0,
        val pageCount: Int = PAGE_COUNT,
    ) {
        val isLast: Boolean get() = page == pageCount - 1
    }

    sealed interface Event {
        data object Continue : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    fun next() {
        if (_state.value.isLast) {
            _events.tryEmit(Event.Continue)
        } else {
            _state.update { it.copy(page = it.page + 1) }
        }
    }

    fun skip() {
        _events.tryEmit(Event.Continue)
    }

    private companion object {
        const val PAGE_COUNT = 3
    }
}
