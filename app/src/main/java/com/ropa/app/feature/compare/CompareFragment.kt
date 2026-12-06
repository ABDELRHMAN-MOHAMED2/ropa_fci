package com.ropa.app.feature.compare

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import com.ropa.app.core.util.loadProductImage
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.databinding.FragmentCompareBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/** Compare screen (Figma 186:3242). Renders 1–3 product columns. */
@AndroidEntryPoint
class CompareFragment : Fragment() {

    private var _binding: FragmentCompareBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CompareViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCompareBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnClear.setOnClickListener { viewModel.clear() }
        binding.btnBrowse.setOnClickListener { viewModel.onBrowseClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            CompareViewModel.Event.OpenSearch ->
                                findNavController().navigate(R.id.search)
                            CompareViewModel.Event.AddedToCart ->
                                Snackbar.make(binding.root, R.string.product_added, Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: CompareViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        if (state.isEmpty) {
            binding.contentMain.visibility = View.GONE
            binding.emptyBlock.visibility = View.VISIBLE
            return
        }
        binding.contentMain.visibility = View.VISIBLE
        binding.emptyBlock.visibility = View.GONE

        val products = (state.ui as? UiState.Success)?.data.orEmpty()
        val cols = intArrayOf(R.id.col_1, R.id.col_2, R.id.col_3)
        val names = intArrayOf(R.id.name_1, R.id.name_2, R.id.name_3)
        val removes = intArrayOf(R.id.remove_1, R.id.remove_2, R.id.remove_3)
        val prices = intArrayOf(R.id.price_1, R.id.price_2, R.id.price_3)
        val brands = intArrayOf(R.id.brand_1, R.id.brand_2, R.id.brand_3)
        val sizes = intArrayOf(R.id.sizes_1, R.id.sizes_2, R.id.sizes_3)
        val stocks = intArrayOf(R.id.stock_1, R.id.stock_2, R.id.stock_3)
        val ratings = intArrayOf(R.id.rating_1, R.id.rating_2, R.id.rating_3)
        val categories = intArrayOf(R.id.category_1, R.id.category_2, R.id.category_3)
        val buys = intArrayOf(R.id.buy_1, R.id.buy_2, R.id.buy_3)

        val images = intArrayOf(R.id.image_product_1, R.id.image_product_2, R.id.image_product_3)

        for (i in 0..2) {
            val col = binding.root.findViewById<MaterialCardView>(cols[i])
            val product = products.getOrNull(i)
            col.visibility = if (product == null) View.GONE else View.VISIBLE
            if (product == null) continue

            binding.root.findViewById<ImageView>(images[i])
                .loadProductImage(product.imageUrls.firstOrNull { it.isNotBlank() })
            binding.root.findViewById<TextView>(names[i]).text = product.name
            binding.root.findViewById<TextView>(brands[i]).text = product.brandName
            binding.root.findViewById<TextView>(prices[i]).setEgp(product.priceEgp)
            binding.root.findViewById<TextView>(sizes[i]).text =
                product.sizes.joinToString(" · ").ifBlank { getString(R.string.state_empty_desc) }
            binding.root.findViewById<TextView>(stocks[i]).text = product.stock.toString()
            binding.root.findViewById<TextView>(ratings[i]).text = String.format(
                Locale.ENGLISH, "%.1f", product.rating,
            )
            binding.root.findViewById<TextView>(categories[i]).text = product.category

            binding.root.findViewById<ImageButton>(removes[i]).setOnClickListener {
                viewModel.remove(product.id)
            }
            binding.root.findViewById<MaterialButton>(buys[i]).apply {
                visibility = View.VISIBLE
                setOnClickListener { viewModel.addToCart(product) }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
