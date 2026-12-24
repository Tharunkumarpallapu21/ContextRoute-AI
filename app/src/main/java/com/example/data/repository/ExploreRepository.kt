package com.example.data.repository

import com.example.R
import com.example.data.model.Destination
import com.example.data.model.ExploreCategoryType
import com.example.data.model.IndiaRegion
import com.example.data.model.SearchSuggestionItem

interface ExploreRepository {
    fun getCategories(): List<ExploreCategoryType>
    fun getCategoryById(categoryId: String): ExploreCategoryType?
    fun getFeaturedDestinations(): List<Destination>
    fun getAllDestinations(): List<Destination>
    fun getDestinationsByCategory(category: ExploreCategoryType): List<Destination>
    fun getDestinationById(destinationId: String): Destination?
    fun search(query: String): List<SearchSuggestionItem>
    fun searchDestinations(query: String): List<Destination>
}

class LocalExploreRepository : ExploreRepository {

    // Immutable bundled catalog: reuse across view models for the process lifetime.
    private companion object {
    val categories: List<ExploreCategoryType> = ExploreCategoryType.entries

    val destinations: List<Destination> by lazy { listOf(
        Destination(
            destinationId = "dest_taj_mahal",
            destinationName = "Taj Mahal",
            category = ExploreCategoryType.TOURIST_PLACES,
            additionalCategories = listOf(
                ExploreCategoryType.HISTORICAL_PLACES,
                ExploreCategoryType.FORTS_HERITAGE,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Agra",
            state = "Uttar Pradesh",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Iconic white marble mausoleum along the Yamuna River in Agra.",
            description = "Built in the 17th century, the Taj Mahal stands amidst symmetrical Mughal gardens and reflecting pools in Agra. Visitors commonly combine this visit with nearby Agra Fort.",
            images = listOf(R.drawable.img_dest_taj_mahal, R.drawable.img_cat_historical),
            highlights = listOf("Main Marble Mausoleum", "Charbagh Reflecting Pool", "Yamuna Riverfront View"),
            latitude = 27.1751,
            longitude = 78.0421,
            nearbyAttractions = listOf("Agra Fort", "Mehtab Bagh"),
            facilities = null,
            accessibilityInformation = null,
            travelNotes = "Verify entry gate timings and local traffic restrictions before departure.",
            isFeatured = true,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_munnar",
            destinationName = "Munnar",
            category = ExploreCategoryType.HILL_STATIONS,
            additionalCategories = listOf(
                ExploreCategoryType.NATURE_WILDLIFE,
                ExploreCategoryType.WEEKEND_GETAWAYS,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Munnar",
            state = "Kerala",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Rolling tea estates and cool Western Ghats valleys in Idukki.",
            description = "Situated in Kerala's Western Ghats, Munnar is known for expansive emerald tea plantations, winding hill roads, misty viewpoints, and pleasant year-round weather.",
            images = listOf(R.drawable.img_dest_munnar, R.drawable.img_cat_hill_stations),
            highlights = listOf("Tea Museum & Estates", "Top Station Viewpoint", "Mattupetty Dam"),
            latitude = 10.0889,
            longitude = 77.0595,
            nearbyAttractions = listOf("Eravikulam National Park", "Attukad Waterfalls"),
            facilities = null,
            accessibilityInformation = null,
            travelNotes = "Hill roads include hairpin bends; daytime travel is generally clearer during monsoon mist.",
            isFeatured = true,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_hampi",
            destinationName = "Hampi",
            category = ExploreCategoryType.HISTORICAL_PLACES,
            additionalCategories = listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.FORTS_HERITAGE,
                ExploreCategoryType.TEMPLES_PILGRIMAGE
            ),
            city = "Hampi",
            state = "Karnataka",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Ancient Vijayanagara stone monuments set among granite boulder hills.",
            description = "Spread along the Tungabhadra River, Hampi preserves centuries-old stone temples, pillared halls, royal enclosures, and dramatic boulder landscapes.",
            images = listOf(R.drawable.img_dest_hampi, R.drawable.img_cat_historical),
            highlights = listOf("Virupaksha Temple", "Vittala Stone Chariot", "Matanga Hill"),
            latitude = 15.3350,
            longitude = 76.4600,
            nearbyAttractions = listOf("Tungabhadra Dam", "Anegundi Village"),
            facilities = null,
            accessibilityInformation = null,
            travelNotes = "Monuments are spread across wide terrain; carry drinking water and sun protection.",
            isFeatured = true,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_tirupati",
            destinationName = "Tirumala Venkateswara Temple",
            category = ExploreCategoryType.TEMPLES_PILGRIMAGE,
            additionalCategories = listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Tirupati",
            state = "Andhra Pradesh",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Revered hilltop pilgrimage temple in the Seshachalam hills.",
            description = "Located in the Tirumala hills above Tirupati city, this historic temple complex attracts pilgrims from across India via scenic ghat roads and pedestrian pathways.",
            images = listOf(R.drawable.img_cat_temples),
            highlights = listOf("Tirumala Hill Shrine", "Silathoranam Rock Arch", "Srivari Mettu Path"),
            latitude = 13.6833,
            longitude = 79.3472,
            nearbyAttractions = listOf("Kapila Theertham", "Chandragiri Fort"),
            facilities = null,
            accessibilityInformation = null,
            travelNotes = "Check official darshan scheduling and ghat road vehicle guidelines ahead of travel.",
            isFeatured = true,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_jaipur",
            destinationName = "Hawa Mahal & Pink City",
            category = ExploreCategoryType.FORTS_HERITAGE,
            additionalCategories = listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.HISTORICAL_PLACES,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Jaipur",
            state = "Rajasthan",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Sandstone heritage palaces, observatories, and vibrant walled city.",
            description = "Jaipur blends Rajputana forts, honeycomb sandstone facades, historic markets, and cultural landmarks across Rajasthan's capital.",
            images = listOf(R.drawable.img_dest_jaipur, R.drawable.img_cat_forts),
            highlights = listOf("Hawa Mahal Facade", "City Palace Precinct", "Amer Fort Ramparts"),
            latitude = 26.9239,
            longitude = 75.8267,
            nearbyAttractions = listOf("Jantar Mantar", "Nahargarh Fort"),
            facilities = null,
            accessibilityInformation = null,
            travelNotes = "Old city bazaars are busy during afternoons; morning hours offer calmer walking routes.",
            isFeatured = true,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_varanasi",
            destinationName = "Kashi Vishwanath & Ganga Ghats",
            category = ExploreCategoryType.TEMPLES_PILGRIMAGE,
            additionalCategories = listOf(
                ExploreCategoryType.HISTORICAL_PLACES,
                ExploreCategoryType.TOURIST_PLACES
            ),
            city = "Varanasi",
            state = "Uttar Pradesh",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Ancient riverside ghats and sacred temple lanes along the Ganga.",
            description = "One of India's oldest living cities, Varanasi is centered around stone steps leading to the Ganga River and the Kashi Vishwanath temple corridor.",
            images = listOf(R.drawable.img_dest_varanasi, R.drawable.img_cat_temples),
            highlights = listOf("Dashashwamedh Ghat", "Kashi Vishwanath Corridor", "Assi Ghat"),
            latitude = 25.3109,
            longitude = 83.0107,
            nearbyAttractions = listOf("Sarnath Archaeological Site", "Ramnagar Fort"),
            facilities = null,
            accessibilityInformation = null,
            travelNotes = "Many ghat lanes are pedestrian-only; plan drop-off points along main arterial roads.",
            isFeatured = true,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_meenakshi",
            destinationName = "Meenakshi Amman Temple",
            category = ExploreCategoryType.TEMPLES_PILGRIMAGE,
            additionalCategories = listOf(ExploreCategoryType.HISTORICAL_PLACES),
            city = "Madurai",
            state = "Tamil Nadu",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Historic Dravidian temple complex known for towering sculpted gopurams.",
            description = "Situated in the heart of Madurai on the southern bank of the Vaigai River, this landmark temple features richly carved gateways and stone corridors.",
            images = listOf(R.drawable.img_cat_temples),
            highlights = listOf("Sculpted Gopuram Towers", "Golden Lotus Tank", "Thousand Pillar Hall"),
            latitude = 9.9195,
            longitude = 78.1193,
            nearbyAttractions = listOf("Thirumalai Nayakkar Mahal", "Gandhi Memorial Museum"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_jagannath_puri",
            destinationName = "Jagannath Temple",
            category = ExploreCategoryType.TEMPLES_PILGRIMAGE,
            additionalCategories = listOf(ExploreCategoryType.BEACHES),
            city = "Puri",
            state = "Odisha",
            region = IndiaRegion.EAST,
            shortIntroduction = "Coastal pilgrimage shrine along the Bay of Bengal in Odisha.",
            description = "Located in Puri, this centuries-old temple stands near Odisha's coastline and connects visitors to nearby cultural towns like Konark.",
            images = listOf(R.drawable.img_cat_temples, R.drawable.img_cat_beaches),
            highlights = listOf("Grand Road (Bada Danda)", "Temple Complex", "Puri Seafront"),
            latitude = 19.8049,
            longitude = 85.8179,
            nearbyAttractions = listOf("Puri Golden Beach", "Konark Sun Temple"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_golden_temple",
            destinationName = "Golden Temple (Harmandir Sahib)",
            category = ExploreCategoryType.TEMPLES_PILGRIMAGE,
            additionalCategories = listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Amritsar",
            state = "Punjab",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Serene gilded shrine surrounded by the sacred Amrit Sarovar pool.",
            description = "Situated in Amritsar, Sri Harmandir Sahib is a calm spiritual landmark welcoming visitors of all backgrounds amidst marble walkways.",
            images = listOf(R.drawable.img_dest_varanasi, R.drawable.img_cat_temples),
            highlights = listOf("Amrit Sarovar Pool", "Marble Parikrama Walkway", "Community Langar Hall"),
            latitude = 31.6200,
            longitude = 74.8765,
            nearbyAttractions = listOf("Jallianwala Bagh", "Partition Museum"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_palolem_goa",
            destinationName = "Palolem Beach",
            category = ExploreCategoryType.BEACHES,
            additionalCategories = listOf(
                ExploreCategoryType.WEEKEND_GETAWAYS,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Canacona",
            state = "Goa",
            region = IndiaRegion.WEST,
            shortIntroduction = "Crescent-shaped palm-lined shoreline in South Goa.",
            description = "Framed by headlands and coconut groves, Palolem Beach offers wide sandy stretches and calm coastal scenery in southern Goa.",
            images = listOf(R.drawable.img_cat_beaches),
            highlights = listOf("Crescent Sandy Bay", "Coconut Palm Coastline", "Sunset Point"),
            latitude = 15.0100,
            longitude = 74.0232,
            nearbyAttractions = listOf("Agonda Beach", "Cotigao Wildlife Sanctuary"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_radhanagar",
            destinationName = "Radhanagar Beach",
            category = ExploreCategoryType.BEACHES,
            additionalCategories = listOf(ExploreCategoryType.NATURE_WILDLIFE),
            city = "Swaraj Dweep",
            state = "Andaman & Nicobar Islands",
            region = IndiaRegion.EAST,
            shortIntroduction = "Wide white-sand coastline bordered by coastal forest on Havelock Island.",
            description = "Located on Swaraj Dweep, Radhanagar Beach features clear coastal waters, dense tropical tree cover, and open sunset views.",
            images = listOf(R.drawable.img_cat_beaches),
            highlights = listOf("White Sand Shoreline", "Tropical Forest Edge", "Coastal Promenade"),
            latitude = 11.9845,
            longitude = 92.9508,
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_dudhsagar",
            destinationName = "Dudhsagar Falls",
            category = ExploreCategoryType.WATERFALLS,
            additionalCategories = listOf(
                ExploreCategoryType.NATURE_WILDLIFE,
                ExploreCategoryType.WEEKEND_GETAWAYS
            ),
            city = "Mollem",
            state = "Goa",
            region = IndiaRegion.WEST,
            shortIntroduction = "Multi-tiered waterfall cascading through the Bhagwan Mahaveer forest.",
            description = "One of India's tallest waterfalls along the Mandovi River, nestled in lush Western Ghats forest near the Goa-Karnataka border.",
            images = listOf(R.drawable.img_cat_waterfalls),
            highlights = listOf("Four-Tiered Cascade", "Western Ghats Forest Trail", "Viewpoint Bridge"),
            latitude = 15.3144,
            longitude = 74.3143,
            nearbyAttractions = listOf("Bhagwan Mahaveer Wildlife Sanctuary", "Tambdi Surla Temple")
        ),
        Destination(
            destinationId = "dest_nohkalikai",
            destinationName = "Nohkalikai Falls",
            category = ExploreCategoryType.WATERFALLS,
            additionalCategories = listOf(
                ExploreCategoryType.HILL_STATIONS,
                ExploreCategoryType.NATURE_WILDLIFE
            ),
            city = "Sohra (Cherrapunji)",
            state = "Meghalaya",
            region = IndiaRegion.EAST,
            shortIntroduction = "Dramatic cliffside plunge waterfall overlooking misty Meghalaya valleys.",
            description = "Near Sohra in the East Khasi Hills, Nohkalikai Falls drops from a verdant plateau into a deep turquoise pool below.",
            images = listOf(R.drawable.img_cat_waterfalls, R.drawable.img_cat_hill_stations),
            highlights = listOf("Plateau Viewpoint", "East Khasi Hills Gorge", "Misty Cliff Panorama"),
            latitude = 25.2756,
            longitude = 91.6869,
            nearbyAttractions = listOf("Mawsmai Cave", "Seven Sisters Falls"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_shimla",
            destinationName = "Shimla & Kufri Ridge",
            category = ExploreCategoryType.HILL_STATIONS,
            additionalCategories = listOf(
                ExploreCategoryType.WEEKEND_GETAWAYS,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Shimla",
            state = "Himachal Pradesh",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Pine-covered Himalayan ridges and pedestrian heritage promenade.",
            description = "Set in the lower Himalayas, Shimla offers cedar forest walks, mountain viewpoints, and pedestrian stretches along The Ridge.",
            images = listOf(R.drawable.img_cat_hill_stations),
            highlights = listOf("The Ridge Promenade", "Jakhu Hill Pine Trail", "Kufri Mountain Views"),
            latitude = 31.1048,
            longitude = 77.1734,
            nearbyAttractions = listOf("Christ Church", "Mashobra Forest"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_mehrangarh",
            destinationName = "Mehrangarh Fort",
            category = ExploreCategoryType.FORTS_HERITAGE,
            additionalCategories = listOf(
                ExploreCategoryType.HISTORICAL_PLACES,
                ExploreCategoryType.TOURIST_PLACES
            ),
            city = "Jodhpur",
            state = "Rajasthan",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Towering sandstone citadel overlooking the blue houses of Jodhpur.",
            description = "Perched on a rocky hill above Jodhpur, Mehrangarh Fort features massive stone ramparts, carved courtyards, and panoramic city views.",
            images = listOf(R.drawable.img_cat_forts, R.drawable.img_cat_historical),
            highlights = listOf("Fort Ramparts", "Carved Palace Courtyards", "Blue City Overlook"),
            latitude = 26.2986,
            longitude = 73.0186,
            nearbyAttractions = listOf("Jaswant Thada", "Rao Jodha Desert Rock Park"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_lake_pichola",
            destinationName = "Lake Pichola & Fateh Sagar",
            category = ExploreCategoryType.LAKES_PARKS,
            additionalCategories = listOf(
                ExploreCategoryType.FAMILY_DESTINATIONS,
                ExploreCategoryType.TOURIST_PLACES
            ),
            city = "Udaipur",
            state = "Rajasthan",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Calm Aravalli lakes bordered by stone ghats and lakeside gardens.",
            description = "Udaipur's interconnected lakes offer serene waterfront promenades, scenic hills, and shaded public gardens for unhurried evening walks.",
            images = listOf(R.drawable.img_cat_lakes_parks),
            highlights = listOf("Ambrai Ghat Waterfront", "Saheliyon Ki Bari Gardens", "Aravalli Lake Views"),
            latitude = 24.5720,
            longitude = 73.6790,
            nearbyAttractions = listOf("City Palace Udaipur", "Sajjangarh Monsoon Palace"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_kaziranga",
            destinationName = "Kaziranga National Park",
            category = ExploreCategoryType.NATURE_WILDLIFE,
            additionalCategories = listOf(ExploreCategoryType.TOURIST_PLACES),
            city = "Golaghat",
            state = "Assam",
            region = IndiaRegion.EAST,
            shortIntroduction = "Floodplain grasslands and wetland forest along the Brahmaputra.",
            description = "Spanning central Assam, Kaziranga is a protected natural reserve of tall elephant grass, wetlands, and biodiversity corridors.",
            images = listOf(R.drawable.img_cat_wildlife),
            highlights = listOf("Central Grassland Ranges", "Wetland Bird Habitats", "Brahmaputra Valley Edge"),
            latitude = 26.5775,
            longitude = 93.1711,
            travelNotes = "Forest entry zones follow seasonal schedules; confirm zone permits in advance.",
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_lonavala",
            destinationName = "Lonavala & Sahyadri Ghats",
            category = ExploreCategoryType.WEEKEND_GETAWAYS,
            additionalCategories = listOf(
                ExploreCategoryType.HILL_STATIONS,
                ExploreCategoryType.WATERFALLS
            ),
            city = "Lonavala",
            state = "Maharashtra",
            region = IndiaRegion.WEST,
            shortIntroduction = "Lush Sahyadri mountain pass getaway between Mumbai and Pune.",
            description = "A popular short drive from Maharashtra's major cities, Lonavala features green valleys, historic hill forts, and misty escarpment viewpoints.",
            images = listOf(R.drawable.img_cat_weekend_getaways),
            highlights = listOf("Lion's Point Ridge", "Karla & Bhaja Caves", "Bhushi Dam Valley"),
            latitude = 18.7557,
            longitude = 73.4091,
            nearbyAttractions = listOf("Lohagad Fort", "Pawna Lake"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_mysuru_gardens",
            destinationName = "Brindavan Gardens & Mysuru Promenade",
            category = ExploreCategoryType.FAMILY_DESTINATIONS,
            additionalCategories = listOf(
                ExploreCategoryType.LAKES_PARKS,
                ExploreCategoryType.FORTS_HERITAGE
            ),
            city = "Mysuru",
            state = "Karnataka",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Terraced public gardens, lakeside walks, and heritage avenues.",
            description = "Mysuru combines broad tree-lined boulevards, manicured public parks, and heritage palace architecture suited for families and senior travellers.",
            images = listOf(R.drawable.img_cat_family, R.drawable.img_cat_lakes_parks),
            highlights = listOf("Terraced Botanical Lawns", "KRS Reservoir View", "Mysuru Palace Avenue"),
            latitude = 12.4217,
            longitude = 76.5728,
            nearbyAttractions = listOf("Mysuru Palace", "Chamundi Hill"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_india_gate",
            destinationName = "India Gate & Kartavya Path",
            category = ExploreCategoryType.NEARBY_PLACES,
            additionalCategories = listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.LAKES_PARKS,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "New Delhi",
            state = "Delhi",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Landmark sandstone archway and landscaped civic boulevard in Delhi.",
            description = "Set amidst wide lawns and tree-lined pedestrian paths, India Gate and Kartavya Path anchor central New Delhi's civic and heritage district.",
            images = listOf(R.drawable.img_cat_nearby),
            highlights = listOf("Central Sandstone Arch", "Landscaped Lawns", "Pedestrian Underpasses"),
            latitude = 28.6129,
            longitude = 77.2295,
            nearbyAttractions = listOf("National Museum", "Lodhi Garden"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_khajuraho",
            destinationName = "Khajuraho Group of Monuments",
            category = ExploreCategoryType.HISTORICAL_PLACES,
            additionalCategories = listOf(ExploreCategoryType.TEMPLES_PILGRIMAGE),
            city = "Khajuraho",
            state = "Madhya Pradesh",
            region = IndiaRegion.CENTRAL,
            shortIntroduction = "Intricately carved sandstone temples set in landscaped heritage parks.",
            description = "Located in Madhya Pradesh's Bundelkhand region, these medieval sandstone monuments showcase detailed stone sculpture within calm garden complexes.",
            images = listOf(R.drawable.img_cat_historical),
            highlights = listOf("Western Group Enclosure", "Sandstone Carvings", "Garden Walkways"),
            latitude = 24.8318,
            longitude = 79.9199,
            nearbyAttractions = listOf("Raneh Falls", "Panna National Park"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_ooty",
            destinationName = "Ooty Botanical Gardens & Doddabetta",
            category = ExploreCategoryType.HILL_STATIONS,
            additionalCategories = listOf(
                ExploreCategoryType.LAKES_PARKS,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Ooty",
            state = "Tamil Nadu",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Nilgiri mountain gardens, tea slopes, and calm hill lake.",
            description = "Nestled in the Nilgiri Biosphere Reserve, Ooty offers manicured terraced gardens, mountain viewpoints, and cool highland roads.",
            images = listOf(R.drawable.img_cat_hill_stations, R.drawable.img_dest_munnar),
            highlights = listOf("Government Botanical Garden", "Ooty Lake", "Doddabetta Peak"),
            latitude = 11.4102,
            longitude = 76.6950,
            nearbyAttractions = listOf("Coonoor", "Pykara Waterfalls"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_jog_falls",
            destinationName = "Jog Falls",
            category = ExploreCategoryType.WATERFALLS,
            additionalCategories = listOf(ExploreCategoryType.NATURE_WILDLIFE),
            city = "Sagara",
            state = "Karnataka",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Dramatic Sharavathi River plunge waterfall in Shivamogga.",
            description = "Formed by the Sharavathi River dropping into a deep forested gorge in the Western Ghats, Jog Falls is especially vivid during monsoon months.",
            images = listOf(R.drawable.img_cat_waterfalls),
            highlights = listOf("Raja & Rani Cascades", "Valley Viewpoint Deck", "Sharavathi Gorge"),
            latitude = 14.2294,
            longitude = 74.8125,
            nearbyAttractions = listOf("Linganamakki Reservoir", "Honnemaradu"),
            travelNotes = "Steps to the gorge base may close during heavy monsoon flow."
        ),
        Destination(
            destinationId = "dest_golconda",
            destinationName = "Golconda Fort",
            category = ExploreCategoryType.FORTS_HERITAGE,
            additionalCategories = listOf(ExploreCategoryType.HISTORICAL_PLACES),
            city = "Hyderabad",
            state = "Telangana",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Granite hill citadel famed for acoustic archways and stone ramparts.",
            description = "Rising on a granite hill in western Hyderabad, Golconda Fort preserves massive defensive bastions, royal pavilions, and stepped stone paths.",
            images = listOf(R.drawable.img_cat_forts),
            highlights = listOf("Fateh Darwaza", "Bala Hisar Citadel", "Granite Ramparts"),
            latitude = 17.3833,
            longitude = 78.4011,
            nearbyAttractions = listOf("Qutb Shahi Tombs", "Durgam Cheruvu"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_dal_lake",
            destinationName = "Dal Lake & Mughal Gardens",
            category = ExploreCategoryType.LAKES_PARKS,
            additionalCategories = listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.FAMILY_DESTINATIONS
            ),
            city = "Srinagar",
            state = "Jammu & Kashmir",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Mountain-ringed Himalayan lake with landscaped shoreline gardens.",
            description = "Framed by the Zabarwan mountains in Srinagar, Dal Lake's boulevard links waterfront viewpoints with historic terraced Mughal gardens.",
            images = listOf(R.drawable.img_cat_lakes_parks),
            highlights = listOf("Boulevard Road Promenade", "Shalimar Bagh", "Nishat Bagh"),
            latitude = 34.1126,
            longitude = 74.8686,
            nearbyAttractions = listOf("Chashme Shahi", "Pari Mahal"),
            isFamilyFriendly = true
        ),
        Destination(
            destinationId = "dest_jim_corbett",
            destinationName = "Jim Corbett National Park",
            category = ExploreCategoryType.NATURE_WILDLIFE,
            additionalCategories = listOf(ExploreCategoryType.WEEKEND_GETAWAYS),
            city = "Ramnagar",
            state = "Uttarakhand",
            region = IndiaRegion.NORTH,
            shortIntroduction = "Sal forest foothills and Ramganga river valleys in Uttarakhand.",
            description = "Situated in the Himalayan foothills near Nainital, Corbett encompasses riverine grasslands, sal forests, and scenic nature buffer zones.",
            images = listOf(R.drawable.img_cat_wildlife),
            highlights = listOf("Dhikala & Bijrani Zones", "Ramganga Riverbank", "Garjiya Devi Bridge"),
            latitude = 29.5300,
            longitude = 78.7747,
            travelNotes = "Zone entry requires prior forest permit; confirm seasonal zone openings."
        ),
        Destination(
            destinationId = "dest_kovalam",
            destinationName = "Kovalam Lighthouse Beach",
            category = ExploreCategoryType.BEACHES,
            additionalCategories = listOf(ExploreCategoryType.FAMILY_DESTINATIONS),
            city = "Thiruvananthapuram",
            state = "Kerala",
            region = IndiaRegion.SOUTH,
            shortIntroduction = "Crescent Arabian Sea shoreline anchored by a coastal lighthouse.",
            description = "Just south of Thiruvananthapuram, Kovalam pairs palm-fringed bays with a paved coastal walkway and views from Vizhinjam headland.",
            images = listOf(R.drawable.img_cat_beaches),
            highlights = listOf("Vizhinjam Lighthouse", "Hawa Beach", "Samudra Promenade"),
            latitude = 8.3988,
            longitude = 76.9820,
            nearbyAttractions = listOf("Padmanabhaswamy Temple", "Veli Lake"),
            isFamilyFriendly = true
        )
    ) }
    val featured by lazy { destinations.filter { it.isFeatured } }
    val byId by lazy { destinations.associateBy { it.destinationId } }
    val byCategory by lazy { categories.associateWith { category -> destinations.filter { it.matchesCategory(category) } } }
    }

    override fun getCategories(): List<ExploreCategoryType> = categories

    override fun getCategoryById(categoryId: String): ExploreCategoryType? =
        categories.firstOrNull { it.id == categoryId }

    override fun getFeaturedDestinations(): List<Destination> =
        featured

    override fun getAllDestinations(): List<Destination> = destinations

    override fun getDestinationsByCategory(category: ExploreCategoryType): List<Destination> =
        byCategory[category].orEmpty()

    override fun getDestinationById(destinationId: String): Destination? =
        byId[destinationId]

    override fun search(query: String): List<SearchSuggestionItem> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()

        val categoryMatches = categories
            .filter {
                it.title.lowercase().contains(normalized) ||
                    it.subtitle.lowercase().contains(normalized)
            }
            .map { SearchSuggestionItem.CategoryMatch(it) }

        val destinationMatches = searchDestinations(normalized)
            .map { SearchSuggestionItem.DestinationMatch(it) }

        return (categoryMatches + destinationMatches).take(10)
    }

    override fun searchDestinations(query: String): List<Destination> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()

        return destinations.filter { dest ->
            dest.destinationName.lowercase().contains(normalized) ||
                dest.city.lowercase().contains(normalized) ||
                dest.state.lowercase().contains(normalized) ||
                dest.region.label.lowercase().contains(normalized) ||
                dest.category.title.lowercase().contains(normalized) ||
                dest.additionalCategories.any { it.title.lowercase().contains(normalized) } ||
                dest.shortIntroduction.lowercase().contains(normalized) ||
                dest.highlights.any { it.lowercase().contains(normalized) }
        }
    }
}
