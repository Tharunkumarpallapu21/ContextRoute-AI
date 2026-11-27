package com.example.data.remote

import com.example.data.local.HazardReportStore
import com.example.data.model.HazardLocalStatus
import kotlinx.coroutines.CancellationException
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
                report.localStatus == HazardLocalStatus.PENDING_SYNC
        }

        var syncedCount = 0
        for (report in pendingReports) {
            try {
                val backendId = backendApiClient.submitHazard(
                    category = report.hazardType,
                    description = report.description,
                    latitude = report.latitude,
                    longitude = report.longitude,
                    idempotencyKey = report.idempotencyKey
                )
                hazardReportStore.markReportSubmitted(report.reportId, backendId)
                syncedCount++
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                hazardReportStore.markReportFailed(
                    report.reportId,
                    error.message ?: "backend unavailable"
                )
            }
        }
        syncedCount
    }
}
