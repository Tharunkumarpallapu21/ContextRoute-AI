package com.example.data.repository

import com.example.data.model.EmergencyFacility
import com.example.data.model.EmergencyFacilityType

interface EmergencyRepository {
    fun getAllEmergencyFacilities(): List<EmergencyFacility>
}

class LocalEmergencyRepository : EmergencyRepository {

    // No verified emergency-facility dataset is connected to Android yet.
    // Never expose synthetic hospital, police, or fire-station records as real facilities.

    override fun getAllEmergencyFacilities(): List<EmergencyFacility> = emptyList()
}
