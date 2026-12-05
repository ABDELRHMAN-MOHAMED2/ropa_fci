package com.ropa.app.feature.account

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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.databinding.FragmentAccountBinding
import com.ropa.app.feature.consent.ConsentDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Account tab (Figma 186:3313). */
@AndroidEntryPoint
class AccountFragment : Fragment() {

    private var _binding: FragmentAccountBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AccountViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAccountBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.stateful.showContent()
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.rowOrders.setOnClickListener { viewModel.onOrdersClick() }
        binding.rowStyle.setOnClickListener { viewModel.onStyleClick() }
        binding.rowPolicies.setOnClickListener { viewModel.onPoliciesClick() }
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
                            AccountViewModel.Event.OpenOrders ->
                                findNavController().navigate(R.id.orders)
                            AccountViewModel.Event.OpenStyleSurvey ->
                                findNavController().navigate(R.id.style_survey)
                            AccountViewModel.Event.OpenPolicies ->
                                findNavController().navigate(
                                    R.id.policy,
                                    androidx.core.os.bundleOf("type" to "shipping"),
                                )
                            AccountViewModel.Event.SignedOut,
                            AccountViewModel.Event.Deleted -> {
                                findNavController().navigate(R.id.nav_graph_auth)
                            }
                            is AccountViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AccountViewModel.State) {
        val binding = _binding ?: return
        val session = state.session
        binding.textName.text = session?.name.orEmpty().ifBlank { getString(R.string.account_profile) }
        binding.textEmail.text = session?.email.orEmpty()
        binding.textAvatar.text = session?.name?.trim()?.take(1)?.uppercase() ?: "R"
        binding.textMember.text = getString(
            R.string.account_member_since,
            viewModel.memberSinceLabel(),
        )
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
