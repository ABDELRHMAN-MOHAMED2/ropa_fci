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
import com.ropa.app.databinding.FragmentOtpBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Verify code (screen 06, node 171:1282): four boxes + resend countdown.
 * Used by the forgot-password flow; verifies WITHOUT starting a session.
 */
@AndroidEntryPoint
class OtpFragment : Fragment() {

    private var _binding: FragmentOtpBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OtpViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentOtpBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        val email = arguments?.getString(ForgotPasswordFragment.ARG_EMAIL).orEmpty()
        binding.otpSubtitle.text = getString(R.string.otp_subtitle, email)
        viewModel.start(email)

        binding.otpInput.onCodeChanged = { viewModel.onCodeChange(it) }
        binding.btnVerify.setOnClickListener { viewModel.verify() }
        binding.btnResend.setOnClickListener { viewModel.resend() }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it, email) }
            }
        }
    }

    private fun render(state: OtpViewModel.FormState, email: String) {
        binding.formError.apply {
            val message = state.formError
            visibility = if (message == null) View.GONE else View.VISIBLE
            text = message?.format().orEmpty()
        }

        binding.demoHint.apply {
            val demo = state.demoOtp
            visibility = if (demo == null) View.GONE else View.VISIBLE
            text = demo?.let { getString(R.string.otp_demo_hint, it) }.orEmpty()
        }

        binding.btnVerify.isEnabled = !state.verifying
        binding.otpInput.setEnabledState(!state.verifying)

        binding.btnResend.apply {
            isEnabled = !state.resending && state.resendIn == 0
            text = getString(
                if (state.resendIn > 0) R.string.otp_resend_in
                else R.string.btn_resend_otp,
                state.resendIn,
            )
        }

        if (state.codeError != null) {
            binding.otpInput.setError(true)
        }

        if (state.verified) {
            viewModel.onNavigated()
            findNavController().navigate(
                R.id.action_otp_new_password,
                bundleOf(
                    ForgotPasswordFragment.ARG_EMAIL to email,
                    ARG_CODE to state.code,
                ),
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_CODE = "code"
    }
}
