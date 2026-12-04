package com.ropa.app.feature.superadmin.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentSaListBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** AI & usage analytics (flows 44:645 / 47:1050 / 47:1654). */
@AndroidEntryPoint
class SaAiUsageFragment : Fragment() {

    private var _binding: FragmentSaListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaAiUsageViewModel by viewModels()
    private val adapter = SaRowAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.textAppBarTitle.setText(R.string.sa_ai_usage)
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.textNote.setText(R.string.sa_ai_logs)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
            }
        }
    }

    private fun render(state: SaAiUsageViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        binding.textSummary.text = listOf(
            getString(R.string.sa_ai_tier_quotas),
            getString(R.string.sa_ai_attempts, state.total),
        ).joinToString("\n\n")
        val rows = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        binding.textEmpty.setText(R.string.state_empty_desc)
        adapter.submitList(rows)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
