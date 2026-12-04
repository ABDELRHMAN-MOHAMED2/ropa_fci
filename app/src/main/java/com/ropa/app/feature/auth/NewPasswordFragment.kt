package com.ropa.app.feature.auth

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
import com.ropa.app.R
import com.ropa.app.core.util.doAfterTextChanged
import com.ropa.app.databinding.FragmentNewPasswordBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * New password (screen 07, node 172:1320).
 * On success returns to Sign in with a clean back stack.
 */
@AndroidEntryPoint
class NewPasswordFragment : Fragment() {

    private var _binding: FragmentNewPasswordBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NewPasswordViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentNewPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.inputPassword.doAfterTextChanged { viewModel.onPasswordChange(it) }
        binding.inputConfirmation.doAfterTextChanged { viewModel.onConfirmationChange(it) }
        binding.btnReset.setOnClickListener {
            val email = arguments?.getString(ForgotPasswordFragment.ARG_EMAIL).orEmpty()
            val code = arguments?.getString(OtpFragment.ARG_CODE).orEmpty()
            viewModel.submit(email, code)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }
    }

    private fun render(state: NewPasswordViewModel.FormState) {
        binding.tilPassword.error = state.passwordError?.format()
        binding.tilConfirmation.error = state.confirmationError?.format()

        binding.formError.apply {
            val message = state.formError
            visibility = if (message == null) View.GONE else View.VISIBLE
            text = message?.format().orEmpty()
        }

        binding.btnReset.apply {
            isEnabled = !state.submitting
            text = getString(
                if (state.submitting) R.string.state_loading else R.string.btn_reset_password,
            )
        }

        if (state.done) {
            viewModel.onNavigated()
            findNavController().navigate(
                R.id.action_new_password_login,
                bundleOf(),
                androidx.navigation.navOptions {
                    popUpTo(R.id.fragment_splash) { inclusive = true }
                },
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
