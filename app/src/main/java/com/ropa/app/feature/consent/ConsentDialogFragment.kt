package com.ropa.app.feature.consent

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ropa.app.R
import com.ropa.app.core.analytics.AnalyticsReporter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One-off opt-in for anonymous analytics (Phase 5). */
@AndroidEntryPoint
class ConsentDialogFragment : DialogFragment() {

    @Inject
    lateinit var analytics: AnalyticsReporter

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.consent_title)
            .setMessage(R.string.consent_body)
            .setCancelable(false)
            .setNegativeButton(R.string.consent_decline) { _, _ -> respond(false) }
            .setPositiveButton(R.string.consent_accept) { _, _ -> respond(true) }
            .create()
    }

    private fun respond(granted: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch { analytics.setConsent(granted) }
    }

    companion object {
        const val TAG = "consent"
    }
}
