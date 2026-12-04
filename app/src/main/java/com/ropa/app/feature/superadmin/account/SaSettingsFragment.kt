package com.ropa.app.feature.superadmin.account

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentSaListBinding
import com.ropa.app.feature.superadmin.dashboard.SaRowAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** System settings: roles, invites, audit and integrations (flows 45:839). */
@AndroidEntryPoint
class SaSettingsFragment : Fragment() {

    private var _binding: FragmentSaListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaSettingsViewModel by viewModels()
    private val adapter = SaRowAdapter(onAction = { viewModel.revoke(it.id) })

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.textAppBarTitle.setText(R.string.sa_settings)
        binding.textSummary.setText(R.string.sa_roles_permissions)
        binding.textNote.setText(R.string.sa_audit_logs)
        binding.btnAdd.visibility = View.VISIBLE
        binding.btnAdd.setText(R.string.sa_invite_email)
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnAdd.setOnClickListener { showInviteDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaSettingsViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun showInviteDialog() {
        val field = EditText(requireContext()).apply { hint = getString(R.string.sa_invite_email) }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.sa_invite_email)
            .setView(field)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.sa_invite_role_admin) { _, _ ->
                viewModel.invite(field.text?.toString().orEmpty(), "admin")
            }
            .setNeutralButton(R.string.sa_invite_role_super) { _, _ ->
                viewModel.invite(field.text?.toString().orEmpty(), "super_admin")
            }
            .show()
    }

    private fun render(state: SaSettingsViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val rows = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        binding.textEmpty.setText(R.string.sa_admins_invites)
        val revoke = getString(R.string.action_delete)
        adapter.submitList(rows.map { row ->
            row.copy(
                subtitle = getString(
                    if (row.subtitle == "super_admin") R.string.sa_invite_role_super
                    else R.string.sa_invite_role_admin,
                ),
                actionLabel = revoke,
            )
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
