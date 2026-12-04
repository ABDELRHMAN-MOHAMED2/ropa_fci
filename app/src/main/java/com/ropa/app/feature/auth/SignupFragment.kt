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
import com.ropa.app.databinding.FragmentSignupBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Create account (screen 04, node 171:1193).
 * Renders [SignupViewModel] state only; a successful sign-up changes the
 * session and MainActivity swaps in the User nav graph.
 */
@AndroidEntryPoint
class SignupFragment : Fragment() {

    private var _binding: FragmentSignupBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SignupViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSignupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.inputName.doAfterTextChanged { viewModel.onNameChange(it) }
        binding.inputEmail.doAfterTextChanged { viewModel.onEmailChange(it) }
        binding.inputPassword.doAfterTextChanged { viewModel.onPasswordChange(it) }
        binding.inputConfirmation.doAfterTextChanged { viewModel.onConfirmationChange(it) }

        binding.btnCreateAccount.setOnClickListener { viewModel.submit() }
        binding.btnSignIn.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }
    }

    private fun render(state: SignupViewModel.FormState) {
        binding.tilName.error = state.nameError?.format()
        binding.tilEmail.error = state.emailError?.format()
        binding.tilPassword.error = state.passwordError?.format()
        binding.tilConfirmation.error = state.confirmationError?.format()

        binding.formError.apply {
            val message = state.formError
            visibility = if (message == null) View.GONE else View.VISIBLE
            text = message?.format().orEmpty()
        }

        binding.btnCreateAccount.apply {
            isEnabled = !state.submitting
            text = getString(
                if (state.submitting) R.string.state_loading else R.string.btn_create_account,
            )
        }

        if (state.done) viewModel.onNavigated()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
