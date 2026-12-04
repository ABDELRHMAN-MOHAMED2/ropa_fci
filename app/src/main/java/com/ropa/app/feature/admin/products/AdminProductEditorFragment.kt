package com.ropa.app.feature.admin.products

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.databinding.FragmentAdminProductEditorBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Product publish / request form (flows 13:4069 / 14:4531). */
@AndroidEntryPoint
class AdminProductEditorFragment : Fragment() {

    private var _binding: FragmentAdminProductEditorBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminProductEditorViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminProductEditorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.fieldName.doAfterTextChanged { viewModel.onName(it?.toString().orEmpty()) }
        binding.fieldPrice.doAfterTextChanged { viewModel.onPrice(it?.toString().orEmpty()) }
        binding.fieldOldPrice.doAfterTextChanged { viewModel.onOldPrice(it?.toString().orEmpty()) }
        binding.fieldStock.doAfterTextChanged { viewModel.onStock(it?.toString().orEmpty()) }
        binding.fieldSizes.doAfterTextChanged { viewModel.onSizes(it?.toString().orEmpty()) }
        binding.fieldCategory.doAfterTextChanged { viewModel.onCategory(it?.toString().orEmpty()) }
        binding.fieldDescription.doAfterTextChanged { viewModel.onDescription(it?.toString().orEmpty()) }

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnSave.setOnClickListener { viewModel.save() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminProductEditorViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            AdminProductEditorViewModel.Event.Saved ->
                                findNavController().navigateUp()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminProductEditorViewModel.State) {
        val binding = _binding ?: return
        binding.stateful.showContent()
        binding.textTitle.setText(
            if (state.isEdit) R.string.admin_product_editor_edit
            else R.string.admin_product_editor_new,
        )
        binding.inputName.error = state.nameError?.format()
        binding.inputPrice.error = state.priceError?.format()
        binding.inputStock.error = state.stockError?.format()

        // Populate the form once when the existing product arrives; assignments
        // are skipped while the user types (the field already matches state).
        setTextIfDifferent(binding.fieldName, state.name)
        setTextIfDifferent(binding.fieldPrice, state.price)
        setTextIfDifferent(binding.fieldOldPrice, state.oldPrice)
        setTextIfDifferent(binding.fieldStock, state.stock)
        setTextIfDifferent(binding.fieldSizes, state.sizes)
        setTextIfDifferent(binding.fieldCategory, state.category)
        setTextIfDifferent(binding.fieldDescription, state.description)

        binding.btnSave.isEnabled = !state.saving
        binding.btnSave.setText(if (state.saving) R.string.state_loading else R.string.action_save)
    }

    private fun setTextIfDifferent(
        field: com.google.android.material.textfield.TextInputEditText,
        value: String,
    ) {
        if (field.text?.toString() != value) field.setText(value)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
