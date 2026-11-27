package com.example.data.remote

import com.example.data.local.HazardReportStore
import com.example.data.model.HazardLocalStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Retries locally saved hazard reports through the same idempotent API path as
 * an online submission. The backend uses Idempotency-Key; no legacy /hazards/sync
 * endpoint or X-Guest-Token header is used.
 */
class OfflineSyncManager(
    private val backendApiClient: BackendApiClient,
    private val hazardReportStore: HazardReportStore
) {
    suspend fun syncPendingHazards(): Int = withContext(Dispatchers.IO) {
        val pendingReports = hazardReportStore.reportsFlow.first().filter { report ->
            report.latitude != null &&
                report.longitude != null &&
                report.backendReportId.isNullOrBlank() &&
                report.localStatus in setOf(HazardLocalStatus.PENDING_SYNC, HazardLocalStatus.FAILED)
        }

        var syncedCount = 0
        for (report in pendingReports) {
            runCatching {
                backendApiClient.submitHazard(
                    category = report.hazardType,
                    description = report.description,
                    latitude = report.latitude,
                    longitude = report.longitude,
                    idempotencyKey = report.idempotencyKey
                )
            }.onSuccess { backendId ->
                hazardReportStore.markReportSubmitted(report.reportId, backendId)
                syncedCount++
            }.onFailure { error ->
                hazardReportStore.markReportFailed(
                    report.reportId,
                    error.message ?: "backend unavailable"
                )
            }
        }
        syncedCount
    }
}
