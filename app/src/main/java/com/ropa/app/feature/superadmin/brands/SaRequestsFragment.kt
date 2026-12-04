package com.ropa.app.feature.superadmin.brands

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
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentSaRequestsBinding
import com.ropa.app.databinding.ItemSaRequestBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Requests (flow 33:5409): approve or cancel pending brands and products. */
@AndroidEntryPoint
class SaRequestsFragment : Fragment() {

    private var _binding: FragmentSaRequestsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SaRequestsViewModel by viewModels()
    private val adapter = RequestAdapter(
        onDecide = { item, approve -> viewModel.decide(item, approve) },
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSaRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerRequests.adapter = adapter
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is SaRequestsViewModel.Event.Message ->
                                Snackbar.make(binding.root, event.message.format(), Snackbar.LENGTH_SHORT).show()
                            is SaRequestsViewModel.Event.OpenBrand -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SaRequestsViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(loading = loading, error = error, onRetry = viewModel::retry)
        binding.textEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        binding.recyclerRequests.visibility = if (state.isEmpty) View.GONE else View.VISIBLE
        adapter.submitList((state.ui as? UiState.Success)?.data.orEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class RequestAdapter(
        private val onDecide: (SaRequestsViewModel.Item, Boolean) -> Unit,
    ) : ListAdapter<SaRequestsViewModel.Item, RequestAdapter.Holder>(Diff) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemSaRequestBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

        inner class Holder(
            private val binding: ItemSaRequestBinding,
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(item: SaRequestsViewModel.Item) {
                binding.textTitle.text = item.title.format()
                binding.textSubtitle.text = item.subtitle.format()
                binding.btnApprove.setOnClickListener { onDecide(item, true) }
                binding.btnCancel.setOnClickListener { onDecide(item, false) }
            }
        }

        private object Diff : DiffUtil.ItemCallback<SaRequestsViewModel.Item>() {
            override fun areItemsTheSame(
                a: SaRequestsViewModel.Item,
                b: SaRequestsViewModel.Item,
            ) = a.id == b.id && a.kind == b.kind

            override fun areContentsTheSame(
                a: SaRequestsViewModel.Item,
                b: SaRequestsViewModel.Item,
            ) = a == b
        }
    }
}
