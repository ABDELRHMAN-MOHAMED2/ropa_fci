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
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentSaOrdersBinding
import com.ropa.app.databinding.ItemSaOrderBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Global orders (flows 31:4754 / 34:5621 / 34:5838). */
@AndroidEntryPoint
class SaOrdersFragment : Fragment() {

    private var _binding: FragmentSaOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaOrdersViewModel by viewModels()
    private val adapter = OrderAdapter(onBreakdown = { viewModel.onBreakdown(it.order.id) })

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerOrders.adapter = adapter
        binding.filterGroup.addOnButtonCheckedListener { _, checkedId, checked ->
            if (!checked) return@addOnButtonCheckedListener
            viewModel.onFilter(
                when (checkedId) {
                    R.id.sa_filter_active -> "active"
                    R.id.sa_filter_canceled -> "canceled"
                    else -> "all"
                },
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaOrdersViewModel.Event.OpenDetail ->
                                findNavController().navigate(
                                    R.id.sa_order_detail,
                                    bundleOf("orderId" to event.orderId),
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SaOrdersViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)
        binding.textEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        binding.recyclerOrders.visibility = if (state.isEmpty) View.GONE else View.VISIBLE

        val ctx = requireContext()
        val labels = mapOf(
            "pending" to R.string.status_pending,
            "confirmed" to R.string.status_confirmed,
            "in_progress" to R.string.status_in_progress,
            "shipped" to R.string.status_shipped,
            "delivered" to R.string.status_delivered,
            "canceled" to R.string.status_canceled,
        )
        adapter.submitList(
            (state.ui as? UiState.Success)?.data.orEmpty().map { item ->
                item.copy(statusLabel = ctx.getString(labels[item.order.status] ?: R.string.status_pending))
            },
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class OrderAdapter(
        private val onBreakdown: (SaOrdersViewModel.Item) -> Unit,
    ) : ListAdapter<SaOrdersViewModel.Item, OrderAdapter.Holder>(Diff) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemSaOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

        inner class Holder(
            private val binding: ItemSaOrderBinding,
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(item: SaOrdersViewModel.Item) {
                val ctx = binding.root.context
                binding.textNumber.text = ctx.getString(R.string.order_number, item.order.id)
                binding.textTotal.setEgp(item.order.totalEgp)
                binding.textBrands.text = item.brands.ifBlank { ctx.getString(R.string.admin_my_brand) }
                binding.textStatus.text = item.statusLabel
                binding.btnBreakdown.setOnClickListener { onBreakdown(item) }
                binding.cardRoot.setOnClickListener { onBreakdown(item) }
            }
        }

        private object Diff : DiffUtil.ItemCallback<SaOrdersViewModel.Item>() {
            override fun areItemsTheSame(
                a: SaOrdersViewModel.Item,
                b: SaOrdersViewModel.Item,
            ) = a.order.id == b.order.id

            override fun areContentsTheSame(
                a: SaOrdersViewModel.Item,
                b: SaOrdersViewModel.Item,
            ) = a == b
        }
    }
}
