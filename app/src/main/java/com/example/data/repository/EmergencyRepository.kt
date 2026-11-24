package com.example.data.repository

import com.example.data.model.EmergencyFacility
import com.example.data.model.EmergencyFacilityType

interface EmergencyRepository {
    fun getAllEmergencyFacilities(): List<EmergencyFacility>
}

class LocalEmergencyRepository : EmergencyRepository {

    private val demoFacilities = listOf(
        // Hospitals
        EmergencyFacility(
            facilityId = "em_hosp_delhi_aiims",
            name = "AIIMS Trauma & Emergency Block",
            type = EmergencyFacilityType.HOSPITALS,
            address = "Sri Aurobindo Marg, Ansari Nagar",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.5672,
            longitude = 77.2100,
            phoneNumber = null,
            operatingHoursNote = "Verify emergency reception directly on arrival"
        ),
        EmergencyFacility(
            facilityId = "em_hosp_mumbai_kem",
            name = "KEM Civic General Hospital",
            type = EmergencyFacilityType.HOSPITALS,
            address = "Acharya Donde Marg, Parel",
            city = "Mumbai",
            state = "Maharashtra",
            latitude = 19.0024,
            longitude = 72.8422,
            phoneNumber = null,
            operatingHoursNote = "Public hospital campus • Call 112 for ambulance dispatch"
        ),
        EmergencyFacility(
            facilityId = "em_hosp_blr_victoria",
            name = "Victoria District Hospital",
            type = EmergencyFacilityType.HOSPITALS,
            address = "Fort Road, Kalasipalya",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9635,
            longitude = 77.5739,
            phoneNumber = null,
            operatingHoursNote = "Government medical campus • Operating status unverified"
        ),
        EmergencyFacility(
            facilityId = "em_hosp_chennai_gh",
            name = "Rajiv Gandhi Government General Hospital",
            type = EmergencyFacilityType.HOSPITALS,
            address = "EVR Periyar Salai, Park Town",
            city = "Chennai",
            state = "Tamil Nadu",
            latitude = 13.0815,
            longitude = 80.2768,
            phoneNumber = null,
            operatingHoursNote = "Central emergency block • Call 112 in urgent situations"
        ),
        EmergencyFacility(
            facilityId = "em_hosp_agra_sn",
            name = "SN Medical College & Hospital",
            type = EmergencyFacilityType.HOSPITALS,
            address = "Mahatma Gandhi Road, Mantola",
            city = "Agra",
            state = "Uttar Pradesh",
            latitude = 27.1838,
            longitude = 78.0125,
            phoneNumber = null,
            operatingHoursNote = "Local demo listing • Hours not verified"
        ),
        EmergencyFacility(
            facilityId = "em_hosp_kochi_general",
            name = "Ernakulam General Hospital",
            type = EmergencyFacilityType.HOSPITALS,
            address = "Hospital Road, Marine Drive",
            city = "Kochi",
            state = "Kerala",
            latitude = 9.9746,
            longitude = 76.2775,
            phoneNumber = null,
            operatingHoursNote = "Public district hospital"
        ),

        // Emergency Medical Centers
        EmergencyFacility(
            facilityId = "em_med_delhi_cp",
            name = "Central Civic Casualty & First-Aid Post",
            type = EmergencyFacilityType.EMERGENCY_MEDICAL,
            address = "Baba Kharak Singh Marg, Connaught Place",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6258,
            longitude = 77.2070,
            phoneNumber = null,
            operatingHoursNote = "First-aid & urgent triage desk"
        ),
        EmergencyFacility(
            facilityId = "em_med_jaipur_sms",
            name = "SMS Trauma & Urgent Care Wing",
            type = EmergencyFacilityType.EMERGENCY_MEDICAL,
            address = "Jawahar Lal Nehru Marg",
            city = "Jaipur",
            state = "Rajasthan",
            latitude = 26.9061,
            longitude = 75.8155,
            phoneNumber = null,
            operatingHoursNote = "Local demo listing • Confirm availability"
        ),
        EmergencyFacility(
            facilityId = "em_med_varanasi_bhu",
            name = "Sir Sunderlal Trauma Unit",
            type = EmergencyFacilityType.EMERGENCY_MEDICAL,
            address = "Lanka Road, BHU Campus",
            city = "Varanasi",
            state = "Uttar Pradesh",
            latitude = 25.2720,
            longitude = 82.9988,
            phoneNumber = null,
            operatingHoursNote = "Regional trauma center demo listing"
        ),
        EmergencyFacility(
            facilityId = "em_med_hyd_osmania",
            name = "Osmania Urgent Medical Care Center",
            type = EmergencyFacilityType.EMERGENCY_MEDICAL,
            address = "Afzal Gunj, Begum Bazar",
            city = "Hyderabad",
            state = "Telangana",
            latitude = 17.3752,
            longitude = 78.4744,
            phoneNumber = null,
            operatingHoursNote = "Verify triage gate locally"
        ),

        // Police Stations
        EmergencyFacility(
            facilityId = "em_pol_delhi_parliament",
            name = "Parliament Street Police Station",
            type = EmergencyFacilityType.POLICE_STATIONS,
            address = "Sansad Marg, Central Delhi",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6238,
            longitude = 77.2133,
            phoneNumber = "112",
            operatingHoursNote = "National emergency dispatch: 112"
        ),
        EmergencyFacility(
            facilityId = "em_pol_mumbai_colaba",
            name = "Colaba Police Station",
            type = EmergencyFacilityType.POLICE_STATIONS,
            address = "Shahid Bhagat Singh Road, Colaba",
            city = "Mumbai",
            state = "Maharashtra",
            latitude = 18.9204,
            longitude = 72.8304,
            phoneNumber = "112",
            operatingHoursNote = "Emergency response via 112"
        ),
        EmergencyFacility(
            facilityId = "em_pol_blr_cubbon",
            name = "Cubbon Park Police Station",
            type = EmergencyFacilityType.POLICE_STATIONS,
            address = "Kasturba Road, Shanthala Nagar",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9767,
            longitude = 77.5960,
            phoneNumber = "112",
            operatingHoursNote = "Emergency response via 112"
        ),
        EmergencyFacility(
            facilityId = "em_pol_jaipur_hawa",
            name = "Manak Chowk Police Post",
            type = EmergencyFacilityType.POLICE_STATIONS,
            address = "Badi Chaupar, Pink City",
            city = "Jaipur",
            state = "Rajasthan",
            latitude = 26.9235,
            longitude = 75.8260,
            phoneNumber = "112",
            operatingHoursNote = "Tourist assistance & emergency via 112"
        ),
        EmergencyFacility(
            facilityId = "em_pol_tirupati_east",
            name = "Tirupati East Police Station",
            type = EmergencyFacilityType.POLICE_STATIONS,
            address = "Prakasam Road, Tirupati",
            city = "Tirupati",
            state = "Andhra Pradesh",
            latitude = 13.6318,
            longitude = 79.4235,
            phoneNumber = "112",
            operatingHoursNote = "Emergency response via 112"
        ),

        // Other Emergency Services
        EmergencyFacility(
            facilityId = "em_oth_delhi_fire",
            name = "Connaught Circus Fire & Rescue Station",
            type = EmergencyFacilityType.OTHER,
            address = "Outer Circle, Connaught Place",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6341,
            longitude = 77.2215,
            phoneNumber = "112",
            operatingHoursNote = "Fire & rescue via 112"
        ),
        EmergencyFacility(
            facilityId = "em_oth_mumbai_coast",
            name = "Marine Drive Highway & Civic Help Desk",
            type = EmergencyFacilityType.OTHER,
            address = "Netaji Subhash Chandra Bose Road",
            city = "Mumbai",
            state = "Maharashtra",
            latitude = 18.9438,
            longitude = 72.8235,
            phoneNumber = "112",
            operatingHoursNote = "Local demo listing • Emergency via 112"
        ),
        EmergencyFacility(
            facilityId = "em_oth_kolkata_lalbazar",
            name = "Lalbazar Civic Disaster & Rescue Cell",
            type = EmergencyFacilityType.OTHER,
            address = "Bepin Behari Ganguly Street",
            city = "Kolkata",
            state = "West Bengal",
            latitude = 22.5715,
            longitude = 88.3527,
            phoneNumber = "112",
            operatingHoursNote = "Emergency dispatch via 112"
        )
    )

    override fun getAllEmergencyFacilities(): List<EmergencyFacility> = demoFacilities
}
