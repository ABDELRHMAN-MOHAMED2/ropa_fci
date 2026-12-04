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
import com.ropa.app.databinding.FragmentForgotPasswordBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Forgot password step 1 (screen 05, node 171:1252).
 * Sends the OTP, then navigates to the Verify-code screen with the email.
 */
@AndroidEntryPoint
class ForgotPasswordFragment : Fragment() {

    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ForgotPasswordViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.inputEmail.doAfterTextChanged { viewModel.onEmailChange(it) }
        binding.btnSendCode.setOnClickListener { viewModel.submit() }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }
    }

    private fun render(state: ForgotPasswordViewModel.FormState) {
        binding.tilEmail.error = state.emailError?.format()

        binding.formError.apply {
            val message = state.formError
            visibility = if (message == null) View.GONE else View.VISIBLE
            text = message?.format().orEmpty()
        }

        binding.btnSendCode.apply {
            isEnabled = !state.sending
            text = getString(
                if (state.sending) R.string.state_loading else R.string.btn_send_code,
            )
        }

        if (state.sent) {
            viewModel.onNavigated()
            findNavController().navigate(
                R.id.action_forgot_otp,
                bundleOf(ARG_EMAIL to state.email),
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_EMAIL = "email"
    }
}
