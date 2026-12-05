package com.ropa.app.feature.admin.products

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.ropa.app.R
import com.ropa.app.core.util.setEgp
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.databinding.ItemAdminProductBinding

/** Rendering only: edit / withdraw intents go to [AdminProductsViewModel]. */
class AdminProductAdapter(
    private val onAction: (ProductEntity) -> Unit,
    private val pendingOnly: Boolean,
) : ListAdapter<ProductEntity, AdminProductAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemAdminProductBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(
        private val binding: ItemAdminProductBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: ProductEntity) {
            val ctx = binding.root.context
            val imageUrl = product.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }
            if (imageUrl != null) {
                binding.imageProduct.setPadding(0, 0, 0, 0)
                binding.imageProduct.scaleType = ImageView.ScaleType.CENTER_CROP
                binding.imageProduct.load(imageUrl) {
                    crossfade(true)
                    placeholder(R.drawable.bg_image_placeholder)
                    error(R.drawable.icon_tag)
                }
            } else {
                val pad = ctx.resources.getDimensionPixelSize(R.dimen.space_16)
                binding.imageProduct.setPadding(pad, pad, pad, pad)
                binding.imageProduct.scaleType = ImageView.ScaleType.FIT_CENTER
                binding.imageProduct.setImageResource(R.drawable.icon_tag)
            }
            binding.textName.text = product.name
            binding.textPrice.setEgp(product.priceEgp)
            binding.textMeta.text = if (pendingOnly) {
                ctx.getString(R.string.admin_pending_approval)
            } else {
                ctx.getString(R.string.product_in_stock, product.stock)
            }
            binding.btnAction.setImageResource(
                if (pendingOnly) R.drawable.icon_trash else R.drawable.icon_arrow_left,
            )
            binding.btnAction.contentDescription = ctx.getString(
                if (pendingOnly) R.string.admin_withdraw else R.string.action_edit,
            )
            binding.cardRoot.setOnClickListener { onAction(product) }
            binding.btnAction.setOnClickListener { onAction(product) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<ProductEntity>() {
        override fun areItemsTheSame(a: ProductEntity, b: ProductEntity) = a.id == b.id
        override fun areContentsTheSame(a: ProductEntity, b: ProductEntity) = a == b
    }
}
