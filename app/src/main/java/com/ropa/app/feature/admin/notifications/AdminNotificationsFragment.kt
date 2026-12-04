package com.ropa.app.feature.admin.notifications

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
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.databinding.FragmentAdminNotificationsBinding
import com.ropa.app.databinding.ItemAdminNotificationBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** Admin notifications (flow 13:4239). */
@AndroidEntryPoint
class AdminNotificationsFragment : Fragment() {

    private var _binding: FragmentAdminNotificationsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminNotificationsViewModel by viewModels()
    private val adapter = NotificationAdapter(onClick = { viewModel.onItemClick(it) })

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerNotifications.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is AdminNotificationsViewModel.Event.OpenOrder ->
                                findNavController().navigate(
                                    R.id.admin_order_review,
                                    bundleOf("orderId" to event.orderId),
                                )
                            AdminNotificationsViewModel.Event.OpenRequests ->
                                findNavController().navigate(R.id.admin_requests)
                        }
                    }
                }
            }
        }
    }

    private fun render(state: AdminNotificationsViewModel.State) {
        val binding = _binding ?: return
        val loading = state.ui is UiState.Loading
        val error = (state.ui as? UiState.Error)?.message
        binding.stateful.render(
            loading = loading,
            error = error,
            onRetry = viewModel::retry,
        )
        if (state.isEmpty) {
            binding.stateful.showEmpty(
                com.ropa.app.core.util.UiMessage.res(R.string.admin_notifications_empty),
                com.ropa.app.core.util.UiMessage.res(R.string.admin_notifications_desc),
            )
            return
        }
        adapter.submitList((state.ui as? UiState.Success)?.data.orEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class NotificationAdapter(
        private val onClick: (AdminNotificationsViewModel.Item) -> Unit,
    ) : ListAdapter<AdminNotificationsViewModel.Item, NotificationAdapter.Holder>(Diff) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemAdminNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

        inner class Holder(
            private val binding: ItemAdminNotificationBinding,
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(item: AdminNotificationsViewModel.Item) {
                binding.textTitle.text = item.title.format()
                binding.textBody.text = item.body.format()
                binding.icon.setImageResource(
                    if (item.kind == "order") R.drawable.icon_package else R.drawable.icon_tag,
                )
                binding.cardRoot.setOnClickListener { onClick(item) }
            }
        }

        private object Diff : DiffUtil.ItemCallback<AdminNotificationsViewModel.Item>() {
            override fun areItemsTheSame(
                a: AdminNotificationsViewModel.Item,
                b: AdminNotificationsViewModel.Item,
            ) = a.id == b.id

            override fun areContentsTheSame(
                a: AdminNotificationsViewModel.Item,
                b: AdminNotificationsViewModel.Item,
            ) = a == b
        }
    }
}
