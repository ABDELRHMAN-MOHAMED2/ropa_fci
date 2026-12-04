package com.ropa.app.feature.superadmin.account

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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.databinding.FragmentSaAccountBinding
import com.ropa.app.feature.consent.ConsentDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Super Admin account (flow 47:1911). */
@AndroidEntryPoint
class SaAccountFragment : Fragment() {

    private var _binding: FragmentSaAccountBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaAccountViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaAccountBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.rowPolicies.setOnClickListener { viewModel.onPoliciesClick() }
        binding.rowSettings.setOnClickListener { viewModel.onSettingsClick() }
        binding.rowPrivacy.setOnClickListener {
            ConsentDialogFragment().show(childFragmentManager, ConsentDialogFragment.TAG)
        }
        binding.btnSignOut.setOnClickListener { viewModel.onSignOutClick() }
        binding.btnDelete.setOnClickListener { showDeleteConfirmation() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            SaAccountViewModel.Event.OpenPolicies ->
                                findNavController().navigate(
                                    R.id.policy,
                                    bundleOf("brandId" to "", "type" to "shipping"),
                                )
                            SaAccountViewModel.Event.OpenSettings ->
                                findNavController().navigate(R.id.sa_settings)
                            SaAccountViewModel.Event.SignedOut,
                            SaAccountViewModel.Event.Deleted ->
                                findNavController().navigate(R.id.nav_graph_auth)
                            is SaAccountViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SaAccountViewModel.State) {
        val binding = _binding ?: return
        binding.textName.text = state.session?.name.orEmpty().ifBlank { getString(R.string.role_super_admin) }
        binding.textEmail.text = state.session?.email.orEmpty()
        binding.textAvatar.text = state.session?.name?.trim()?.take(1)?.uppercase() ?: "R"
        binding.btnDelete.isEnabled = !state.deleting
    }

    private fun showDeleteConfirmation() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.account_delete)
            .setMessage(R.string.account_delete_hint)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.onDeleteConfirmed() }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
