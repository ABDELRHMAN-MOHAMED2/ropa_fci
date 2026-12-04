package com.ropa.app.feature.admin.account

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
import com.ropa.app.databinding.FragmentAdminAccountBinding
import com.ropa.app.feature.consent.ConsentDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Admin account (flow 18:5122). */
@AndroidEntryPoint
class AdminAccountFragment : Fragment() {

    private var _binding: FragmentAdminAccountBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminAccountViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminAccountBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.stateful.showContent()
        binding.rowBrand.setOnClickListener { viewModel.onBrandClick() }
        binding.rowPolicies.setOnClickListener { viewModel.onPoliciesClick() }
        binding.rowSizeGuide.setOnClickListener { viewModel.onSizeGuideClick() }
        binding.rowPrivacy.setOnClickListener {
            ConsentDialogFragment().show(childFragmentManager, ConsentDialogFragment.TAG)
        }
        binding.btnResetStyle.setOnClickListener { viewModel.onResetStyleClick() }
        binding.btnSignOut.setOnClickListener { viewModel.onSignOutClick() }
        binding.btnDelete.setOnClickListener { showDeleteConfirmation() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminAccountViewModel.Event.OpenBrand ->
                                findNavController().navigate(
                                    R.id.brand_profile,
                                    bundleOf("brandId" to event.brandId),
                                )
                            AdminAccountViewModel.Event.OpenPolicies ->
                                findNavController().navigate(R.id.admin_policies)
                            AdminAccountViewModel.Event.OpenSizeGuide ->
                                findNavController().navigate(R.id.admin_size_guide)
                            AdminAccountViewModel.Event.SignedOut,
                            AdminAccountViewModel.Event.Deleted ->
                                findNavController().navigate(R.id.nav_graph_auth)
                            is AdminAccountViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminAccountViewModel.State) {
        val binding = _binding ?: return
        val session = state.session
        binding.textName.text = session?.name.orEmpty().ifBlank { getString(R.string.role_admin) }
        binding.textEmail.text = session?.email.orEmpty()
        binding.textAvatar.text = session?.name?.trim()?.take(1)?.uppercase() ?: "R"
        binding.textBrand.text = state.brandName.ifBlank {
            state.brandId.ifBlank { getString(R.string.admin_my_brand) }
        }
        binding.textQuota.text = getString(
            R.string.account_ai_quota,
            state.maxAttempts - state.usedAttempts,
            state.maxAttempts,
        )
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
