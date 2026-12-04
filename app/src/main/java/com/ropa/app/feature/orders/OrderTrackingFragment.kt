package com.ropa.app.feature.orders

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
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentOrderTrackingBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Order tracking (Figma 186:3451). Draws the 5-step timeline from
 * [OrderTrackingViewModel] state; no status math happens here.
 */
@AndroidEntryPoint
class OrderTrackingFragment : Fragment() {

    private var _binding: FragmentOrderTrackingBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OrderTrackingViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentOrderTrackingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
            }
        }
    }

    private fun render(state: OrderTrackingViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val order = (state.ui as? UiState.Success)?.data ?: return
        val locale = Locale.getDefault()
        val dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)

        binding.textNumber.text = getString(R.string.order_number, order.id)
        binding.textPlaced.text =
            getString(R.string.order_placed, dateFormat.format(Date(order.createdAt)))

        binding.textStatus.text = statusLabel(order.status)
        val (pill, pillText) = pillFor(order.status)
        binding.textStatus.setBackgroundResource(pill)
        binding.textStatus.setTextColor(requireContext().getColor(pillText))

        renderTimeline(state)

        binding.textEta.text = if (state.canceled) {
            getString(R.string.status_canceled)
        } else {
            dateFormat.format(Date(state.etaMillis))
        }
        binding.textCourier.visibility =
            if (order.status == "shipped") View.VISIBLE else View.GONE
        if (order.status == "shipped") {
            binding.textCourier.text = getString(
                R.string.tracking_courier_on_way,
                order.addressLine?.substringBefore(",")?.trim()
                    ?: getString(R.string.tracking_soon),
            )
        }
    }

    /** Applies done / active / pending styling to the 5 timeline steps. */
    private fun renderTimeline(state: OrderTrackingViewModel.State) {
        val binding = _binding ?: return
        val ctx = requireContext()
        val labels = intArrayOf(
            R.string.step_placed,
            R.string.step_confirmed,
            R.string.step_shipped,
            R.string.step_out_for_delivery,
            R.string.step_delivered,
        )
        val dots = intArrayOf(
            R.id.dot_1, R.id.dot_2, R.id.dot_3, R.id.dot_4, R.id.dot_5,
        )
        val lines = intArrayOf(R.id.line_1, R.id.line_2, R.id.line_3, R.id.line_4)
        val labelViews = intArrayOf(
            R.id.label_1, R.id.label_2, R.id.label_3, R.id.label_4, R.id.label_5,
        )

        for (i in labels.indices) {
            val stepView = binding.root.findViewById<View>(dots[i])
            val label = binding.root.findViewById<android.widget.TextView>(labelViews[i])
            label.setText(labels[i])

            val bg = when {
                state.canceled -> R.drawable.bg_step_pending
                i < state.currentStep -> R.drawable.bg_step_done
                i == state.currentStep -> R.drawable.bg_step_active
                else -> R.drawable.bg_step_pending
            }
            stepView.setBackgroundResource(bg)

            val color = when {
                state.canceled -> R.color.text_disabled
                i <= state.currentStep -> R.color.text_primary
                else -> R.color.text_secondary
            }
            label.setTextColor(ctx.getColor(color))
            label.setTypeface(label.typeface, if (i == state.currentStep) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }

        for (i in lines.indices) {
            val line = binding.root.findViewById<View>(lines[i])
            val lineBg = when {
                state.canceled -> R.drawable.bg_line_pending
                i < state.currentStep -> R.drawable.bg_line_done
                else -> R.drawable.bg_line_pending
            }
            line.setBackgroundResource(lineBg)
        }
    }

    private fun statusLabel(status: String): String = getString(
        when (status) {
            "pending" -> R.string.status_pending
            "confirmed" -> R.string.status_confirmed
            "in_progress" -> R.string.status_in_progress
            "shipped" -> R.string.status_shipped
            "delivered" -> R.string.status_delivered
            else -> R.string.status_canceled
        },
    )

    private fun pillFor(status: String): Pair<Int, Int> = when (status) {
        "shipped", "in_progress" ->
            R.drawable.bg_status_shipped to R.color.status_shipped_text
        "delivered" ->
            R.drawable.bg_status_delivered to R.color.status_delivered_text
        "canceled" ->
            R.drawable.bg_status_canceled to R.color.status_canceled_text
        else ->
            R.drawable.bg_status_default to R.color.text_primary
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
