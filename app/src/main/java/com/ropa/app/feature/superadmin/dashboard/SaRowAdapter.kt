package com.ropa.app.feature.superadmin.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.databinding.ItemSaRowBinding

/** Generic two-line row model for Super Admin lists. */
data class SaRow(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val actionLabel: String? = null,
)

/** Rendering only: intents are forwarded to the owning ViewModel. */
class SaRowAdapter(
    private val onAction: ((SaRow) -> Unit)? = null,
    private val onItemClick: ((SaRow) -> Unit)? = null,
) : ListAdapter<SaRow, SaRowAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemSaRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(
        private val binding: ItemSaRowBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: SaRow) {
            binding.textTitle.text = row.title
            binding.textSubtitle.text = row.subtitle
            binding.btnAction.visibility =
                if (row.actionLabel == null || onAction == null) android.view.View.GONE
                else android.view.View.VISIBLE
            row.actionLabel?.let { binding.btnAction.setText(it) }
            binding.btnAction.setOnClickListener { onAction?.invoke(row) }
            binding.cardRoot.setOnClickListener { onItemClick?.invoke(row) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<SaRow>() {
        override fun areItemsTheSame(a: SaRow, b: SaRow) = a.id == b.id
        override fun areContentsTheSame(a: SaRow, b: SaRow) = a == b
    }
}
