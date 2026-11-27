package com.example.data.remote

import com.example.data.local.HazardReportStore
import com.example.data.model.HazardLocalStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Synchronizes locally persisted hazard reports through the current device-token API.
 * Uses the same per-report idempotency key as foreground submission so retries cannot
 * create duplicate backend reports after a lost response.
 */
class OfflineSyncManager(
    private val hazardReportStore: HazardReportStore
) {
    suspend fun syncPendingHazards(): Int = withContext(Dispatchers.IO) {
        val pendingReports = hazardReportStore.reportsFlow.first().filter { report ->
            report.latitude != null &&
                report.longitude != null &&
                report.localStatus in setOf(HazardLocalStatus.PENDING_SYNC, HazardLocalStatus.FAILED)
        }

        var syncedCount = 0
        for (report in pendingReports) {
            if (hazardReportStore.syncReport(report.reportId).isSuccess) {
                syncedCount++
            }
        }
        syncedCount
    }
}
