package com.ropa.app.feature.placeholder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ropa.app.R
import com.ropa.app.data.session.Role
import com.ropa.app.databinding.FragmentPlaceholderBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Temporary start destination of the three role graphs.
 * Phase 2 (user), Phase 3 (admin) and Phase 4 (super admin) replace it with
 * the real destinations from the flows board.
 */
@AndroidEntryPoint
class PlaceholderFragment : Fragment() {

    private var _binding: FragmentPlaceholderBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PlaceholderViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPlaceholderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()
        binding.btnSignOut.setOnClickListener { viewModel.signOut() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.session.collect { session ->
                    val role = session?.role ?: return@collect
                    binding.placeholderRole.text = getString(
                        when (role) {
                            Role.USER -> R.string.role_user
                            Role.ADMIN -> R.string.role_admin
                            Role.SUPER_ADMIN -> R.string.role_super_admin
                        },
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
