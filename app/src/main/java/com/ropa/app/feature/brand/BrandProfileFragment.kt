package com.ropa.app.feature.brand

import android.content.Intent
import android.net.Uri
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
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentBrandProfileBinding
import com.ropa.app.feature.common.ProductCardAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/** Brand profile (derived from flows, reusing Figma User tokens). */
@AndroidEntryPoint
class BrandProfileFragment : Fragment() {

    private var _binding: FragmentBrandProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BrandProfileViewModel by viewModels()

    private val adapter by lazy {
        ProductCardAdapter(
            onProductClick = { viewModel.onProductClick(it.id) },
            onFavoriteClick = { viewModel.onFavoriteClick(it) },
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentBrandProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerProducts.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.rowPolicies.setOnClickListener { viewModel.onPoliciesClick() }
        binding.btnWhatsapp.setOnClickListener { viewModel.onWhatsappClick() }
        binding.btnCall.setOnClickListener { viewModel.onCallClick() }
        binding.btnInstagram.setOnClickListener { viewModel.onInstagramClick() }
        binding.btnWebsite.setOnClickListener { viewModel.onWebsiteClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is BrandProfileViewModel.Event.OpenProduct ->
                                findNavController().navigate(
                                    R.id.product_detail,
                                    bundleOf("productId" to event.productId),
                                )
                            BrandProfileViewModel.Event.OpenPolicies ->
                                findNavController().navigate(
                                    R.id.policy,
                                    bundleOf("type" to "shipping"),
                                )
                            is BrandProfileViewModel.Event.OpenLink -> openLink(event.url)
                            is BrandProfileViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: BrandProfileViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val brand = (state.ui as? UiState.Success)?.data ?: return
        binding.textLogo.text = brand.name.trim().take(1).uppercase(Locale.getDefault())
        binding.textName.text = brand.name
        binding.textBio.text = brand.bio?.takeIf { it.isNotBlank() }
            ?: getString(R.string.brand_not_found)
        binding.textMeta.text = listOfNotNull(
            brand.city?.takeIf { it.isNotBlank() },
            String.format(Locale.ENGLISH, "%.1f", brand.rating) + " ★",
            getString(R.string.cart_item_count, brand.productCount),
        ).joinToString(" · ")

        adapter.favoriteIds = state.favoriteIds
        adapter.submitList(state.products)
    }

    private fun openLink(value: String) {
        val intent = when {
            value.startsWith("http", ignoreCase = true) ->
                Intent(Intent.ACTION_VIEW, Uri.parse(value))
            value.contains("@") ->
                Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$value")
                }
            value.startsWith("+") || value.firstOrNull()?.isDigit() == true ->
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$value"))
            else -> {
                val url = if (value.contains("instagram", ignoreCase = true)) {
                    value
                } else {
                    "https://instagram.com/${value.trimStart('@')}"
                }
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            }
        }
        runCatching { startActivity(intent) }.onFailure {
            Snackbar.make(binding.root, R.string.feature_soon, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
