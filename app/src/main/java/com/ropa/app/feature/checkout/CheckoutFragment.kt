package com.ropa.app.feature.checkout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentCheckoutBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Checkout (Figma 186:2520). Renders the form and payment selection;
 * validation and order placement live in [CheckoutViewModel].
 */
@AndroidEntryPoint
class CheckoutFragment : Fragment() {

    private var _binding: FragmentCheckoutBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CheckoutViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCheckoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.fieldName.doAfterTextChanged { viewModel.onName(it?.toString().orEmpty()) }
        binding.fieldAddress.doAfterTextChanged { viewModel.onAddress(it?.toString().orEmpty()) }
        binding.fieldPhone.doAfterTextChanged { viewModel.onPhone(it?.toString().orEmpty()) }

        binding.paymentCash.setOnClickListener { viewModel.onPaymentSelected("cash") }
        binding.paymentCard.setOnClickListener { viewModel.onPaymentSelected("card") }

        binding.btnApply.setOnClickListener {
            viewModel.applyDiscount(binding.fieldDiscount.text?.toString().orEmpty())
        }
        binding.btnPlaceOrder.setOnClickListener { viewModel.placeOrder() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is CheckoutViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            is CheckoutViewModel.Event.OrderPlaced -> {
                                val bundle = bundleOf("orderId" to event.orderId)
                                // Drop the checkout form from the back stack.
                                val options = androidx.navigation.NavOptions.Builder()
                                    .setPopUpTo(R.id.checkout, true)
                                    .build()
                                findNavController().navigate(R.id.order_confirmed, bundle, options)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun render(state: CheckoutViewModel.State) {
        val binding = _binding ?: return
        binding.stateful.showContent()

        // An empty cart must never reach the place-order form.
        if (state.cartEmpty) {
            binding.stateful.showEmpty(
                title = UiMessage.res(R.string.cart_empty_title),
                description = UiMessage.res(R.string.cart_empty_desc),
            )
            return
        }

        binding.textTotal.setEgp(state.total)

        binding.inputName.error = state.nameError?.format()
        binding.inputAddress.error = state.addressError?.format()
        binding.inputPhone.error = state.phoneError?.format()

        binding.paymentCash.setBackgroundResource(
            if (state.paymentMethod == "cash") R.drawable.bg_radio_card_on
            else R.drawable.bg_radio_card_off,
        )
        binding.radioCash.setImageResource(
            if (state.paymentMethod == "cash") R.drawable.bg_radio_on else R.drawable.bg_radio_off,
        )
        binding.paymentCard.setBackgroundResource(
            if (state.paymentMethod == "card") R.drawable.bg_radio_card_on
            else R.drawable.bg_radio_card_off,
        )
        binding.radioCard.setImageResource(
            if (state.paymentMethod == "card") R.drawable.bg_radio_on else R.drawable.bg_radio_off,
        )

        binding.btnPlaceOrder.isEnabled = !state.placing
        if (state.placing) {
            binding.btnPlaceOrder.setText(R.string.checkout_placing)
        } else {
            binding.btnPlaceOrder.setText(R.string.checkout_place_order)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
