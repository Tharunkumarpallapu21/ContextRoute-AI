package com.example.data.model

enum class EmergencyFacilityType(val label: String) {
    HOSPITALS("Hospitals"),
    EMERGENCY_MEDICAL("Emergency Medical Centers"),
    POLICE_STATIONS("Police Stations"),
    OTHER("Other Emergency Services")
}

data class EmergencyFacility(
    val facilityId: String,
    val name: String,
    val type: EmergencyFacilityType,
    val address: String,
    val city: String,
    val state: String,
    val latitude: Double,
    val longitude: Double,
    val phoneNumber: String? = null,
    val operatingHoursNote: String? = null,
    val isDemoData: Boolean = true
)

data class UserProfile(
    val displayName: String = "",
    val avatarColorIndex: Int = 0, // 0 = Auto (Name-based), 1 = Male, 2 = Female
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val photoUri: String = ""
) {
    fun effectiveGender(): com.example.ui.profile.AvatarGender {
        return when (avatarColorIndex) {
            1 -> com.example.ui.profile.AvatarGender.MALE
            2 -> com.example.ui.profile.AvatarGender.FEMALE
            else -> com.example.ui.profile.defaultAvatarGenderForName(displayName)
        }
    }
}

enum class AppearanceMode(val id: String, val label: String) {
    SYSTEM("system", "System default"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark")
}

data class AppSettingsState(
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val showOsmTiles: Boolean = true,
    val showMapZoomControls: Boolean = true
)
