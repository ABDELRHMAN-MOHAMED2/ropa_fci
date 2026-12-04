package com.ropa.app.feature.superadmin.brands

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
import com.ropa.app.databinding.FragmentSaAddBrandBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Add new brand (flows 34:5776 / 35:6427). */
@AndroidEntryPoint
class SaAddBrandFragment : Fragment() {

    private var _binding: FragmentSaAddBrandBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaAddBrandViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaAddBrandBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.fieldName.doAfterTextChanged { viewModel.onName(it?.toString().orEmpty()) }
        binding.fieldCity.doAfterTextChanged { viewModel.onCity(it?.toString().orEmpty()) }
        binding.fieldEmail.doAfterTextChanged { viewModel.onEmail(it?.toString().orEmpty()) }
        binding.fieldBio.doAfterTextChanged { viewModel.onBio(it?.toString().orEmpty()) }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnSave.setOnClickListener { viewModel.save() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaAddBrandViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            SaAddBrandViewModel.Event.Saved -> findNavController().navigateUp()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SaAddBrandViewModel.State) {
        val binding = _binding ?: return
        binding.stateful.showContent()
        binding.inputName.error = state.nameError?.format()
        binding.inputEmail.error = state.emailError?.format()
        binding.textCredentials.text = getString(
            R.string.sa_brand_generated_credentials,
            state.generatedEmail,
            state.generatedPassword,
        )
        binding.btnSave.isEnabled = !state.saving
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
