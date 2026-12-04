package com.ropa.app.feature.admin.analysis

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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.R
import com.ropa.app.core.util.EgpFormatter
import com.ropa.app.core.util.UiState
import com.ropa.app.core.util.setEgp
import com.ropa.app.databinding.FragmentAdminAnalysisBinding
import com.ropa.app.databinding.ItemAdminStatBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/** Best sellers and piece counts with revenue (flows 16:4855 / 16:4893). */
@AndroidEntryPoint
class AdminAnalysisFragment : Fragment() {

    private var _binding: FragmentAdminAnalysisBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminAnalysisViewModel by viewModels()
    private val adapter = StatAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminAnalysisBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerStats.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerStats.adapter = adapter
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
            }
        }
    }

    private fun render(state: AdminAnalysisViewModel.State) {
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

        binding.textTotalPieces.text =
            getString(R.string.admin_pieces_sold, state.totalPieces)
        adapter.submitList((state.ui as? UiState.Success)?.data.orEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /** Rendering only; all aggregation lives in [AdminAnalysisViewModel]. */
    class StatAdapter : ListAdapter<AdminAnalysisViewModel.ProductStat, StatAdapter.Holder>(Diff) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemAdminStatBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

        inner class Holder(
            private val binding: ItemAdminStatBinding,
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(stat: AdminAnalysisViewModel.ProductStat) {
                binding.textName.text = stat.name
                binding.textPieces.text =
                    binding.root.context.getString(R.string.admin_pieces_sold, stat.pieces)
                binding.textRevenue.setEgp(stat.revenueEgp)
            }
        }

        private object Diff : DiffUtil.ItemCallback<AdminAnalysisViewModel.ProductStat>() {
            override fun areItemsTheSame(
                a: AdminAnalysisViewModel.ProductStat,
                b: AdminAnalysisViewModel.ProductStat,
            ) = a.productId == b.productId

            override fun areContentsTheSame(
                a: AdminAnalysisViewModel.ProductStat,
                b: AdminAnalysisViewModel.ProductStat,
            ) = a == b
        }
    }
}
