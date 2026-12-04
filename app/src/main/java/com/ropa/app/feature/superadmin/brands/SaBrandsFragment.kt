package com.ropa.app.feature.superadmin.brands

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
import com.ropa.app.databinding.FragmentSaBrandsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Brands directory (flows 47:1131 / 35:6456). */
@AndroidEntryPoint
class SaBrandsFragment : Fragment() {

    private var _binding: FragmentSaBrandsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaBrandsViewModel by viewModels()

    private val adapter by lazy {
        SaBrandAdapter(
            onAction = { brand, action -> viewModel.onAction(brand, action) },
            statusLabel = { brand ->
                getString(
                    when {
                        !brand.isApproved -> R.string.sa_brand_pending
                        brand.isSuspended -> R.string.sa_brand_suspended
                        brand.featured -> R.string.sa_brand_featured
                        else -> R.string.sa_brand_active
                    },
                )
            },
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaBrandsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerBrands.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerBrands.adapter = adapter

        binding.btnAdd.setOnClickListener { openAddBrand() }
        binding.btnEmptyAdd.setOnClickListener { openAddBrand() }
        binding.btnRequests.setOnClickListener { findNavController().navigate(R.id.sa_requests) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaBrandsViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            is SaBrandsViewModel.Event.OpenBrand ->
                                findNavController().navigate(
                                    R.id.brand_profile,
                                    bundleOf("brandId" to event.brandId),
                                )
                        }
                    }
                }
            }
        }
    }

    private fun openAddBrand() {
        findNavController().navigate(R.id.sa_add_brand)
    }

    private fun render(state: SaBrandsViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        if (state.isEmpty) {
            binding.contentMain.visibility = View.GONE
            binding.emptyBlock.visibility = View.VISIBLE
            return
        }
        binding.contentMain.visibility = View.VISIBLE
        binding.emptyBlock.visibility = View.GONE
        adapter.submitList((state.ui as? UiState.Success)?.data.orEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
