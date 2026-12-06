package com.ropa.app.feature.listing

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.core.util.loadProductImage
import com.ropa.app.R
import com.ropa.app.core.util.setEgp
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.databinding.ItemProductRowBinding
import java.util.Locale

/**
 * Vertical product row used by the Search/listing screen (Figma 185:1402).
 * Rendering only - favourite persistence lives in [ListingViewModel].
 */
class ProductRowAdapter(
    private val onProductClick: (ProductEntity) -> Unit,
    private val onFavoriteClick: (ProductEntity) -> Unit,
) : ListAdapter<ProductEntity, ProductRowAdapter.Holder>(Diff) {

    /** Product ids currently marked as favorite (rendered as a filled heart). */
    var favoriteIds: Set<String> = emptySet()
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemProductRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemProductRowBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: ProductEntity) {
            binding.imageProduct.loadProductImage(product.imageUrls.firstOrNull { it.isNotBlank() })
            val ctx = binding.root.context
            binding.textBrand.text = product.brandName.ifBlank { ctx.getString(R.string.app_name) }
            binding.textName.text = product.name
            binding.textRating.text = ctx.getString(
                R.string.product_rating_count,
                String.format(Locale.ENGLISH, "%.1f", product.rating),
                product.reviewCount,
            )
            binding.textPrice.setEgp(product.priceEgp)

            val hasOldPrice = product.oldPriceEgp != null && product.oldPriceEgp!! > product.priceEgp
            binding.textOldPrice.visibility =
                if (hasOldPrice) android.view.View.VISIBLE else android.view.View.GONE
            if (hasOldPrice) binding.textOldPrice.setEgp(product.oldPriceEgp!!)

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
}
