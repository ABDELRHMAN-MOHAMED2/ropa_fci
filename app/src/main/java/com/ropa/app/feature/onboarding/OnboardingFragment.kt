package com.ropa.app.feature.onboarding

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
import com.ropa.app.databinding.FragmentOnboardingBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Onboarding (screen 02, node 171:1104). Renders the 3 pages and moves to
 * the style survey; no business logic lives in the fragment.
 */
@AndroidEntryPoint
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OnboardingViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.btnNext.setOnClickListener { viewModel.next() }
        binding.btnSkip.setOnClickListener { viewModel.skip() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect {
                        findNavController().navigate(R.id.style_survey)
                    }
                }
            }
        }
    }

    private fun render(state: OnboardingViewModel.State) {
        val (title, desc) = when (state.page) {
            0 -> R.string.onboarding_title_1 to R.string.onboarding_desc_1
            1 -> R.string.onboarding_title_2 to R.string.onboarding_desc_2
            else -> R.string.onboarding_title_3 to R.string.onboarding_desc_3
        }
        binding.textTitle.setText(title)
        binding.textDesc.setText(desc)
        binding.btnNext.setText(
            if (state.isLast) R.string.onboarding_get_started else R.string.action_next,
        )

        val dots = listOf(binding.dot1, binding.dot2, binding.dot3)
        dots.forEachIndexed { index, dot ->
            dot.setBackgroundResource(
                if (index == state.page) R.drawable.bg_dot_plum else R.drawable.bg_dot_inactive,
            )
            // Active dot is a 24x8 pill, inactive dots are 8x8 circles (171:1133).
            dot.layoutParams = dot.layoutParams.apply {
                width = resources.getDimensionPixelSize(
                    if (index == state.page) R.dimen.onboarding_dot_active_width
                    else R.dimen.step_dot,
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
