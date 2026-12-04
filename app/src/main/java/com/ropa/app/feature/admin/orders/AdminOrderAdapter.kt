package com.ropa.app.feature.admin.orders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.R
import com.ropa.app.core.util.setEgp
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.databinding.ItemAdminOrderBinding

/** Rendering only: the review intent goes to [AdminOrdersViewModel]. */
class AdminOrderAdapter(
    private val onReview: (String) -> Unit,
) : ListAdapter<AdminOrderAdapter.Item, AdminOrderAdapter.Holder>(Diff) {

    data class Item(
        val order: OrderEntity,
        val statusLabel: String,
        val countLabel: String,
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemAdminOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(
        private val binding: ItemAdminOrderBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Item) {
            val ctx = binding.root.context
            binding.textNumber.text = ctx.getString(R.string.order_number, item.order.id)
            binding.textTotal.setEgp(item.order.totalEgp)
            binding.textMeta.text = item.countLabel
            binding.textStatus.text = item.statusLabel
            val (bg, fg) = pillFor(item.order.status)
            binding.textStatus.setBackgroundResource(bg)
            binding.textStatus.setTextColor(ctx.getColor(fg))
            binding.btnReview.setOnClickListener { onReview(item.order.id) }
        }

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
    }

    private object Diff : DiffUtil.ItemCallback<Item>() {
        override fun areItemsTheSame(a: Item, b: Item) = a.order.id == b.order.id
        override fun areContentsTheSame(a: Item, b: Item) = a == b
    }
}
