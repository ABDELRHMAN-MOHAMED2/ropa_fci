package com.ropa.app.feature.admin.products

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
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentAdminProductsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** My products / approval requests (flows 13:4069 / 14:4531). */
@AndroidEntryPoint
class AdminProductsFragment : Fragment() {

    private var _binding: FragmentAdminProductsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminProductsViewModel by viewModels()
    private lateinit var adapter: AdminProductAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = AdminProductAdapter(
            onAction = { viewModel.onAction(it) },
            pendingOnly = viewModel.state.value.pendingOnly,
        )
        binding.recyclerProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerProducts.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnAdd.setOnClickListener { viewModel.onAddClick() }
        binding.btnEmptyAction.setOnClickListener { viewModel.onAddClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminProductsViewModel.Event.OpenEditor ->
                                findNavController().navigate(
                                    R.id.admin_product_editor,
                                    bundleOf(
                                        "productId" to event.productId,
                                        "pending" to viewModel.state.value.pendingOnly,
                                    ),
                                )
                            is AdminProductsViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            AdminProductsViewModel.Event.Added -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminProductsViewModel.State) {
        val binding = _binding ?: return
        val addVisibility = if (state.pendingOnly) View.VISIBLE else View.GONE
        binding.btnAdd.visibility = addVisibility
        binding.btnEmptyAction.visibility = addVisibility
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        if (state.isEmpty) {
            binding.contentMain.visibility = View.GONE
            binding.emptyBlock.visibility = View.VISIBLE
            binding.textEmptyTitle.setText(
                if (state.pendingOnly) R.string.admin_requests_empty
                else R.string.admin_products_empty,
            )
            binding.textEmptyDesc.setText(
                if (state.pendingOnly) R.string.admin_requests_empty_desc
                else R.string.admin_products_empty_desc,
            )
            binding.btnEmptyAction.setText(
                if (state.pendingOnly) R.string.admin_request_product
                else R.string.admin_add_product,
            )
            return
        }
        binding.contentMain.visibility = View.VISIBLE
        binding.emptyBlock.visibility = View.GONE

        val products = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textTitle.setText(
            if (state.pendingOnly) R.string.nav_requests else R.string.admin_products,
        )
        binding.btnAdd.setText(
            if (state.pendingOnly) R.string.admin_request_product else R.string.admin_add_product,
        )
        adapter.submitList(products)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
