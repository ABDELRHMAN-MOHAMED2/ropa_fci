package com.ropa.app.feature.superadmin.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentSaListBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Product moderation (flows 44:648 / 47:1595 / 47:1570). */
@AndroidEntryPoint
class SaCatalogFragment : Fragment() {

    private var _binding: FragmentSaListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaCatalogViewModel by viewModels()
    private val adapter = SaRowAdapter(
        onAction = { viewModel.approveProduct(it.id) },
        onItemClick = { viewModel.onRowClick(it) },
    )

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
        binding.textAppBarTitle.setText(R.string.sa_catalog)
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.textNote.setText(R.string.sa_banners_promo)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaCatalogViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            is SaCatalogViewModel.Event.OpenProduct ->
                                findNavController().navigate(
                                    R.id.product_detail,
                                    bundleOf("productId" to event.productId),
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SaCatalogViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        binding.textSummary.text = listOf(
            getString(R.string.sa_product_moderation),
            getString(R.string.sa_categories_tags) + ": " +
                state.categories.joinToString(" · ").ifBlank { getString(R.string.state_empty_desc) },
        ).joinToString("\n\n")

        val rows = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        binding.textEmpty.setText(R.string.sa_no_pending_products)
        val approve = getString(R.string.sa_approve)
        adapter.submitList(rows.map { it.copy(actionLabel = approve) })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
