package com.ropa.app.feature.superadmin.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.ropa.app.R
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentSaDashboardBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Super Admin dashboard (flow 35:6784). */
@AndroidEntryPoint
class SaDashboardFragment : Fragment() {

    private var _binding: FragmentSaDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaDashboardViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBrands.setOnClickListener { viewModel.onBrandsClick() }
        binding.btnRequests.setOnClickListener { viewModel.onRequestsClick() }
        binding.btnOrders.setOnClickListener { viewModel.onOrdersClick() }
        binding.btnFinance.setOnClickListener { viewModel.onFinanceClick() }
        binding.btnCatalog.setOnClickListener { viewModel.onCatalogClick() }
        binding.btnAi.setOnClickListener { viewModel.onAiClick() }
        binding.btnSettings.setOnClickListener { viewModel.onSettingsClick() }
        binding.btnAlerts.setOnClickListener { viewModel.onAlertsClick() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        val destination = when (event) {
                            SaDashboardViewModel.Event.OpenBrands -> R.id.sa_brands
                            SaDashboardViewModel.Event.OpenRequests -> R.id.sa_requests
                            SaDashboardViewModel.Event.OpenOrders -> R.id.sa_orders
                            SaDashboardViewModel.Event.OpenFinance -> R.id.sa_finance
                            SaDashboardViewModel.Event.OpenCatalog -> R.id.sa_catalog
                            SaDashboardViewModel.Event.OpenAi -> R.id.sa_ai_usage
                            SaDashboardViewModel.Event.OpenSettings -> R.id.sa_settings
                            SaDashboardViewModel.Event.OpenAlerts -> R.id.sa_notifications
                        }
                        findNavController().navigate(destination)
                    }
                }
            }
        }
    }

    private fun render(state: SaDashboardViewModel.State) {
        val binding = _binding ?: return
        binding.stateful.showContent()
        binding.textGmv.setEgp(state.gmv)
        binding.textProfit.setEgp(state.profit)
        binding.textBrands.text = getString(
            R.string.sa_active_brands,
            state.activeBrands,
        ) + " · " + getString(R.string.sa_pending_brands, state.pendingBrands)
        binding.textAi.text = getString(R.string.sa_ai_attempts, state.aiAttempts)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
