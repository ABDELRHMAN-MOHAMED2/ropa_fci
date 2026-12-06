package com.ropa.app.feature.home

import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
import androidx.recyclerview.widget.LinearLayoutManager
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentHomeBinding
import com.ropa.app.feature.common.ProductCardAdapter
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Home feed (screen 08, node 185:1221). Renders app bar, search, promo,
 * categories, bestsellers, the personalised feed and the brand row.
 * All state comes from [HomeViewModel].
 */
@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()

    private val bestsellersAdapter by lazy {
        ProductCardAdapter(
            onProductClick = { viewModel.onProductClick(it.id) },
            onFavoriteClick = { viewModel.onFavoriteClick(it) },
        )
    }
    private val forYouAdapter by lazy {
        ProductCardAdapter(
            onProductClick = { viewModel.onProductClick(it.id) },
            onFavoriteClick = { viewModel.onFavoriteClick(it) },
        )
    }
    private val brandsAdapter by lazy {
        BrandAdapter(onBrandClick = { viewModel.onBrandClick(it.id) })
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupLists()

        binding.inputSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                submitSearch()
                true
            } else {
                false
            }
        }

        binding.btnSearch.setOnClickListener { submitSearch() }

        binding.btnCart.setOnClickListener { viewModel.onCartClick() }
        binding.btnNotifications.setOnClickListener {
            Snackbar.make(binding.root, R.string.feature_soon, Snackbar.LENGTH_SHORT).show()
        }
        binding.btnShopNow.setOnClickListener { viewModel.onSearch("") }
        binding.btnSeeAll.setOnClickListener { viewModel.onSeeAll() }
        binding.btnTakeSurvey.setOnClickListener { viewModel.onTakeSurvey() }

        binding.categoryOffers.setOnClickListener { viewModel.onSearch("") }
        binding.categoryCare.setOnClickListener { viewModel.onSearch("", "care") }
        binding.categoryClothing.setOnClickListener { viewModel.onSearch("", "clothing") }
        binding.categoryBrands.setOnClickListener {
            binding.scrollHome.post {
                binding.scrollHome.smoothScrollTo(0, binding.textBrandsTitle.top)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event -> handle(event) }
                }
            }
        }
    }

    private fun setupLists() {
        binding.recyclerBestsellers.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerBestsellers.adapter = bestsellersAdapter
        binding.recyclerForYou.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerForYou.adapter = forYouAdapter
        binding.recyclerBrands.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recyclerBrands.adapter = brandsAdapter
    }

    private fun render(state: HomeViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val products = (state.ui as? UiState.Success)?.data
        if (state.ui is UiState.Success && products.isNullOrEmpty()) {
            binding.stateful.showEmpty(
                title = com.ropa.app.core.util.UiMessage.res(R.string.home_empty_feed),
                description = com.ropa.app.core.util.UiMessage.res(R.string.home_take_survey),
            )
            return
        }

        bestsellersAdapter.favoriteIds = state.favoriteIds
        bestsellersAdapter.submitList(state.bestsellers)
        forYouAdapter.favoriteIds = state.favoriteIds
        forYouAdapter.submitList(state.forYou)

        binding.textFeedEmpty.visibility =
            if (state.forYou.isEmpty()) View.VISIBLE else View.GONE
        binding.btnTakeSurvey.visibility =
            if (state.hasStyleProfile) View.GONE else View.VISIBLE

        brandsAdapter.submitList(state.brands)
        binding.textBrandsTitle.visibility =
            if (state.brands.isEmpty()) View.GONE else View.VISIBLE

        binding.cartDot.visibility = if (state.cartCount > 0) View.VISIBLE else View.GONE
    }

    private fun handle(event: HomeViewModel.Event) {
        val nav = findNavController()
        when (event) {
            is HomeViewModel.Event.OpenProduct ->
                nav.navigate(R.id.product_detail, bundleOf("productId" to event.productId))
            is HomeViewModel.Event.OpenBrand ->
                nav.navigate(R.id.brand_profile, bundleOf("brandId" to event.brandId))
            HomeViewModel.Event.OpenCart -> nav.navigate(R.id.cart)
            is HomeViewModel.Event.OpenSearch ->
                nav.navigate(
                    R.id.search,
                    bundleOf("query" to event.query, "category" to event.category),
                )
            HomeViewModel.Event.OpenSurvey -> nav.navigate(R.id.style_survey)
            HomeViewModel.Event.OpenOnboarding -> nav.navigate(R.id.onboarding)
            HomeViewModel.Event.RefreshError ->
                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun submitSearch() {
        viewModel.onSearch(binding.inputSearch.text?.toString().orEmpty())
        ViewCompat.getWindowInsetsController(binding.inputSearch)
            ?.hide(WindowInsetsCompat.Type.ime())
        binding.inputSearch.clearFocus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
