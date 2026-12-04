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
import com.google.android.material.chip.ChipGroup
import com.ropa.app.R
import com.ropa.app.databinding.FragmentStyleSurveyBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Style survey (screen 05, node 115:411). Two steps: gender/style/budget
 * then categories. All decisions live in [StyleSurveyViewModel].
 */
@AndroidEntryPoint
class StyleSurveyFragment : Fragment() {

    private var _binding: FragmentStyleSurveyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StyleSurveyViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentStyleSurveyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()

        binding.genderGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val tag = when (checkedId) {
                R.id.gender_men -> "men"
                R.id.gender_women -> "women"
                else -> "unisex"
            }
            viewModel.setGender(tag)
        }
        bindChipGroup(binding.styleGroup) { tag, checked -> viewModel.toggleStyle(tag, checked) }
        bindChipGroup(binding.budgetGroup) { tag, checked -> if (checked) viewModel.setBudget(tag) }
        bindChipGroup(binding.categoryGroup) { tag, checked -> viewModel.toggleCategory(tag, checked) }

        binding.btnContinue.setOnClickListener {
            if (_binding?.step1?.visibility == View.VISIBLE) {
                viewModel.nextStep()
            } else {
                viewModel.finish()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect {
                        // Close onboarding + survey so Back lands on Home.
                        findNavController().popBackStack(R.id.home, false)
                    }
                }
            }
        }
    }

    private fun bindChipGroup(group: ChipGroup, onChange: (String, Boolean) -> Unit) {
        group.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId != View.NO_ID) {
                group.findViewById<View>(checkedId)?.tag?.toString()?.let { onChange(it, true) }
            }
        }
        group.setOnCheckedStateChangeListener { _, checkedIds ->
            // Multi-select groups: report every chip whose state changed.
            for (i in 0 until group.childCount) {
                val chip = group.getChildAt(i)
                onChange(chip.tag.toString(), checkedIds.contains(chip.id))
            }
        }
    }

    private fun render(state: StyleSurveyViewModel.State) {
        binding.step1.visibility = if (state.step == 1) View.VISIBLE else View.GONE
        binding.step2.visibility = if (state.step == 2) View.VISIBLE else View.GONE
        binding.textStep.text = getString(R.string.survey_step_label, state.step, state.totalSteps)
        binding.btnContinue.setText(
            if (state.step == state.totalSteps) R.string.survey_finish else R.string.survey_continue,
        )
        binding.btnContinue.isEnabled = !state.saving

        // Restore selections after rotation.
        val genderId = when (state.gender) {
            "men" -> R.id.gender_men
            "women" -> R.id.gender_women
            else -> R.id.gender_unisex
        }
        if (binding.genderGroup.checkedButtonId != genderId) binding.genderGroup.check(genderId)

        applySelections(binding.styleGroup, state.styles)
        applySelections(binding.categoryGroup, state.categories)
        applySingleSelection(binding.budgetGroup, state.budget)
    }

    private fun applySelections(group: ChipGroup, selected: Set<String>) {
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? com.google.android.material.chip.Chip ?: continue
            val shouldCheck = chip.tag.toString() in selected
            if (chip.isChecked != shouldCheck) chip.isChecked = shouldCheck
        }
    }

    private fun applySingleSelection(group: ChipGroup, selected: String) {
        if (selected.isEmpty()) return
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? com.google.android.material.chip.Chip ?: continue
            chip.isChecked = chip.tag.toString() == selected
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
