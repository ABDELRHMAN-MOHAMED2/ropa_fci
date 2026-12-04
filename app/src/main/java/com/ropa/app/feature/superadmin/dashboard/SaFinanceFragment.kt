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
import com.ropa.app.core.util.EgpFormatter
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentSaListBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Finance & payouts (flows 44:651 / 47:1413 / 47:1464 / 47:1518). */
@AndroidEntryPoint
class SaFinanceFragment : Fragment() {

    private var _binding: FragmentSaListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaFinanceViewModel by viewModels()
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
        binding.textAppBarTitle.setText(R.string.sa_finance)
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.textNote.setText(R.string.sa_finance_subscriptions)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
            }
        }
    }

    private fun render(state: SaFinanceViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val currency = getString(R.string.currency_egp)
        val arabic = java.util.Locale.getDefault().language == "ar"
        binding.textSummary.text = listOf(
            getString(R.string.sa_finance_gmv) + ": " +
                EgpFormatter.format(state.gmv, currency, arabic),
            getString(R.string.sa_finance_profit) + ": " +
                EgpFormatter.format(state.profit, currency, arabic),
            getString(R.string.sa_finance_payouts) + ": " +
                EgpFormatter.format(state.payouts, currency, arabic),
        ).joinToString("\n")

        val rows = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        binding.textEmpty.setText(R.string.sa_brands_empty)
        adapter.submitList(rows)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
