package com.ropa.app.feature.cart

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.core.util.loadProductImage
import com.ropa.app.R
import com.ropa.app.core.util.setEgp
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.databinding.ItemCartLineBinding

/**
 * Cart line rows (Figma 186:2589). Quantity/remove intents are forwarded
 * to [CartViewModel]; totals are never computed here.
 */
class CartAdapter(
    private val onQuantityChange: (CartItemEntity, Int) -> Unit,
    private val onRemove: (CartItemEntity) -> Unit,
) : ListAdapter<CartItemEntity, CartAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemCartLineBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemCartLineBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CartItemEntity) {
            binding.imageProduct.loadProductImage(item.imageUrl)
            val ctx = binding.root.context
            binding.textBrand.text = item.brandName
            binding.textName.text = item.name
            binding.textSize.visibility =
                if (item.size.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
            if (!item.size.isNullOrBlank()) {
                binding.textSize.text = ctx.getString(R.string.cart_size, item.size)
            }
            binding.textQty.text = item.quantity.toString()
            binding.textPrice.setEgp(item.priceEgp)

            binding.btnMinus.setOnClickListener { onQuantityChange(item, item.quantity - 1) }
            binding.btnPlus.setOnClickListener { onQuantityChange(item, item.quantity + 1) }
            binding.btnRemove.setOnClickListener { onRemove(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CartItemEntity>() {
        override fun areItemsTheSame(a: CartItemEntity, b: CartItemEntity) = a.id == b.id
        override fun areContentsTheSame(a: CartItemEntity, b: CartItemEntity) = a == b
    }
}
