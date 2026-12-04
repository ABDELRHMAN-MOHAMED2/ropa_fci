package com.ropa.app.feature.listing

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ropa.app.R
import com.ropa.app.databinding.FragmentFiltersBinding
import dagger.hilt.android.AndroidEntryPoint

/**
 * Filters bottom sheet (Figma 185:1496). Edits a local copy of
 * [ListingViewModel.Filters] and pushes it back on Apply, so dismissing
 * without applying never changes the results.
 */
@AndroidEntryPoint
class FiltersBottomSheet : BottomSheetDialogFragment() {

    private var _binding: FragmentFiltersBinding? = null
    private val binding get() = _binding!!

    // Shares the Listing screen's ViewModel (the sheet is always its child).
    private val viewModel: ListingViewModel by viewModels(
        ownerProducer = { requireParentFragment() },
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentFiltersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bind(viewModel.state.value.filters)

        binding.btnClose.setOnClickListener { dismiss() }
        binding.btnReset.setOnClickListener { bind(ListingViewModel.Filters()) }
        binding.btnApply.setOnClickListener {
            viewModel.onFiltersApplied(readSelections())
            dismiss()
        }
    }

    /** Renders a filter set into the controls (also used by "Reset"). */
    private fun bind(f: ListingViewModel.Filters) {
        checkChip(binding.priceGroup, f.price)
        checkChip(binding.sizeGroup, f.size)
        binding.switchModest.isChecked = f.modest
        binding.btnApply.text = if (f.activeCount > 0) {
            getString(R.string.filter_apply_count, f.activeCount)
        } else {
            getString(R.string.filter_apply)
        }
    }

    private fun checkChip(group: com.google.android.material.chip.ChipGroup, tag: String) {
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? com.google.android.material.chip.Chip ?: continue
            chip.isChecked = chip.tag.toString() == tag
        }
    }

    private fun readSelections(): ListingViewModel.Filters {
        val price = selectedTag(binding.priceGroup)
        val size = selectedTag(binding.sizeGroup)
        return ListingViewModel.Filters(
            price = price,
            size = size,
            modest = binding.switchModest.isChecked,
        )
    }

    private fun selectedTag(group: com.google.android.material.chip.ChipGroup): String {
        val id = group.checkedChipId
        if (id == View.NO_ID) return ""
        return group.findViewById<View>(id)?.tag?.toString().orEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
