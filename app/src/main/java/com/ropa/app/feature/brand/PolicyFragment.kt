package com.ropa.app.feature.brand

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentPolicyBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Seller policy page (Account → Seller policies / Brand profile → Policies). */
@AndroidEntryPoint
class PolicyFragment : Fragment() {

    private var _binding: FragmentPolicyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PolicyViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPolicyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnShipping.setOnClickListener { viewModel.switchType(PolicyViewModel.Type.SHIPPING) }
        binding.btnReturns.setOnClickListener { viewModel.switchType(PolicyViewModel.Type.RETURNS) }
        binding.btnPrivacy.setOnClickListener { viewModel.switchType(PolicyViewModel.Type.PRIVACY) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
            }
        }
    }

    private fun render(state: PolicyViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        binding.textAppBarTitle.text = getString(R.string.policy_title)
        binding.textTitle.text = getString(state.titleRes)
        binding.textBody.text = state.customBody ?: getString(state.bodyRes)
        binding.textUpdated.text = state.updatedArg?.let {
            getString(R.string.policy_last_updated, it)
        }.orEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
