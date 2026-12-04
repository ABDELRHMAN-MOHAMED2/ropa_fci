package com.ropa.app.feature.admin.dashboard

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
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentAdminDashboardBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/** Brand-owner dashboard (flows 13:3920 / 13:4046). */
@AndroidEntryPoint
class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminDashboardViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnProducts.setOnClickListener { viewModel.onProductsClick() }
        binding.btnOrders.setOnClickListener { viewModel.onOrdersClick() }
        binding.btnAnalysis.setOnClickListener { viewModel.onAnalysisClick() }
        binding.btnRequests.setOnClickListener { viewModel.onRequestsClick() }
        binding.btnSizeGuide.setOnClickListener { viewModel.onSizeGuideClick() }
        binding.btnReturns.setOnClickListener { viewModel.onReturnsClick() }
        binding.btnNotifications.setOnClickListener { viewModel.onNotificationsClick() }
        binding.textBrand.setOnClickListener { viewModel.onBrandClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event -> handle(event) }
                }
            }
        }
    }

    private fun handle(event: AdminDashboardViewModel.Event) {
        when (event) {
            AdminDashboardViewModel.Event.OpenProducts ->
                findNavController().navigate(R.id.admin_products)
            AdminDashboardViewModel.Event.OpenOrders ->
                findNavController().navigate(R.id.admin_orders)
            AdminDashboardViewModel.Event.OpenAnalysis ->
                findNavController().navigate(R.id.admin_analysis)
            AdminDashboardViewModel.Event.OpenRequests ->
                findNavController().navigate(R.id.admin_requests)
            AdminDashboardViewModel.Event.OpenSizeGuide ->
                findNavController().navigate(R.id.admin_size_guide)
            AdminDashboardViewModel.Event.OpenReturns ->
                findNavController().navigate(
                    R.id.policy,
                    bundleOf("brandId" to viewModel.state.value.brandId, "type" to "returns"),
                )
            AdminDashboardViewModel.Event.OpenNotifications ->
                findNavController().navigate(R.id.admin_notifications)
            is AdminDashboardViewModel.Event.OpenBrand ->
                findNavController().navigate(
                    R.id.brand_profile,
                    bundleOf("brandId" to event.brandId),
                )
        }
    }

    private fun render(state: AdminDashboardViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        val brand = (state.ui as? UiState.Success)?.data ?: return
        binding.textBrand.text = brand.name
        binding.textGreeting.text = getString(R.string.admin_greeting, state.userName)
        binding.textKpiSales.setEgp(state.salesEgp)
        binding.textKpiOrders.text = state.pendingOrders.toString()
        binding.textKpiProducts.text = state.productCount.toString()
        binding.textKpiRating.text = String.format(Locale.ENGLISH, "%.1f", state.rating)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
