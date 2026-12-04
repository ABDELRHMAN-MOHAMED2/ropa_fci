package com.ropa.app.feature.admin.account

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
import com.ropa.app.databinding.FragmentAdminPoliciesBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Seller policy editor (flow 18:5638). */
@AndroidEntryPoint
class AdminPoliciesFragment : Fragment() {

    private var _binding: FragmentAdminPoliciesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminPoliciesViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminPoliciesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.fieldShipping.doAfterTextChanged { viewModel.onShipping(it?.toString().orEmpty()) }
        binding.fieldReturns.doAfterTextChanged { viewModel.onReturns(it?.toString().orEmpty()) }
        binding.fieldPrivacy.doAfterTextChanged { viewModel.onPrivacy(it?.toString().orEmpty()) }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnSave.setOnClickListener { viewModel.save() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminPoliciesViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            AdminPoliciesViewModel.Event.Saved -> findNavController().navigateUp()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminPoliciesViewModel.State) {
        val binding = _binding ?: return
        binding.stateful.showContent()
        setTextIfDifferent(binding.fieldShipping, state.shipping)
        setTextIfDifferent(binding.fieldReturns, state.returns)
        setTextIfDifferent(binding.fieldPrivacy, state.privacy)
        binding.btnSave.isEnabled = !state.saving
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
