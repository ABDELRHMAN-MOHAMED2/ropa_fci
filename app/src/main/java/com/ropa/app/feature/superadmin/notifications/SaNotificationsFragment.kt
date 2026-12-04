package com.ropa.app.feature.superadmin.notifications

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
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentSaListBinding
import com.ropa.app.feature.superadmin.dashboard.SaRow
import com.ropa.app.feature.superadmin.dashboard.SaRowAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Platform alerts (flow 30:4638). */
@AndroidEntryPoint
class SaNotificationsFragment : Fragment() {

    private var _binding: FragmentSaListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaNotificationsViewModel by viewModels()
    private var items: List<SaNotificationsViewModel.Item> = emptyList()
    private val adapter = SaRowAdapter(onItemClick = { row ->
        items.firstOrNull { it.key == row.id }?.let(viewModel::onItemClick)
    })

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.textAppBarTitle.setText(R.string.nav_notifications)
        binding.textSummary.setText(R.string.admin_notifications_desc)
        binding.textNote.text = ""
        binding.btnBack.visibility = View.GONE
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            SaNotificationsViewModel.Event.OpenRequests ->
                                findNavController().navigate(R.id.sa_requests)
                            is SaNotificationsViewModel.Event.OpenOrder ->
                                findNavController().navigate(
                                    R.id.sa_order_detail,
                                    bundleOf("orderId" to event.orderId),
                                )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SaNotificationsViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)

        items = (state.ui as? UiState.Success)?.data.orEmpty()
        binding.textEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (state.isEmpty) View.GONE else View.VISIBLE
        binding.textEmpty.setText(R.string.sa_notifications_empty)
        adapter.submitList(items.map {
            SaRow(
                id = it.key,
                title = it.title,
                subtitle = it.subtitle,
            )
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
