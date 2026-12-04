package com.ropa.app.feature.superadmin.brands

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.R
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.databinding.ItemSaBrandBinding

/** Rendering only: governance intents go to [SaBrandsViewModel]. */
class SaBrandAdapter(
    private val onAction: (BrandEntity, SaBrandsViewModel.Action) -> Unit,
    private val statusLabel: (BrandEntity) -> String,
) : ListAdapter<BrandEntity, SaBrandAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemSaBrandBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(
        private val binding: ItemSaBrandBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(brand: BrandEntity) {
            val ctx = binding.root.context
            binding.textName.text = brand.name
            binding.textLogo.text = brand.name.trim().take(1).uppercase()
            binding.textMeta.text = listOfNotNull(
                brand.city,
                ctx.getString(R.string.admin_products_count, brand.productCount),
            ).joinToString(" · ")
            binding.textStatus.text = statusLabel(brand)

            binding.btnApprove.text = ctx.getString(R.string.sa_approve)
            binding.btnApprove.isEnabled = !brand.isApproved
            binding.btnSuspend.setText(
                if (brand.isSuspended) R.string.sa_unsuspend else R.string.sa_suspend,
            )
            binding.btnFeature.setText(
                if (brand.featured) R.string.sa_unfeature else R.string.sa_feature,
            )
            binding.cardRoot.setOnClickListener { onAction(brand, SaBrandsViewModel.Action.OPEN) }
            binding.btnApprove.setOnClickListener { onAction(brand, SaBrandsViewModel.Action.APPROVE) }
            binding.btnSuspend.setOnClickListener { onAction(brand, SaBrandsViewModel.Action.SUSPEND) }
            binding.btnFeature.setOnClickListener { onAction(brand, SaBrandsViewModel.Action.FEATURE) }
            binding.btnRemove.setOnClickListener { onAction(brand, SaBrandsViewModel.Action.REMOVE) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<BrandEntity>() {
        override fun areItemsTheSame(a: BrandEntity, b: BrandEntity) = a.id == b.id
        override fun areContentsTheSame(a: BrandEntity, b: BrandEntity) = a == b
    }
}
