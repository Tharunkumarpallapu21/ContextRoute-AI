package com.example.data.repository

import com.example.data.model.ManualCityLocation
import com.example.data.model.NearbyFacilityCategory
import com.example.data.model.NearbyPlace

interface NearbyRepository {
    fun getManualCities(): List<ManualCityLocation>
    fun getAllNearbyPlaces(): List<NearbyPlace>
}

class LocalNearbyRepository : NearbyRepository {

    private val cities = listOf(
        ManualCityLocation("city_delhi", "New Delhi", "Delhi", 28.6139, 77.2090),
        ManualCityLocation("city_mumbai", "Mumbai", "Maharashtra", 19.0760, 72.8777),
        ManualCityLocation("city_bengaluru", "Bengaluru", "Karnataka", 12.9716, 77.5946),
        ManualCityLocation("city_hyderabad", "Hyderabad", "Telangana", 17.3850, 78.4867),
        ManualCityLocation("city_chennai", "Chennai", "Tamil Nadu", 13.0827, 80.2707),
        ManualCityLocation("city_jaipur", "Jaipur", "Rajasthan", 26.9124, 75.7873),
        ManualCityLocation("city_agra", "Agra", "Uttar Pradesh", 27.1767, 78.0081),
        ManualCityLocation("city_varanasi", "Varanasi", "Uttar Pradesh", 25.3176, 82.9739),
        ManualCityLocation("city_tirupati", "Tirupati", "Andhra Pradesh", 13.6288, 79.4192),
        ManualCityLocation("city_kochi", "Kochi", "Kerala", 9.9312, 76.2673),
        ManualCityLocation("city_kolkata", "Kolkata", "West Bengal", 22.5726, 88.3639)
    )

    private val demoPlaces = listOf(
        // New Delhi & Agra corridor
        NearbyPlace(
            placeId = "np_delhi_india_gate",
            name = "India Gate & Kartavya Path",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Kartavya Path, Central Secretariat",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6129,
            longitude = 77.2295,
            linkedDestinationId = "dest_india_gate",
            facilityNote = "Civic monument & promenade"
        ),
        NearbyPlace(
            placeId = "np_delhi_food",
            name = "Connaught Place Heritage Bhojanalaya",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "Block B, Connaught Place",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6315,
            longitude = 77.2167,
            facilityNote = "North & South Indian dining • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_delhi_hospital",
            name = "Central Civic General Hospital",
            category = NearbyFacilityCategory.HOSPITALS,
            address = "Baba Kharak Singh Marg",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6258,
            longitude = 77.2070,
            facilityNote = "Medical care • Confirm emergency desk locally"
        ),
        NearbyPlace(
            placeId = "np_delhi_fuel",
            name = "Janpath Fuel & CNG Station",
            category = NearbyFacilityCategory.FUEL_STATIONS,
            address = "Janpath Road, Near Windsor Place",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6185,
            longitude = 77.2192,
            facilityNote = "Petrol, Diesel & CNG bay"
        ),
        NearbyPlace(
            placeId = "np_delhi_parking",
            name = "Kartavya Path Visitor Parking Zone",
            category = NearbyFacilityCategory.PARKING,
            address = "Rafi Marg Parking Lot",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6145,
            longitude = 77.2140,
            facilityNote = "Designated four-wheeler & two-wheeler parking"
        ),
        NearbyPlace(
            placeId = "np_delhi_transit",
            name = "New Delhi Metro & Tourist Assistance Desk",
            category = NearbyFacilityCategory.OTHER_FACILITIES,
            address = "Rajiv Chowk Transit Hub",
            city = "New Delhi",
            state = "Delhi",
            latitude = 28.6328,
            longitude = 77.2197,
            facilityNote = "Public transit interchange & restroom block"
        ),

        // Agra cluster
        NearbyPlace(
            placeId = "np_agra_taj",
            name = "Taj Mahal East Gate",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Dharmapuri, Forest Colony, Tajganj",
            city = "Agra",
            state = "Uttar Pradesh",
            latitude = 27.1751,
            longitude = 78.0421,
            linkedDestinationId = "dest_taj_mahal",
            facilityNote = "Monument entry zone"
        ),
        NearbyPlace(
            placeId = "np_agra_food",
            name = "Tajganj Family Restaurant",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "Fatehabad Road, Tajganj",
            city = "Agra",
            state = "Uttar Pradesh",
            latitude = 27.1636,
            longitude = 78.0485,
            facilityNote = "Vegetarian & thali meals • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_agra_parking",
            name = "Shilpgram Visitor Parking",
            category = NearbyFacilityCategory.PARKING,
            address = "Shilpgram Road, Tajganj",
            city = "Agra",
            state = "Uttar Pradesh",
            latitude = 27.1695,
            longitude = 78.0510,
            facilityNote = "Battery shuttle transfer point to East Gate"
        ),
        NearbyPlace(
            placeId = "np_agra_hospital",
            name = "Agra District Medical Centre",
            category = NearbyFacilityCategory.HOSPITALS,
            address = "MG Road, Rakabganj",
            city = "Agra",
            state = "Uttar Pradesh",
            latitude = 27.1725,
            longitude = 78.0110,
            facilityNote = "General hospital facility"
        ),

        // Jaipur cluster
        NearbyPlace(
            placeId = "np_jaipur_hawa",
            name = "Hawa Mahal & Pink City",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Hawa Mahal Road, Badi Choupad",
            city = "Jaipur",
            state = "Rajasthan",
            latitude = 26.9239,
            longitude = 75.8267,
            linkedDestinationId = "dest_jaipur",
            facilityNote = "Heritage facade & bazaar"
        ),
        NearbyPlace(
            placeId = "np_jaipur_food",
            name = "MI Road Rajasthani Bhojanalaya",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "Mirza Ismail Road, Panch Batti",
            city = "Jaipur",
            state = "Rajasthan",
            latitude = 26.9154,
            longitude = 75.8085,
            facilityNote = "Regional meals • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_jaipur_fuel",
            name = "Tonk Road Highway Fuel Station",
            category = NearbyFacilityCategory.FUEL_STATIONS,
            address = "Tonk Road, Rambagh Circle",
            city = "Jaipur",
            state = "Rajasthan",
            latitude = 26.8982,
            longitude = 75.8075,
            facilityNote = "Fuel & air check point"
        ),
        NearbyPlace(
            placeId = "np_jaipur_parking",
            name = "Ramniwas Bagh Underground Parking",
            category = NearbyFacilityCategory.PARKING,
            address = "JLN Marg, Near Albert Hall",
            city = "Jaipur",
            state = "Rajasthan",
            latitude = 26.9125,
            longitude = 75.8194,
            facilityNote = "Central walled-city parking"
        ),

        // Bengaluru & Mysuru cluster
        NearbyPlace(
            placeId = "np_blr_park",
            name = "Cubbon Park Civic Walkway",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Kasturba Road, Sampangi Rama Nagar",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9763,
            longitude = 77.5929,
            facilityNote = "Green city park & footpaths"
        ),
        NearbyPlace(
            placeId = "np_blr_food",
            name = "Indiranagar South Indian Darshini",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "100 Feet Road, Indiranagar",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9784,
            longitude = 77.6408,
            facilityNote = "Tiffin & filter coffee • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_blr_hospital",
            name = "Shivajinagar Referral Hospital",
            category = NearbyFacilityCategory.HOSPITALS,
            address = "Lady Curzon Road, Shivajinagar",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9822,
            longitude = 77.6012,
            facilityNote = "Medical & pharmacy block"
        ),
        NearbyPlace(
            placeId = "np_blr_fuel",
            name = "MG Road Fuel & EV Charging Bay",
            category = NearbyFacilityCategory.FUEL_STATIONS,
            address = "Residency Road Junction",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9718,
            longitude = 77.6050,
            facilityNote = "Fuel & two-wheeler service"
        ),
        NearbyPlace(
            placeId = "np_blr_parking",
            name = "Majestic Multi-Level Parking",
            category = NearbyFacilityCategory.PARKING,
            address = "Kempegowda Bus Stand Road",
            city = "Bengaluru",
            state = "Karnataka",
            latitude = 12.9767,
            longitude = 77.5713,
            facilityNote = "Transit hub parking"
        ),

        // Hyderabad cluster
        NearbyPlace(
            placeId = "np_hyd_golconda",
            name = "Golconda Fort",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Khair Complex, Ibrahim Bagh",
            city = "Hyderabad",
            state = "Telangana",
            latitude = 17.3833,
            longitude = 78.4011,
            linkedDestinationId = "dest_golconda",
            facilityNote = "Historic citadel"
        ),
        NearbyPlace(
            placeId = "np_hyd_food",
            name = "Banjara Hills Family Kitchen",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "Road No. 12, Banjara Hills",
            city = "Hyderabad",
            state = "Telangana",
            latitude = 17.4126,
            longitude = 78.4398,
            facilityNote = "Local & vegetarian meals • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_hyd_hospital",
            name = "Nampally Civic Hospital",
            category = NearbyFacilityCategory.HOSPITALS,
            address = "Red Hills Road, Nampally",
            city = "Hyderabad",
            state = "Telangana",
            latitude = 17.3920,
            longitude = 78.4636,
            facilityNote = "General healthcare center"
        ),
        NearbyPlace(
            placeId = "np_hyd_other",
            name = "Secunderabad Pharmacy & Travel Aid",
            category = NearbyFacilityCategory.OTHER_FACILITIES,
            address = "Station Road, Secunderabad",
            city = "Hyderabad",
            state = "Telangana",
            latitude = 17.4344,
            longitude = 78.5013,
            facilityNote = "Pharmacy & transit assistance"
        ),

        // Tirupati cluster
        NearbyPlace(
            placeId = "np_tpt_temple",
            name = "Tirumala Venkateswara Temple",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Tirumala Hills",
            city = "Tirupati",
            state = "Andhra Pradesh",
            latitude = 13.6833,
            longitude = 79.3472,
            linkedDestinationId = "dest_tirupati",
            facilityNote = "Pilgrimage shrine"
        ),
        NearbyPlace(
            placeId = "np_tpt_food",
            name = "Alipiri Pilgrim Canteen",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "Alipiri Foothills Road",
            city = "Tirupati",
            state = "Andhra Pradesh",
            latitude = 13.6502,
            longitude = 79.4024,
            facilityNote = "South Indian meals • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_tpt_parking",
            name = "Alipiri Toll & Footpath Parking",
            category = NearbyFacilityCategory.PARKING,
            address = "Sapthagiri Toll Gate",
            city = "Tirupati",
            state = "Andhra Pradesh",
            latitude = 13.6485,
            longitude = 79.4050,
            facilityNote = "Pilgrim bus & car parking"
        ),

        // Mumbai & Lonavala cluster
        NearbyPlace(
            placeId = "np_bom_marine",
            name = "Marine Drive Promenade",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Netaji Subhash Chandra Bose Road",
            city = "Mumbai",
            state = "Maharashtra",
            latitude = 18.9432,
            longitude = 72.8235,
            facilityNote = "Coastal walkway"
        ),
        NearbyPlace(
            placeId = "np_bom_fuel",
            name = "Bandra Reclamation Fuel Station",
            category = NearbyFacilityCategory.FUEL_STATIONS,
            address = "Western Express Highway Entry",
            city = "Mumbai",
            state = "Maharashtra",
            latitude = 19.0485,
            longitude = 72.8230,
            facilityNote = "Fuel & highway rest stop"
        ),
        NearbyPlace(
            placeId = "np_bom_hospital",
            name = "Dadar Public Medical Centre",
            category = NearbyFacilityCategory.HOSPITALS,
            address = "Dr. Ambedkar Road, Dadar East",
            city = "Mumbai",
            state = "Maharashtra",
            latitude = 19.0178,
            longitude = 72.8478,
            facilityNote = "Hospital & pharmacy"
        ),

        // Chennai, Kochi, Kolkata, Varanasi
        NearbyPlace(
            placeId = "np_maa_marina",
            name = "Marina Promenade & Lighthouse",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Kamarajar Salai, Mylapore",
            city = "Chennai",
            state = "Tamil Nadu",
            latitude = 13.0401,
            longitude = 80.2794,
            facilityNote = "Coastal public promenade"
        ),
        NearbyPlace(
            placeId = "np_maa_food",
            name = "Mylapore Vegetarian Tiffin Hall",
            category = NearbyFacilityCategory.RESTAURANTS_FOOD,
            address = "North Mada Street, Mylapore",
            city = "Chennai",
            state = "Tamil Nadu",
            latitude = 13.0338,
            longitude = 80.2687,
            facilityNote = "Traditional dining • Hours unverified"
        ),
        NearbyPlace(
            placeId = "np_cok_fort",
            name = "Fort Kochi Waterfront Walk",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Mahatma Gandhi Beach Road",
            city = "Kochi",
            state = "Kerala",
            latitude = 9.9658,
            longitude = 76.2421,
            facilityNote = "Historic coastal promenade"
        ),
        NearbyPlace(
            placeId = "np_ccu_park",
            name = "Maidan & Victoria Memorial Grounds",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "1 Queen's Way, Maidan",
            city = "Kolkata",
            state = "West Bengal",
            latitude = 22.5448,
            longitude = 88.3426,
            facilityNote = "Heritage park & gardens"
        ),
        NearbyPlace(
            placeId = "np_vns_ghat",
            name = "Kashi Vishwanath & Ganga Ghats",
            category = NearbyFacilityCategory.TOURIST_ATTRACTIONS,
            address = "Dashashwamedh Road",
            city = "Varanasi",
            state = "Uttar Pradesh",
            latitude = 25.3109,
            longitude = 83.0107,
            linkedDestinationId = "dest_varanasi",
            facilityNote = "Historic riverside ghats"
        ),
        NearbyPlace(
            placeId = "np_vns_parking",
            name = "Godowlia Multi-Level Visitor Parking",
            category = NearbyFacilityCategory.PARKING,
            address = "Godowlia Crossing",
            city = "Varanasi",
            state = "Uttar Pradesh",
            latitude = 25.3087,
            longitude = 83.0053,
            facilityNote = "Recommended drop-off before pedestrian zone"
        )
    )

    override fun getManualCities(): List<ManualCityLocation> = cities

    override fun getAllNearbyPlaces(): List<NearbyPlace> = demoPlaces
}
