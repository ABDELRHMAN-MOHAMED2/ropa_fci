package com.ropa.app.feature.common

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
import com.ropa.app.databinding.ItemProductCardBinding

/**
 * Shared product card (Figma "Article - Product Card"). Used by Home,
 * Listing, Favorites and the brand profile. Business logic (favorite
 * persistence, navigation) stays in the ViewModels - this only renders.
 */
class ProductCardAdapter(
    private val onProductClick: (ProductEntity) -> Unit,
    private val onFavoriteClick: (ProductEntity) -> Unit,
) : ListAdapter<ProductEntity, ProductCardAdapter.Holder>(Diff) {

    /** Product ids currently marked as favorite (rendered as a filled heart). */
    var favoriteIds: Set<String> = emptySet()
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding =
            ItemProductCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemProductCardBinding,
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
                val pad = ctx.resources.getDimensionPixelSize(R.dimen.space_24)
                binding.imageProduct.setPadding(pad, pad, pad, pad)
                binding.imageProduct.scaleType = ImageView.ScaleType.FIT_CENTER
                binding.imageProduct.setImageResource(R.drawable.icon_tag)
            }
            binding.textBrand.text = product.brandName.ifBlank { ctx.getString(R.string.app_name) }
            binding.textName.text = product.name
            binding.textRating.text = ctx.getString(
                R.string.product_rating_count,
                String.format(java.util.Locale.ENGLISH, "%.1f", product.rating),
                product.reviewCount,
            )
            binding.textPrice.setEgp(product.priceEgp)

            val hasOldPrice = product.oldPriceEgp != null && product.oldPriceEgp!! > product.priceEgp
            binding.textOldPrice.visibility = if (hasOldPrice) android.view.View.VISIBLE else android.view.View.GONE
            if (hasOldPrice) {
                binding.textOldPrice.setEgp(product.oldPriceEgp!!)
                binding.textOldPrice.paintFlags =
                    binding.textOldPrice.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            }

            // Badge: discount > new (updated in the last 30 days) > local brand (185:1317).
            val isNew = product.updatedAt > 0 &&
                System.currentTimeMillis() - product.updatedAt < NEW_WINDOW_MS
            val (badgeText, badgeBg) = when {
                hasOldPrice -> ctx.getString(R.string.badge_discount) to R.drawable.bg_badge_plum
                isNew -> ctx.getString(R.string.badge_new) to R.drawable.bg_badge_sage
                else -> ctx.getString(R.string.badge_local) to R.drawable.bg_badge_cream
            }
            binding.badge.text = badgeText
            binding.badge.setBackgroundResource(badgeBg)
            binding.badge.visibility = android.view.View.VISIBLE

            val isFavorite = product.id in favoriteIds
            binding.btnFavorite.setImageResource(
                if (isFavorite) R.drawable.icon_heart_filled else R.drawable.icon_heart,
            )
            binding.btnFavorite.contentDescription = ctx.getString(
                if (isFavorite) R.string.product_saved else R.string.product_save,
            )

            binding.cardRoot.setOnClickListener { onProductClick(product) }
            binding.btnFavorite.setOnClickListener { onFavoriteClick(product) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<ProductEntity>() {
        override fun areItemsTheSame(a: ProductEntity, b: ProductEntity) = a.id == b.id
        override fun areContentsTheSame(a: ProductEntity, b: ProductEntity) = a == b
    }

    private companion object {
        /** A product refreshed within 30 days is rendered with the "New" badge. */
        const val NEW_WINDOW_MS = 30L * 24 * 60 * 60 * 1000
    }
}
