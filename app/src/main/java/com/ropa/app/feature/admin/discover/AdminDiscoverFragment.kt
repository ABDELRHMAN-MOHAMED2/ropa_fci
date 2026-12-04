package com.ropa.app.feature.admin.discover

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
import androidx.recyclerview.widget.GridLayoutManager
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentAdminDiscoverBinding
import com.ropa.app.feature.common.ProductCardAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Discover (flows 13:3970 / 13:4031). */
@AndroidEntryPoint
class AdminDiscoverFragment : Fragment() {

    private var _binding: FragmentAdminDiscoverBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminDiscoverViewModel by viewModels()
    private val adapter by lazy {
        ProductCardAdapter(
            onProductClick = { viewModel.onProductClick(it.id) },
            onFavoriteClick = { viewModel.onFavoriteClick(it) },
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminDiscoverBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerProducts.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminDiscoverViewModel.Event.OpenProduct ->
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

    private fun render(state: AdminDiscoverViewModel.State) {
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

        adapter.favoriteIds = state.favoriteIds
        adapter.submitList((state.ui as? UiState.Success)?.data.orEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
