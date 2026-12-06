package com.ropa.app.feature.product

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.core.util.loadProductImage
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentProductDetailBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Product detail (Figma 195:210). Renders [ProductDetailViewModel] state
 * only: gallery, sizes, compare/AI actions, reviews and the sticky bar.
 */
@AndroidEntryPoint
class ProductDetailFragment : Fragment() {

    private var _binding: FragmentProductDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProductDetailViewModel by viewModels()

    private val reviewAdapter = ReviewAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentProductDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerReviews.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerReviews.adapter = reviewAdapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnShare.setOnClickListener { viewModel.onShareClick() }
        binding.textBrand.setOnClickListener { viewModel.openBrand() }
        binding.btnSizeGuide.setOnClickListener { viewModel.onSizeGuideClick() }
        binding.btnCompare.setOnClickListener { viewModel.toggleCompare() }
        binding.btnAi.setOnClickListener { viewModel.openAi() }
        binding.btnAddToCart.setOnClickListener { viewModel.addToCart() }
        binding.btnFavorite.setOnClickListener { viewModel.toggleFavorite() }
        binding.btnWriteReview.setOnClickListener { viewModel.onWriteReviewClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is ProductDetailViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            ProductDetailViewModel.Event.AddedToCart ->
                                Snackbar.make(binding.root, R.string.product_added, Snackbar.LENGTH_SHORT).show()
                            is ProductDetailViewModel.Event.OpenAi ->
                                findNavController().navigate(
                                    R.id.ai_try_on,
                                    bundleOf("productId" to event.productId),
                                )
                            is ProductDetailViewModel.Event.OpenBrand ->
                                findNavController().navigate(
                                    R.id.brand_profile,
                                    bundleOf("brandId" to event.brandId),
                                )
                            ProductDetailViewModel.Event.OpenCompare ->
                                findNavController().navigate(R.id.compare)
                        }
                    }
                }
            }
        }
    }

    private fun render(state: ProductDetailViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val product = (state.ui as? UiState.Success)?.data ?: return

        binding.imageProduct.loadProductImage(product.imageUrls.firstOrNull { it.isNotBlank() })
        binding.textBrand.text = product.brandName
        binding.textName.text = product.name
        binding.textPrice.setEgp(product.priceEgp)

        val hasOldPrice = product.oldPriceEgp != null && product.oldPriceEgp!! > product.priceEgp
        binding.textOldPrice.visibility = if (hasOldPrice) View.VISIBLE else View.GONE
        if (hasOldPrice) {
            binding.textOldPrice.setEgp(product.oldPriceEgp!!)
            binding.textOldPrice.paintFlags =
                binding.textOldPrice.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
        }
        binding.badgeDiscount.visibility = if (hasOldPrice) View.VISIBLE else View.GONE

        binding.textStock.text = if (product.stock > 0) {
            getString(R.string.product_in_stock, product.stock)
        } else {
            getString(R.string.product_out_of_stock)
        }
        binding.textRating.text = getString(
            R.string.product_rating_count,
            String.format(Locale.ENGLISH, "%.1f", product.rating),
            product.reviewCount,
        )
        binding.textDescription.text =
            product.description?.takeIf { it.isNotBlank() }
                ?: getString(R.string.product_no_similar)

        renderSizes(product.sizes, state.selectedSize)

        binding.btnCompare.text = getString(
            if (state.inCompare) R.string.action_done else R.string.product_compare,
        )

        val reviews = ReviewAdapter.map(state.reviews, Locale.getDefault())
        reviewAdapter.submitList(reviews)
        binding.textReviewsTitle.text =
            getString(R.string.product_reviews_count, product.reviewCount)
        binding.textNoReviews.visibility = if (reviews.isEmpty()) View.VISIBLE else View.GONE

        binding.iconFavorite.setImageResource(
            if (state.isFavorite) R.drawable.icon_heart_filled else R.drawable.icon_heart,
        )
        binding.iconFavorite.contentDescription = getString(
            if (state.isFavorite) R.string.product_saved else R.string.product_save,
        )
    }

    /** (Re)builds the size pills once per product, keeping the selection. */
    private fun renderSizes(sizes: List<String>, selected: String?) {
        val binding = _binding ?: return
        if (binding.sizeGroup.childCount != sizes.size) {
            binding.sizeGroup.removeAllViews()
            val ctx = requireContext()
            sizes.forEach { size ->
                val chip = LayoutInflater.from(ctx)
                    .inflate(R.layout.view_size_chip, binding.sizeGroup, false) as Chip
                chip.text = size
                chip.setOnClickListener { viewModel.selectSize(size) }
                binding.sizeGroup.addView(chip)
            }
        }
        for (i in 0 until binding.sizeGroup.childCount) {
            val chip = binding.sizeGroup.getChildAt(i) as? Chip ?: continue
            chip.isChecked = chip.text?.toString() == selected
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
