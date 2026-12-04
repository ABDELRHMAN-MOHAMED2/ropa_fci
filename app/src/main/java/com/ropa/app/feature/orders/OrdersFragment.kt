package com.ropa.app.feature.orders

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentOrdersBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * My Orders (Figma 186:3415). Maps [OrdersViewModel] state into localized
 * render items and forwards tracking navigation.
 */
@AndroidEntryPoint
class OrdersFragment : Fragment() {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OrdersViewModel by viewModels()

    private val adapter by lazy {
        OrderAdapter(onTrackClick = { viewModel.onTrack(it.id) })
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerOrders.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnGoShopping.setOnClickListener {
            findNavController().popBackStack(R.id.home, false)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is OrdersViewModel.Event.OpenTracking ->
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

    private fun render(state: OrdersViewModel.State) {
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

        val orders = (state.ui as? UiState.Success)?.data.orEmpty()
        val statusLabels = mapOf(
            "pending" to getString(R.string.status_pending),
            "confirmed" to getString(R.string.status_confirmed),
            "in_progress" to getString(R.string.status_in_progress),
            "shipped" to getString(R.string.status_shipped),
            "delivered" to getString(R.string.status_delivered),
            "canceled" to getString(R.string.status_canceled),
        )
        adapter.submitList(
            OrderAdapter.map(
                orders = orders,
                itemsByOrder = state.itemsByOrder,
                locale = Locale.getDefault(),
                statusLabels = statusLabels,
                countLabel = { count ->
                    getString(
                        if (count == 1) R.string.order_item_count else R.string.order_items_count,
                        count,
                    )
                },
            ),
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
