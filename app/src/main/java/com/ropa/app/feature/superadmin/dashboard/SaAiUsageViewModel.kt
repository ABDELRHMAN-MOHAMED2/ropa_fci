package com.ropa.app.feature.superadmin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.AiUsageEntity
import com.ropa.app.data.repository.AiQuotaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** AI usage analytics (flows 44:645 / 47:1050 / 47:1654 / 47:1703). */
@HiltViewModel
class SaAiUsageViewModel @Inject constructor(
    aiQuotaRepository: AiQuotaRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<SaRow>> = UiState.Success(emptyList()),
        val total: Int = 0,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            aiQuotaRepository.observePlatformAttempts()
                .map { usage: List<AiUsageEntity> -> usage.sortedByDescending { it.monthKey } }
                .collect { usage ->
                    _state.update {
                        it.copy(
                            ui = UiState.Success(usage.map { row ->
                                SaRow(
                                    id = row.monthKey,
                                    title = row.monthKey,
                                    subtitle = row.attempts.toString(),
                                )
                            }),
                            total = usage.sumOf { row -> row.attempts },
                        )
                    }
                }
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
