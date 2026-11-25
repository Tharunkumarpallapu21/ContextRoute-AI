package com.example.data.remote

import com.example.data.local.HazardReportStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class OfflineSyncManager(
    private val clientProvider: BackendClientProvider,
    private val hazardReportStore: HazardReportStore
) {
    suspend fun syncPendingHazards(): Int = withContext(Dispatchers.IO) {
        val token = runCatching { clientProvider.ensureGuestToken() }.getOrNull()
        if (token.isNullOrBlank()) {
            return@withContext 0
        }

        val allReports = hazardReportStore.reportsFlow.first()
        val pendingReports = allReports.filter { report ->
            report.latitude != null &&
                report.longitude != null &&
                !report.syncStatusLabel.startsWith("Synced", ignoreCase = true)
        }

        if (pendingReports.isEmpty()) {
            return@withContext 0
        }

        val dtos = pendingReports.map { r ->
            HazardSubmitRequestDto(
                client_report_id = r.reportId,
                hazard_type = r.hazardType.id,
                description = r.description,
                latitude = r.latitude!!,
                longitude = r.longitude!!,
                location_name = r.locationName,
                photo_base64 = null,
                created_at_millis = r.createdAtMillis
            )
        }

        val batchReq = HazardSyncBatchRequestDto(reports = dtos)

        val result = runCatching {
            val resp = clientProvider.apiService.syncBatchHazards(token = token, request = batchReq)
            if (resp.code() == 401) {
                clientProvider.clearTokenOnly()
                return@withContext 0
            }

            if (resp.isSuccessful && resp.body() != null) {
                val results = resp.body()!!.results
                var count = 0
                for (item in results) {
                    if (item.status == "SYNCED") {
                        hazardReportStore.updateReportSyncStatus(
                            reportId = item.client_report_id,
                            newLabel = "Synced to community backend"
                        )
                        count++
                    }
                }
                count
            } else 0
        }.getOrDefault(0)

        result
    }
}
