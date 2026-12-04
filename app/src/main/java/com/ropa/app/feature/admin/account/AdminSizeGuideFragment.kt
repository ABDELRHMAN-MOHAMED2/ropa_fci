package com.ropa.app.feature.admin.account

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ropa.app.R
import com.ropa.app.databinding.FragmentAdminSizeGuideBinding

/**
 * Size guide + returns document (flow 13:4183, sticky 18:5569). Static
 * content only: no business logic to move into a ViewModel.
 */
class AdminSizeGuideFragment : Fragment() {

    private var _binding: FragmentAdminSizeGuideBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAdminSizeGuideBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateful.showContent()
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnEditReturns.setOnClickListener { findNavController().navigate(R.id.admin_policies) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
