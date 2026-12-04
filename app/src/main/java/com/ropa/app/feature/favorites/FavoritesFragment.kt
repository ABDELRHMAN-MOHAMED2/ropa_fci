package com.ropa.app.feature.favorites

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
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentFavoritesBinding
import com.ropa.app.feature.common.ProductCardAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Favorites tab (Figma 186:3119 / empty 186:3198). */
@AndroidEntryPoint
class FavoritesFragment : Fragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FavoritesViewModel by viewModels()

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
        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerFavorites.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerFavorites.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnExplore.setOnClickListener { viewModel.onExploreClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is FavoritesViewModel.Event.OpenProduct ->
                                findNavController().navigate(
                                    R.id.product_detail,
                                    bundleOf("productId" to event.productId),
                                )
                            FavoritesViewModel.Event.OpenSearch ->
                                findNavController().navigate(R.id.search)
                            FavoritesViewModel.Event.AddedToCart ->
                                Snackbar.make(binding.root, R.string.product_added, Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: FavoritesViewModel.State) {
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

        val products = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textTitle.text = getString(R.string.favorites_title_with_count, products.size)
        adapter.favoriteIds = state.favoriteIds
        adapter.submitList(products)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
