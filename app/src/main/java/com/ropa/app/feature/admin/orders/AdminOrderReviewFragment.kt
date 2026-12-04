package com.ropa.app.feature.admin.orders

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
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.EgpFormatter
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentAdminOrderReviewBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Order review (flows 16:4777 / 16:4812). */
@AndroidEntryPoint
class AdminOrderReviewFragment : Fragment() {

    private var _binding: FragmentAdminOrderReviewBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminOrderReviewViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminOrderReviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnNext.setOnClickListener { viewModel.advanceStatus() }
        binding.btnTrack.setOnClickListener { viewModel.onTrackClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminOrderReviewViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            is AdminOrderReviewViewModel.Event.OpenTracking ->
                                findNavController().navigate(
                                    R.id.order_tracking,
                                    bundleOf("orderId" to event.orderId),
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminOrderReviewViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val order = (state.ui as? UiState.Success)?.data ?: return
        val ctx = requireContext()
        binding.textNumber.text = getString(R.string.order_number, order.id)
        binding.textAddress.text = order.addressLine.orEmpty().ifBlank {
            getString(R.string.state_empty_desc)
        }
        binding.textPayment.setText(
            if (order.paymentMethod == "card") R.string.pay_card else R.string.pay_cash,
        )
        binding.textTotal.setEgp(order.totalEgp)
        binding.textItems.text = state.items.joinToString("\n") { item ->
            val amount = EgpFormatter.format(
                item.priceEgp * item.quantity,
                getString(R.string.currency_egp),
                java.util.Locale.getDefault().language == "ar",
            )
            "${item.name} × ${item.quantity} — $amount"
        }.ifBlank { getString(R.string.state_empty_desc) }

        binding.textStatus.text = ctx.getString(
            when (order.status) {
                "pending" -> R.string.status_pending
                "confirmed" -> R.string.status_confirmed
                "in_progress" -> R.string.status_in_progress
                "shipped" -> R.string.status_shipped
                "delivered" -> R.string.status_delivered
                else -> R.string.status_canceled
            },
        )

        val next = state.nextStatus
        binding.btnNext.visibility = if (next == null) View.GONE else View.VISIBLE
        if (next != null) {
            binding.btnNext.text = getString(
                R.string.admin_order_next,
                ctx.getString(
                    when (next) {
                        "confirmed" -> R.string.status_confirmed
                        "in_progress" -> R.string.status_in_progress
                        "shipped" -> R.string.status_shipped
                        else -> R.string.status_delivered
                    },
                ),
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
