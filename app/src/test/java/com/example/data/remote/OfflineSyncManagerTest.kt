package com.example.data.remote

import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineSyncManagerTest {

    @Test
    fun pendingReportIsSubmittedAndMarkedWithBackendId() = runTest {
        val store = FakeStore(listOf(pendingReport()))
        var receivedKey: String? = null
        val client = FakeClient { _, _, _, _, key ->
            receivedKey = key
            "backend-report-123"
        }

        val synced = OfflineSyncManager(client, store).syncPendingHazards()

        assertEquals(1, synced)
        assertEquals("backend-report-123", store.reports.value.single().backendReportId)
        assertEquals(HazardLocalStatus.SUBMITTED, store.reports.value.single().localStatus)
        assertEquals(pendingReport().idempotencyKey, receivedKey)
    }

    @Test
    fun transientNetworkFailureLeavesReportPendingForConnectivityRetry() = runTest {
        val store = FakeStore(listOf(pendingReport()))
        val client = FakeClient { _, _, _, _, _ -> throw IOException("offline") }

        val synced = OfflineSyncManager(client, store).syncPendingHazards()

        assertEquals(0, synced)
        assertEquals(HazardLocalStatus.PENDING_SYNC, store.reports.value.single().localStatus)
        assertNull(store.reports.value.single().backendReportId)
    }

    @Test
    fun permanentBackendValidationFailureMarksReportFailed() = runTest {
        val store = FakeStore(listOf(pendingReport()))
        val client = FakeClient { _, _, _, _, _ -> throw BackendApiException("HTTP 400") }

        val synced = OfflineSyncManager(client, store).syncPendingHazards()

        assertEquals(0, synced)
        assertEquals(HazardLocalStatus.FAILED, store.reports.value.single().localStatus)
        assertEquals("Sync failed: HTTP 400", store.reports.value.single().syncStatusLabel)
    }

    @Test
    fun reportWithoutCoordinatesIsNeverSentToBackend() = runTest {
        val report = pendingReport().copy(
            latitude = null,
            longitude = null,
            localStatus = HazardLocalStatus.SAVED_LOCALLY
        )
        val store = FakeStore(listOf(report))
        var calls = 0
        val client = FakeClient { _, _, _, _, _ ->
            calls++
            "unexpected"
        }

        val synced = OfflineSyncManager(client, store).syncPendingHazards()

        assertEquals(0, synced)
        assertEquals(0, calls)
        assertEquals(HazardLocalStatus.SAVED_LOCALLY, store.reports.value.single().localStatus)
    }

    private fun pendingReport() = HazardReport(
        reportId = "report-local-1",
        hazardType = HazardCategory.POTHOLE,
        description = "Pothole near junction",
        latitude = 14.4673,
        longitude = 78.8242,
        locationName = "Kadapa",
        photoPath = null,
        createdAtMillis = 1L,
        localStatus = HazardLocalStatus.PENDING_SYNC,
        syncStatusLabel = "Pending sync"
    )

    private class FakeStore(initial: List<HazardReport>) : HazardReportSyncStore {
        val reports = MutableStateFlow(initial)
        override val reportsFlow: Flow<List<HazardReport>> = reports

        override suspend fun markReportSubmitted(reportId: String, backendReportId: String) {
            reports.update { current ->
                current.map { report ->
                    if (report.reportId == reportId) {
                        report.copy(
                            backendReportId = backendReportId,
                            localStatus = HazardLocalStatus.SUBMITTED,
                            syncStatusLabel = "Submitted"
                        )
                    } else report
                }
            }
        }

        override suspend fun markReportFailed(reportId: String, reason: String) {
            reports.update { current ->
                current.map { report ->
                    if (report.reportId == reportId) {
                        report.copy(
                            localStatus = HazardLocalStatus.FAILED,
                            syncStatusLabel = "Sync failed: $reason"
                        )
                    } else report
                }
            }
        }
    }

    private class FakeClient(
        private val submit: suspend (
            HazardCategory, String, Double?, Double?, String
        ) -> String
    ) : HazardSubmissionClient {
        override suspend fun submitHazard(
            category: HazardCategory,
            description: String,
            latitude: Double?,
            longitude: Double?,
            idempotencyKey: String
        ): String = submit(category, description, latitude, longitude, idempotencyKey)
    }
}
