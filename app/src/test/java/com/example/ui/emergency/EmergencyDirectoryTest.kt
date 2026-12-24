package com.example.ui.emergency

import com.example.data.repository.LocalEmergencyRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class EmergencyDirectoryTest {
    @Test fun duplicatesAreRemovedButDistinctBranchesRemain() {
        val source = LocalEmergencyRepository().getAllEmergencyFacilities()
        val first = source.first()
        val duplicate = first.copy(facilityId = "duplicate", name = first.name.uppercase())
        val differentBranch = first.copy(facilityId = "different", address = first.address + " Annex")
        val result = distinctEmergencyFacilities(listOf(first, first, duplicate, differentBranch))
        assertEquals(listOf(first, differentBranch), result)
    }
}
