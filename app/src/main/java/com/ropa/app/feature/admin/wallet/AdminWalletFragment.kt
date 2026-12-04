package com.ropa.app.feature.admin.wallet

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
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.databinding.FragmentAdminWalletBinding
import com.ropa.app.databinding.ItemTransactionBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Wallet / payouts (flows 13:4438 / 16:4995 / 16:5046 / 18:5087). */
@AndroidEntryPoint
class AdminWalletFragment : Fragment() {

    private var _binding: FragmentAdminWalletBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminWalletViewModel by viewModels()
    private val adapter = TransactionAdapter(onClick = { viewModel.onOrderClick(it.id) })

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminWalletBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerTransactions.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminWalletViewModel.Event.OpenOrder ->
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

    private fun render(state: AdminWalletViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        binding.textBalance.setEgp(state.netProfit)
        binding.textPurchases.setEgp(state.totalPurchases)
        binding.textProfit.setEgp(state.netProfit)

        val orders = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textNoTransactions.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            orders.map { order ->
                TransactionAdapter.Item(
                    order = order,
                    date = DateFormat.getDateInstance(
                        DateFormat.MEDIUM,
                        Locale.getDefault(),
                    ).format(Date(order.createdAt)),
                )
            },
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class TransactionAdapter(
        private val onClick: (OrderEntity) -> Unit,
    ) : ListAdapter<TransactionAdapter.Item, TransactionAdapter.Holder>(Diff) {

        data class Item(val order: OrderEntity, val date: String)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

        inner class Holder(
            private val binding: ItemTransactionBinding,
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(item: Item) {
                val ctx = binding.root.context
                binding.textTitle.text = ctx.getString(R.string.order_number, item.order.id)
                binding.textDate.text = listOf(
                    item.date,
                    ctx.getString(
                        if (item.order.paymentMethod == "card") R.string.pay_card else R.string.pay_cash,
                    ),
                ).joinToString(" · ")
                binding.textAmount.setEgp(item.order.totalEgp)
                binding.cardRoot.setOnClickListener { onClick(item.order) }
            }
        }

        private object Diff : DiffUtil.ItemCallback<Item>() {
            override fun areItemsTheSame(a: Item, b: Item) = a.order.id == b.order.id
            override fun areContentsTheSame(a: Item, b: Item) = a == b
        }
    }
}
