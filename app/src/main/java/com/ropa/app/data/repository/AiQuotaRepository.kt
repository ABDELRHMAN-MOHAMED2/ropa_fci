package com.ropa.app.data.repository

import com.ropa.app.data.local.AiUsageDao
import com.ropa.app.data.local.AiUsageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AI try-on quota (feature 8): 3 attempts per calendar month, exactly as the
 * design states (screens 185:1993 / 185:2039). Room mirrors the server
 * counter; the proxy enforces the real limit when configured.
 */
interface AiQuotaRepository {

    val maxAttemptsPerMonth: Int get() = 3

    /** Attempts used this month (0..3). */
    fun observeUsedThisMonth(): Flow<Int>

    /** @return true when an attempt was consumed (false = quota exhausted). */
    suspend fun tryConsumeAttempt(): Boolean

    /** Super Admin (Phase 4): platform-wide attempts grouped by month. */
    fun observePlatformAttempts(): Flow<List<AiUsageEntity>>
}

@Singleton
class AiQuotaRepositoryImpl @Inject constructor(
    private val dao: AiUsageDao,
) : AiQuotaRepository {

    private val monthKey: String get() = YearMonth.now().toString() // "2026-11"

    override fun observeUsedThisMonth(): Flow<Int> =
        dao.observeMonth(monthKey).map { it?.attempts ?: 0 }

    override suspend fun tryConsumeAttempt(): Boolean {
        val current = dao.observeMonth(monthKey).first()?.attempts ?: 0
        if (current >= maxAttemptsPerMonth) return false
        dao.upsert(
            AiUsageEntity(
                monthKey = monthKey,
                attempts = current + 1,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        return true
    }

    override fun observePlatformAttempts(): Flow<List<AiUsageEntity>> = dao.observeAll()
}
