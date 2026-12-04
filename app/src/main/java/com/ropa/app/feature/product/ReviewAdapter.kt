package com.ropa.app.feature.product

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.data.local.ReviewEntity
import com.ropa.app.databinding.ItemReviewBinding
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Review cards on the product detail screen (flows 4:3351). Rendering only. */
class ReviewAdapter : ListAdapter<ReviewAdapter.Item, ReviewAdapter.Holder>(Diff) {

    data class Item(
        val review: ReviewEntity,
        val initial: String,
        val date: String,
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    class Holder(
        private val binding: ItemReviewBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Item) {
            binding.textAvatar.text = item.initial
            binding.textName.text = item.review.userName
            binding.textRating.text = item.review.rating.toString()
            binding.textDate.text = item.date
            binding.textBody.text = item.review.body.orEmpty().ifBlank {
                binding.root.context.getString(com.ropa.app.R.string.product_no_reviews)
            }
            binding.textBody.visibility =
                if (item.review.body.isNullOrBlank()) android.view.View.GONE
                else android.view.View.VISIBLE
        }
    }

    private object Diff : DiffUtil.ItemCallback<Item>() {
        override fun areItemsTheSame(a: Item, b: Item) = a.review.id == b.review.id
        override fun areContentsTheSame(a: Item, b: Item) = a == b
    }

    companion object {
        /** Maps entities to render items (initial + localized date). */
        fun map(reviews: List<ReviewEntity>, locale: Locale): List<Item> = reviews.map { r ->
            Item(
                review = r,
                initial = r.userName.trim().take(1).ifBlank { "?" },
                date = if (r.createdAt > 0L) {
                    DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
                        .format(Date(r.createdAt))
                } else {
                    ""
                },
            )
        }
    }
}
