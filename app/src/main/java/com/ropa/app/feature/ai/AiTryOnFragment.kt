package com.ropa.app.feature.ai

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentAiTryOnBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * AI try-on (Figma 185:1993 / limit state 185:2039). Picks a photo, shows
 * the monthly quota and forwards generation to [AiTryOnViewModel], which
 * owns the quota and proxy call.
 */
@AndroidEntryPoint
class AiTryOnFragment : Fragment() {

    private var _binding: FragmentAiTryOnBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AiTryOnViewModel by viewModels()

    private val galleryPicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let(viewModel::onPhotoPicked)
        }

    // In-memory capture: no FileProvider or storage permission needed.
    private val cameraPicker =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            bitmap?.let(viewModel::onPhotoCaptured)
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAiTryOnBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnGallery.setOnClickListener { galleryPicker.launch("image/*") }
        binding.btnCamera.setOnClickListener { cameraPicker.launch(null) }
        binding.btnGenerate.setOnClickListener { viewModel.generate() }
        binding.btnBackToProduct.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AiTryOnViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            AiTryOnViewModel.Event.Generated ->
                                Snackbar.make(binding.root, R.string.ai_result_ready, Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AiTryOnViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val product = (state.ui as? UiState.Success)?.data
        binding.textProductName.text = product?.name.orEmpty()
        binding.textBrand.text = product?.brandName.orEmpty()

        // Quota chip (sage when available, red when exhausted - 185:2039).
        if (state.limitReached) {
            binding.quotaChip.setBackgroundResource(R.drawable.bg_quota_bad)
            binding.quotaChip.setTextColor(
                context?.getColor(R.color.status_canceled_text) ?: return,
            )
            binding.quotaChip.text =
                getString(R.string.ai_quota_exhausted, state.remaining, state.maxAttempts)
        } else {
            binding.quotaChip.setBackgroundResource(R.drawable.bg_quota_ok)
            binding.quotaChip.setTextColor(
                context?.getColor(R.color.text_primary) ?: return,
            )
            binding.quotaChip.text =
                getString(R.string.ai_attempts_left, state.remaining, state.maxAttempts)
        }

        // Upload vs limit state.
        binding.contentUpload.visibility = if (state.limitReached) View.GONE else View.VISIBLE
        binding.contentLimit.visibility = if (state.limitReached) View.VISIBLE else View.GONE
        binding.limitChip.text =
            getString(R.string.ai_quota_exhausted, state.remaining, state.maxAttempts)
        binding.textRenewalDate.text = DateFormat.getDateInstance(
            DateFormat.LONG,
            Locale.getDefault(),
        ).format(Date(viewModel.renewalDate))

        // Photo preview.
        val bitmap = state.photoBitmap
        val uri = state.photoUri
        if (bitmap != null) {
            binding.imagePreview.setImageBitmap(bitmap)
            binding.imagePreview.visibility = View.VISIBLE
            binding.uploadCenter.visibility = View.GONE
        } else if (uri != null) {
            binding.imagePreview.setImageURI(uri)
            binding.imagePreview.visibility = View.VISIBLE
            binding.uploadCenter.visibility = View.GONE
        } else {
            binding.imagePreview.visibility = View.GONE
            binding.uploadCenter.visibility = View.VISIBLE
        }

        // Generate button.
        binding.btnGenerate.isEnabled = !state.generating
        binding.btnGenerate.setText(if (state.generating) R.string.ai_working else R.string.ai_generate)
        binding.cardResult.visibility = if (state.generated) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
