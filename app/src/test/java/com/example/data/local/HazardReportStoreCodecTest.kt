package com.example.data.local

import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HazardReportStoreCodecTest {
    @Test
    fun `idempotency key remains stable across report serialization`() {
        val report = HazardReport(
            reportId = "LOC-RPT-ABC123",
            hazardType = HazardCategory.POTHOLE,
            description = "Pothole near junction",
            latitude = 13.08,
            longitude = 80.27,
            locationName = "Test location",
            photoPath = null,
            createdAtMillis = 123L,
            localStatus = HazardLocalStatus.FAILED,
            syncStatusLabel = "Retry available"
        )
        val decoded = HazardReportJsonCodec.decode(HazardReportJsonCodec.encode(listOf(report))).single()
        assertEquals(report.idempotencyKey, decoded.idempotencyKey)
        assertNotEquals(report.reportId, report.idempotencyKey)
    }

    @Test
    fun `legacy report without idempotency key receives deterministic key`() {
        val raw = """[{"reportId":"LOC-RPT-LEGACY1","hazardType":"POTHOLE","description":"","latitude":13.0,"longitude":80.0,"locationName":"Legacy","photoPath":null,"createdAtMillis":1,"localStatus":"FAILED","syncStatusLabel":"Failed"}]"""
        val first = HazardReportJsonCodec.decode(raw).single().idempotencyKey
        val second = HazardReportJsonCodec.decode(raw).single().idempotencyKey
        assertEquals(first, second)
    }
}
