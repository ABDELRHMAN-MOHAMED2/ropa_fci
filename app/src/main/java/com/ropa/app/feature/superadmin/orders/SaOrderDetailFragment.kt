package com.ropa.app.feature.superadmin.orders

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
import com.ropa.app.databinding.FragmentSaOrderDetailBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/** Order overrides and timeline entry (flows 34:5688 / 35:5913). */
@AndroidEntryPoint
class SaOrderDetailFragment : Fragment() {

    private var _binding: FragmentSaOrderDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaOrderDetailViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaOrderDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnCarrier.setOnClickListener {
            viewModel.updateCarrier(binding.fieldCarrier.text?.toString().orEmpty())
        }
        binding.btnCancelOrder.setOnClickListener { viewModel.cancelOrder() }
        binding.btnRefund.setOnClickListener { viewModel.approveRefund() }
        binding.btnTrack.setOnClickListener { viewModel.onTrackClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaOrderDetailViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            is SaOrderDetailViewModel.Event.OpenTracking ->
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

    private fun render(state: SaOrderDetailViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val order = (state.ui as? UiState.Success)?.data ?: return
        binding.textNumber.text = getString(R.string.order_number, order.id)
        binding.textStatus.text = getString(
            when (order.status) {
                "pending" -> R.string.status_pending
                "confirmed" -> R.string.status_confirmed
                "in_progress" -> R.string.status_in_progress
                "shipped" -> R.string.status_shipped
                "delivered" -> R.string.status_delivered
                else -> R.string.status_canceled
            },
        )
        binding.textTotal.setEgp(order.totalEgp)
        binding.textCarrier.text = listOfNotNull(
            order.carrier?.takeIf { it.isNotBlank() },
            order.addressLine?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { getString(R.string.state_empty_desc) }
        binding.textItems.text = state.items.joinToString("\n") { item ->
            val amount = EgpFormatter.format(
                item.priceEgp * item.quantity,
                getString(R.string.currency_egp),
                Locale.getDefault().language == "ar",
            )
            "${item.name} × ${item.quantity} — $amount"
        }.ifBlank { getString(R.string.state_empty_desc) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
