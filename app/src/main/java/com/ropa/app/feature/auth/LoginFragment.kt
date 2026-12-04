package com.ropa.app.feature.auth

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
import com.ropa.app.core.util.doAfterTextChanged
import com.ropa.app.databinding.FragmentLoginBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Sign in (screen 03, node 171:1141).
 * The fragment only renders [LoginViewModel] state - no business logic here.
 * On success the session flow changes and MainActivity swaps the nav graph.
 */
@AndroidEntryPoint
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.inputEmail.doAfterTextChanged { viewModel.onEmailChange(it) }
        binding.inputPassword.doAfterTextChanged { viewModel.onPasswordChange(it) }

        binding.btnSignIn.setOnClickListener { viewModel.submit() }
        binding.btnForgot.setOnClickListener {
            findNavController().navigate(R.id.action_login_forgot)
        }
        binding.btnSignUp.setOnClickListener {
            findNavController().navigate(R.id.action_login_signup)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }
    }

    private fun render(state: LoginViewModel.FormState) {
        binding.tilEmail.error = state.emailError?.format()
        binding.tilPassword.error = state.passwordError?.format()

        binding.formError.apply {
            val message = state.formError
            visibility = if (message == null) View.GONE else View.VISIBLE
            text = message?.format().orEmpty()
        }

        binding.btnSignIn.apply {
            isEnabled = !state.submitting
            text = getString(
                if (state.submitting) R.string.state_loading else R.string.btn_sign_in,
            )
        }

        if (state.done) {
            viewModel.onNavigated()
            // Navigation happens automatically: session change -> graph swap.
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
