package com.ropa.app.feature.listing

import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.ChipGroup
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentListingBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Search / listing (screen 09, node 185:1402). Renders the query field,
 * category chips, sort row and result rows; all filtering happens in
 * [ListingViewModel].
 */
@AndroidEntryPoint
class ListingFragment : Fragment() {

    private var _binding: FragmentListingBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ListingViewModel by viewModels()

    private val adapter by lazy {
        ProductRowAdapter(
            onProductClick = { viewModel.onProductClick(it.id) },
            onFavoriteClick = { viewModel.onFavoriteClick(it) },
        )
    }

    /** True while the fragment writes chip/query state coming from the VM. */
    private var syncingUi = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentListingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerProducts.adapter = adapter

        binding.inputSearch.doAfterTextChanged { text ->
            if (!syncingUi) viewModel.onQueryChanged(text?.toString().orEmpty())
        }

        binding.chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            if (syncingUi) return@setOnCheckedStateChangeListener
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val tag = binding.chipGroup.findViewById<View>(id)?.tag?.toString().orEmpty()
            viewModel.onCategorySelected(tag)
        }

        binding.btnSearch.setOnClickListener { submitSearch() }
        binding.inputSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                submitSearch()
                true
            } else false
        }

        binding.btnFilter.setOnClickListener { viewModel.onOpenFilters() }
        binding.btnSort.setOnClickListener { showSortDialog() }
        binding.btnCart.setOnClickListener { findNavController().navigate(R.id.cart) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch { viewModel.events.collect { handle(it) } }
            }
        }
    }

    private fun render(state: ListingViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        if (state.ui is UiState.Success && state.resultCount == 0) {
            binding.stateful.showEmpty(
                title = com.ropa.app.core.util.UiMessage.res(
                    if (state.query.isBlank()) R.string.listing_empty_title
                    else R.string.search_empty_title,
                ),
                description = com.ropa.app.core.util.UiMessage.res(
                    if (state.query.isBlank()) R.string.listing_empty_desc
                    else R.string.search_empty_desc,
                ),
            )
        }

        // Query field (only when the user is not typing into it).
        if (binding.inputSearch.text?.toString() != state.query && !binding.inputSearch.isFocused) {
            syncingUi = true
            binding.inputSearch.setText(state.query)
            binding.inputSearch.setSelection(state.query.length)
            syncingUi = false
        }

        // Category chips.
        syncingUi = true
        val chipId = when (state.category) {
            "clothing" -> R.id.chip_clothing
            "care" -> R.id.chip_care
            else -> R.id.chip_all
        }
        if (binding.chipGroup.checkedChipId != chipId) binding.chipGroup.check(chipId)
        syncingUi = false

        binding.textResults.text =
            getString(R.string.listing_results, state.resultCount)

        val sortLabel = when (state.sort) {
            ListingViewModel.Sort.NEWEST -> getString(R.string.sort_newest)
            ListingViewModel.Sort.PRICE_LOW -> getString(R.string.sort_price_low)
            ListingViewModel.Sort.PRICE_HIGH -> getString(R.string.sort_price_high)
            ListingViewModel.Sort.RATING -> getString(R.string.sort_rating)
        }
        binding.btnSort.text = getString(R.string.listing_sort_label, sortLabel)

        binding.filterCount.visibility =
            if (state.filters.activeCount > 0) View.VISIBLE else View.GONE
        if (state.filters.activeCount > 0) {
            binding.filterCount.text = state.filters.activeCount.toString()
        }

        adapter.favoriteIds = state.favoriteIds
        adapter.submitList((state.ui as? UiState.Success)?.data.orEmpty())
    }

    private fun showSortDialog() {
        val options = listOf(
            R.string.sort_newest,
            R.string.sort_price_low,
            R.string.sort_price_high,
            R.string.sort_rating,
        )
        val sorts = listOf(
            ListingViewModel.Sort.NEWEST,
            ListingViewModel.Sort.PRICE_LOW,
            ListingViewModel.Sort.PRICE_HIGH,
            ListingViewModel.Sort.RATING,
        )
        val current = sorts.indexOf(viewModel.state.value.sort)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.filter_title)
            .setSingleChoiceItems(options.map { getString(it) }.toTypedArray(), current) { dialog, which ->
                viewModel.onSortSelected(sorts[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun handle(event: ListingViewModel.Event) {
        when (event) {
            is ListingViewModel.Event.OpenProduct ->
                findNavController().navigate(
                    R.id.product_detail,
                    bundleOf("productId" to event.productId),
                )
            ListingViewModel.Event.OpenFilters ->
                FiltersBottomSheet().show(childFragmentManager, TAG_FILTERS)
        }
    }

    private fun submitSearch() {
        viewModel.onQueryChanged(binding.inputSearch.text?.toString().orEmpty())
        ViewCompat.getWindowInsetsController(binding.inputSearch)
            ?.hide(WindowInsetsCompat.Type.ime())
        binding.inputSearch.clearFocus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val TAG_FILTERS = "filters"
    }
}
