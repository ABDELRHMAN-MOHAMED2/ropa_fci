package com.ropa.app.feature.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.databinding.ItemBrandCardBinding

/**
 * Horizontal brand chip row on Home ("Brands to know"). Purely visual -
 * click handling is forwarded to [HomeViewModel] by the fragment.
 */
class BrandAdapter(
    private val onBrandClick: (BrandEntity) -> Unit,
) : ListAdapter<BrandEntity, BrandAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemBrandCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemBrandCardBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(brand: BrandEntity) {
            binding.name.text = brand.name
            binding.root.setOnClickListener { onBrandClick(brand) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<BrandEntity>() {
        override fun areItemsTheSame(a: BrandEntity, b: BrandEntity) = a.id == b.id
        override fun areContentsTheSame(a: BrandEntity, b: BrandEntity) = a == b
    }
}
