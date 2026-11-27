package com.example.data.remote

import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.logging.Logger

interface HazardSubmissionClient {
    suspend fun submitHazard(
        category: HazardCategory,
        description: String,
        latitude: Double?,
        longitude: Double?,
        idempotencyKey: String
    ): String
}

interface HazardReportSyncStore {
    val reportsFlow: Flow<List<HazardReport>>
    suspend fun markReportSubmitted(reportId: String, backendReportId: String)
    suspend fun markReportFailed(reportId: String, reason: String)
}

/**
 * Retries locally saved hazard reports through the same idempotent API path as
 * an online submission. Transient I/O and 5xx failures remain pending so a
 * connectivity callback can retry; permanent API validation failures are marked
 * failed and can be manually retried by the user.
 */
class OfflineSyncManager(
    private val backendApiClient: HazardSubmissionClient,
    private val hazardReportStore: HazardReportSyncStore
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
            } catch (transient: IOException) {
                logger.warning("Hazard sync temporarily unavailable; report remains pending for retry.")
            } catch (permanent: BackendApiException) {
                hazardReportStore.markReportFailed(
                    report.reportId,
                    permanent.message ?: "backend rejected the report"
                )
            } catch (error: Exception) {
                logger.severe("Unexpected hazard sync failure: ${error.javaClass.simpleName}")
                hazardReportStore.markReportFailed(
                    report.reportId,
                    error.message ?: "unexpected sync failure"
                )
            }
        }
        syncedCount
    }

    private companion object {
        val logger: Logger = Logger.getLogger(OfflineSyncManager::class.java.name)
    }
}
