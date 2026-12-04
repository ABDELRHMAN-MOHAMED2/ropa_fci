package com.ropa.app.feature.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ropa.app.R
import com.ropa.app.feature.session.SessionViewModel
import com.ropa.app.databinding.FragmentSplashBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Splash (screen 01, node 172:1452).
 *
 * Waits for the FIRST session emission (DataStore read) and routes:
 *  - signed out  -> Login
 *  - signed in   -> stay put; MainActivity swaps in the role's nav graph
 *    (one graph per role, per the brief).
 */
@AndroidEntryPoint
class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SessionViewModel by viewModels({ requireActivity() })

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            val session = viewModel.sessionValue()
            if (session == null) {
                findNavController().navigate(R.id.action_splash_login)
            }
            // Signed in: MainActivity replaces the graph with the role graph.
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
