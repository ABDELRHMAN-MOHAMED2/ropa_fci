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
import androidx.recyclerview.widget.LinearLayoutManager
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentAdminOrdersBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Admin orders (flows 13:4108 / 15:4726 / 16:4777). */
@AndroidEntryPoint
class AdminOrdersFragment : Fragment() {

    private var _binding: FragmentAdminOrdersBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminOrdersViewModel by viewModels()

    private val adapter by lazy {
        AdminOrderAdapter(onReview = { viewModel.onReview(it) })
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerOrders.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.filterGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val filter = when (checkedId) {
                R.id.filter_pending -> "pending"
                R.id.filter_progress -> "progress"
                R.id.filter_shipped -> "shipped"
                else -> ""
            }
            viewModel.onFilter(filter)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminOrdersViewModel.Event.OpenReview ->
                                findNavController().navigate(
                                    R.id.admin_order_review,
                                    bundleOf("orderId" to event.orderId),
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminOrdersViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        if (state.isEmpty) {
            binding.contentMain.visibility = View.GONE
            binding.emptyBlock.visibility = View.VISIBLE
            return
        }
        binding.contentMain.visibility = View.VISIBLE
        binding.emptyBlock.visibility = View.GONE

        val ctx = requireContext()
        val labels = mapOf(
            "pending" to ctx.getString(R.string.status_pending),
            "confirmed" to ctx.getString(R.string.status_confirmed),
            "in_progress" to ctx.getString(R.string.status_in_progress),
            "shipped" to ctx.getString(R.string.status_shipped),
            "delivered" to ctx.getString(R.string.status_delivered),
            "canceled" to ctx.getString(R.string.status_canceled),
        )
        val orders = (state.ui as? UiState.Success)?.data.orEmpty()
        adapter.submitList(orders.map { order ->
            AdminOrderAdapter.Item(
                order = order,
                statusLabel = labels[order.status] ?: order.status,
                countLabel = ctx.getString(
                    if (order.itemCount == 1) R.string.order_item_count else R.string.order_items_count,
                    order.itemCount,
                ),
            )
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
