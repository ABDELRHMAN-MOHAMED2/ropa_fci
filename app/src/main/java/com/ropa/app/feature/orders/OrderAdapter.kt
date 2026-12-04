package com.ropa.app.feature.orders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.R
import com.ropa.app.core.util.setEgp
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.databinding.ItemOrderBinding
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * My Orders rows (Figma 186:3415). Renders one card per order and keeps
 * the expanded/collapsed state of its item lines; logic stays in
 * [OrdersViewModel].
 */
class OrderAdapter(
    private val onTrackClick: (OrderEntity) -> Unit,
) : ListAdapter<OrderAdapter.Item, OrderAdapter.Holder>(Diff) {

    data class Item(
        val order: OrderEntity,
        val statusLabel: String,
        val statusRes: Int,
        val meta: String,
        val itemsText: String,
    )

    /** Orders whose item lines are currently expanded. */
    var expandedIds: Set<String> = emptySet()
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemOrderBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Item) {
            val ctx = binding.root.context
            binding.textNumber.text = ctx.getString(R.string.order_number, item.order.id)
            binding.textTotal.setEgp(item.order.totalEgp)
            binding.textMeta.text = item.meta

            binding.textStatus.text = item.statusLabel
            val (pillBg, pillText) = pillFor(item.order.status)
            binding.textStatus.setBackgroundResource(pillBg)
            binding.textStatus.setTextColor(ctx.getColor(pillText))

            val expanded = item.order.id in expandedIds
            binding.itemsBlock.visibility =
                if (expanded) android.view.View.VISIBLE else android.view.View.GONE
            binding.textItems.text = item.itemsText
            binding.btnDetails.setText(
                if (expanded) R.string.orders_hide_details else R.string.orders_details,
            )

            binding.btnTrack.setOnClickListener { onTrackClick(item.order) }
            binding.btnDetails.setOnClickListener { toggleExpanded(item.order.id) }
            binding.cardRoot.setOnClickListener { toggleExpanded(item.order.id) }
        }

        private fun toggleExpanded(orderId: String) {
            expandedIds = if (orderId in expandedIds) expandedIds - orderId
            else expandedIds + orderId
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

    companion object {
        /**
         * Maps an orders + their lines into render items. [countLabel]
         * resolves "%1$d product(s)" from resources (AR + EN).
         */
        fun map(
            orders: List<OrderEntity>,
            itemsByOrder: Map<String, List<com.ropa.app.data.local.OrderItemEntity>>,
            locale: Locale,
            statusLabels: Map<String, String>,
            countLabel: (Int) -> String,
        ): List<Item> = orders.map { order ->
            val lines = itemsByOrder[order.id].orEmpty()
            val date = if (order.createdAt > 0L) {
                DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(order.createdAt))
            } else {
                ""
            }
            Item(
                order = order,
                statusLabel = statusLabels[order.status] ?: order.status,
                statusRes = 0,
                meta = listOf(date, countLabel(order.itemCount))
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                itemsText = lines.joinToString("\n") { "${it.name} × ${it.quantity}" },
            )
        }
    }
}
