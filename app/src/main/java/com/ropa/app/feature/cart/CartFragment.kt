package com.ropa.app.feature.cart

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentCartBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Cart tab (Figma 186:2589 / empty 186:2673). Renders lines and summary;
 * all quantity and pricing logic lives in [CartViewModel].
 */
@AndroidEntryPoint
class CartFragment : Fragment() {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CartViewModel by viewModels()

    private val adapter by lazy {
        CartAdapter(
            onQuantityChange = { item, qty -> viewModel.setQuantity(item, qty) },
            onRemove = viewModel::remove,
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerItems.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerItems.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnCheckout.setOnClickListener { viewModel.checkout() }
        binding.btnStartShopping.setOnClickListener {
            findNavController().popBackStack(R.id.home, false)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            CartViewModel.Event.Checkout ->
                                findNavController().navigate(R.id.checkout)
                        }
                    }
                }
            }
        }
    }

    private fun render(state: CartViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        // render() shows every content child; re-apply the empty/content split.
        if (state.isEmpty) {
            binding.contentMain.visibility = View.GONE
            binding.emptyBlock.visibility = View.VISIBLE
            return
        }
        binding.contentMain.visibility = View.VISIBLE
        binding.emptyBlock.visibility = View.GONE

        val items = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textTitle.text = getString(R.string.cart_title_with_count, items.size)
        binding.textSubtotal.setEgp(state.subtotal)
        if (state.shipping <= 0.0) {
            binding.textShipping.text = getString(R.string.cart_free)
        } else {
            binding.textShipping.setEgp(state.shipping)
        }
        binding.textTotal.setEgp(state.total)

        adapter.submitList(items)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
