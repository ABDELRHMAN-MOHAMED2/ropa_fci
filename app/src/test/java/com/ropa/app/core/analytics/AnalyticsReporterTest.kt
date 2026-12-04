package com.ropa.app.core.analytics

import com.google.common.truth.Truth.assertThat
import com.ropa.app.data.repository.ConsentRepository
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** No event may be recorded before an explicit opt-in (Phase 5). */
class AnalyticsReporterTest {

    private class FakeConsent : ConsentRepository {
        val granted = MutableStateFlow(false)
        val asked = MutableStateFlow(false)
        override val analyticsGranted: Flow<Boolean> = granted
        override val hasAnswered: Flow<Boolean> = asked
        override suspend fun setAnalyticsConsent(value: Boolean) {
            granted.value = value
            asked.value = true
        }
    }

    @Test
    fun `nothing is logged before consent`() {
        val consent = FakeConsent()
        val reporter = AnalyticsReporterImpl(mockk(relaxed = true), consent)

        reporter.logEvent("login", mapOf("method" to "otp"))
        reporter.logScreen("home")

        assertThat(reporter.recentEvents()).isEmpty()
    }

    @Test
    fun `opt-in enables local event log and screen names`() = runTest {
        val consent = FakeConsent()
        val reporter = AnalyticsReporterImpl(mockk(relaxed = true), consent)

        reporter.setConsent(true)
        reporter.logEvent("order_placed", mapOf("method" to "cash"))
        reporter.logScreen("product_detail")

        assertThat(consent.asked.value).isTrue()
        assertThat(consent.granted.value).isTrue()
        val events = reporter.recentEvents()
        assertThat(events.map { it.name }).containsExactly("screen_view", "order_placed")
        assertThat(events.first { it.name == "screen_view" }.params)
            .containsExactly("screen", "product_detail")
    }

    @Test
    fun `declining after opt-in stops all logging`() = runTest {
        val consent = FakeConsent()
        val reporter = AnalyticsReporterImpl(mockk(relaxed = true), consent)

        reporter.setConsent(true)
        reporter.logEvent("first")
        reporter.setConsent(false)
        reporter.logEvent("second")

        assertThat(reporter.recentEvents().map { it.name }).containsExactly("first")
        assertThat(consent.granted.value).isFalse()
    }
}
