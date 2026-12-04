package com.ropa.app.core.analytics

import android.content.Context
import android.os.Bundle
import com.microsoft.clarity.Clarity
import com.microsoft.clarity.ClarityConfig
import com.ropa.app.BuildConfig
import com.ropa.app.data.repository.ConsentRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** One non-identifying analytics event. No e-mail, name or token is ever sent. */
data class AnalyticsEvent(
    val name: String,
    val params: Map<String, String> = emptyMap(),
    val at: Long = System.currentTimeMillis(),
)

/**
 * Consent-aware wrapper around Firebase Analytics (optional, free tier) and
 * Microsoft Clarity (free tier). Nothing is initialised or logged until the
 * user opts in; with no SDK configured the events stay in an in-memory log
 * so the wiring can be verified locally at zero cost.
 */
interface AnalyticsReporter {
    val granted: Flow<Boolean>

    suspend fun setConsent(granted: Boolean)

    fun logEvent(name: String, params: Map<String, String> = emptyMap())

    fun logScreen(name: String)

    fun recentEvents(): List<AnalyticsEvent>
}

@Singleton
class AnalyticsReporterImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val consentRepository: ConsentRepository,
) : AnalyticsReporter {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val eventLog = MutableStateFlow<List<AnalyticsEvent>>(emptyList())

    @Volatile
    private var enabled = false

    @Volatile
    private var clarityReady = false

    override val granted: Flow<Boolean> = consentRepository.analyticsGranted

    init {
        scope.launch { consentRepository.analyticsGranted.collect { applyConsent(it) } }
    }

    override suspend fun setConsent(granted: Boolean) {
        enabled = granted
        applyConsent(granted)
        consentRepository.setAnalyticsConsent(granted)
    }

    override fun logEvent(name: String, params: Map<String, String>) {
        if (!enabled || name.isBlank()) return
        eventLog.value = (listOf(AnalyticsEvent(name, params)) + eventLog.value).take(MAX_EVENTS)
        if (clarityReady) runCatching { Clarity.sendCustomEvent(name) }
        logToFirebase(name, params)
    }

    override fun logScreen(name: String) {
        logEvent("screen_view", mapOf("screen" to name))
        if (enabled && clarityReady) runCatching { Clarity.setCurrentScreenName(name) }
    }

    override fun recentEvents(): List<AnalyticsEvent> = eventLog.value

    private fun applyConsent(granted: Boolean) {
        enabled = granted
        if (!granted) {
            if (clarityReady) {
                runCatching { Clarity.consent(false, false) }
                runCatching { Clarity.pause() }
            }
            return
        }
        val projectId = BuildConfig.CLARITY_PROJECT_ID
        if (projectId.isNotBlank()) {
            runCatching {
                if (!clarityReady) {
                    Clarity.initialize(context.applicationContext, ClarityConfig(projectId))
                    clarityReady = true
                }
                Clarity.consent(true, true)
                Clarity.resume()
            }
        }
    }

    /**
     * Firebase is compiled in only when google-services.json is shipped; a
     * reflective call keeps the default (zero-config, zero-cost) build intact.
     */
    private fun logToFirebase(name: String, params: Map<String, String>) {
        if (!BuildConfig.ENABLE_FIREBASE) return
        runCatching {
            val analytics = Class.forName("com.google.firebase.analytics.FirebaseAnalytics")
                .getMethod("getInstance", Context::class.java)
                .invoke(null, context.applicationContext) ?: return
            val bundle = Bundle().apply { params.forEach { putString(it.key, it.value) } }
            analytics.javaClass
                .getMethod("logEvent", String::class.java, Bundle::class.java)
                .invoke(analytics, name, bundle)
        }
    }

    private companion object {
        const val MAX_EVENTS = 50
    }
}
