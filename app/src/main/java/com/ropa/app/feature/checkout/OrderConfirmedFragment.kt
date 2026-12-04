package com.ropa.app.feature.checkout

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
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentOrderConfirmedBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Order confirmed (Figma 186:2696). Shows the real order snapshot and
 * routes to tracking or back to the Home tab.
 */
@AndroidEntryPoint
class OrderConfirmedFragment : Fragment() {

    private var _binding: FragmentOrderConfirmedBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OrderConfirmedViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentOrderConfirmedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnKeepShopping.setOnClickListener {
            findNavController().popBackStack(R.id.home, false)
        }
        binding.btnTrack.setOnClickListener {
            val orderId = (viewModel.state.value.ui as? UiState.Success)?.data?.id ?: return@setOnClickListener
            findNavController().navigate(
                R.id.order_tracking,
                bundleOf("orderId" to orderId),
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
            }
        }
    }

    private fun render(state: OrderConfirmedViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val order = (state.ui as? UiState.Success)?.data ?: return
        binding.textOrderNumber.text = getString(R.string.order_number, order.id)
        binding.textAddress.text = order.addressLine.orEmpty().ifBlank {
            getString(R.string.state_empty_desc)
        }
        binding.textPayment.setText(
            if (order.paymentMethod == "card") R.string.pay_card else R.string.pay_cash,
        )
        binding.textTotal.setEgp(order.totalEgp)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
